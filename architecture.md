# Architecture du Projet L2G (Galerie d'Images)

Ce document explique en détail l'architecture, la structure des dossiers, les fichiers principaux et le fonctionnement global du projet **L2G**.

## 🏗️ Architecture Globale

Le projet suit une architecture classique **Client-Serveur** séparée en deux parties distinctes :
1. **Frontend (Côté Client)** : Application web monopage (SPA) développée en Vue.js 3 avec TypeScript et Vite.
2. **Backend (Côté Serveur)** : API REST développée en Java avec le framework Spring Boot. Il communique avec une base de données relationnelle (PostgreSQL) et gère le stockage des fichiers sur le disque.

---

## 📂 Structure du Répertoire (Arborescence)

Voici la représentation simplifiée du projet :

```text
l2g/
├── backend/                  # 🟢 Serveur Java (Spring Boot)
│   ├── src/main/java/pdl/backend/
│   │   ├── BackendApplication.java  # Point d'entrée de l'application Spring Boot
│   │   ├── Image.java               # Modèle de données (Classe métier, propriétés et tags)
│   │   ├── Dao.java                 # Interface générique pour l'accès aux données
│   │   ├── ImageDao.java            # Implémentation de l'accès aux données (BDD PostgreSQL + Disque)
│   │   ├── ImageController.java     # Contrôleur REST (Points d'entrée de l'API HTTP)
│   │   └── ImageSearchRequest.java  # Modèle pour les requêtes JSON de recherche complexe
│   │
│   ├── src/test/java/pdl/backend/   # 🧪 Tests Unitaires et d'Intégration
│   │   ├── BackendApplicationTests.java # Mocks et tests du Contexte Spring
│   │   ├── ImageControllerTests.java    # Tests stricts du contrôleur (Extensions autorisées)
│   │   └── ImageDaoTests.java           # Tests du DAO (Indexation, base de données locale)
│   │
│   └── src/main/resources/
│       └── application.yaml         # Fichier de configuration Spring (Connexion BDD, limites de taille 10 MB)
│
├── images/                   # 📁 Dossier où sont physiquement stockées les images téléchargées (généré au runtime)
│
└── frontend/                 # 🔵 Client Web Vue.js
    ├── index.html                   # Point d'entrée HTML
    ├── package.json                 # Dépendances Node.js du frontend
    ├── vite.config.ts               # Configuration du bundler Vite (sert aussi de proxy vers le port 8080 du backend)
    └── src/
        ├── main.ts                  # Point d'entrée JavaScript/TypeScript (initialise Vue)
        ├── App.vue                  # Composant racine de l'interface graphique
        └── components/
            └── Home.vue             # Composant principal : Galerie interactive, formulaire d'upload, barre de recherche et bouton de suppression.
```

---

## 🟢 Le Backend (Java / Spring Boot)

Le Backend a pour rôle de traiter les requêtes HTTP envoyées par le Frontend, de lire/écrire des fichiers physiques sur le disque dur et de sauvegarder les méta-données et tags dans la base de données PostgreSQL.

### Fichiers et leurs rôles :

#### 1. `ImageController.java` (Le réceptionniste REST)
C'est le composant qui expose l'API web pour le client.
- **`getImage(id)`** `GET /images/{id}` : Renvoie le fichier image physique correspondant à l'ID avec le bon `Content-Type` dynamique (`image/jpeg` ou `image/png`).
- **`deleteImage(id)`** `DELETE /images/{id}` : Supprime l'image du serveur et retourne un statut HTTP `204 No Content`.
- **`addImage(file)`** `POST /images` : Reçoit un fichier depuis le frontend, vérifie l'extension et le Type MIME (JPEG/PNG seulement), l'enregistre via le DAO et renvoie un statut `201 Created`.
- **`getImageList()`** `GET /images` : Renvoie la liste JSON détaillée de toutes les images, incluant systématiquement leurs **mots-clés (keywords)** associés.
- **`getImageMetadata(id)`** `GET /images/{id}/metadata` : Extrait temporairement l'image via ImageIO, calcule la définition (LxH) et renvoie les méta-données.
- **Gestion des Mots-Clés (Keywords)** : Permet l'ajout (`PUT`), la suppression (`DELETE`) et le listage global (`GET`) de tags personnalisés pour indexer chaque image.
- **`searchImages(...)`** `GET /images/search` : Logique de requêtes spécialisées pour filtrer le modèle côté serveur (nom, format, tags, dimensions exactes).

#### 2. `ImageDao.java` (L'orchestrateur BDD/Fichiers - Data Access Object)
Il gère finement la persistance bidirectionnelle (Fichiers système + Tables PostgreSQL).
- **`afterPropertiesSet()`** : S'exécute automatiquement au lancement de Spring Boot. 
  1. Crée le schéma de base de données (AJOUTE dynamique `width` et `height` aux tables).
  2. Indexation : Parcourt le dossier relatif `images/` et injecte les nouveaux fichiers JPEG/PNG non répertoriés dans la BDD en ignorant les formats interdits (comme `.txt` ou fichier corrompus).
  3. Met en mémoire un "Cache" Hashmap pour servir les requêtes très rapidement.
- **`create(Image)`** : Sauvegarde le fichier binaire strict sur le disque dur ET insère ses méta-propriétés (y compris l'auto-incrément et les dimensions extraites) dans la base de données.
- **`delete(Image)`** : Émet la requête `DELETE` à la base de données, purge le cache global et utilise le package NIO `Files.deleteIfExists` pour effacer le média du disque.

#### 3. `Image.java` (Le Modèle)
Définit structurellement l'entité métier "Image" :
- `id` : L'identifiant clé primaire.
- `name` : Le nom du fichier source (ex: `photo.png`).
- `data` : Les octets du média.
- `width` / `height` : Les entiers de résolution pour faciliter et accélérer la recherche par taille sans ré-ouvrir le fichier texte.
- `keywords` : Une ArrayList de `String` pour mémoriser les étiquettes de cette entité (liée à la DB `image_keywords`).

---

## 🔵 Le Frontend (Vue.js 3)

Le Frontend est la vitrine de l'application affichée dans le navigateur. Il s'appuie sur le framework progressif Vue.js pour manipuler l'interface et la librairie `axios` pour questionner l'API.

### Fichiers et leurs rôles :

#### 1. `main.ts` & `App.vue`
- Fichiers d'initiations globaux (Points d'entrée classiques de Vue+Vite).

#### 2. `components/Home.vue` (Le Cœur Graphique)
Un fichier "Single-File Component" riche intégrant script, template et style centralisant absolument toute la mécanique utilisateur L2G.
- **La partie `<script setup>` (Logique TypeScript Réactive)** :
  - **`images` et `filteredImages`** : Exploite une propriété `computed` ultra-rapide en mémoire. Il analyse la saisie de l'utilisateur pour masquer/afficher les images de la liste déroulante en fouillant simultanément dans l'ID, le nom complet, et l'ensemble des éventuels `keywords` de chaque cliché.
  - **`fetchImages()`** : Utilise Axios sur `GET /images` pour synchroniser le catalogue.
  - **`uploadImage()`** : Prépare la charge utile (`FormData`) multipartie d'une image selectionnée. Formate l'avertissement adéquat en interceptant correctement l'HTTP `415 Unsupported Media Type` du serveur ou l'ajoute silencieusement en cas de `201`.
  - **`deleteImage()`** : Communique un ordre `DELETE` au backend, affiche l'alerte d'exécution et vide automatiquement la vue utilisateur lors de l'appui sur le bouton.

- **La partie `<template>` (Le code HTML dynamique)** :
  - Un formulaire `<input type="file" accept="image/jpeg, image/png">` dédié à l'upload.
  - La **Barre de Recherche** multicritères (par nom, mots-clés, IDs).
  - Un menu déroulant (`<select>`) rendu conditionnellement pour pointer sur un cliché.
  - L'Aperçu visuel (Grâce au tag `<img :src="...">`) directement injecté par une requête au contrôleur binaire de Spring Boot.
  - Le nouveau bouton d'Action `Supprimer l'image`.

---

## 🔄 Comment tout cela interagit ensemble ?

Prenons l'exemple d'un Utilisateur qui cherche avec le mot "Ciel" pour le supprimer :

1. Dès le premier chargement initial, Vite a proxyfié la demande React. `fetchImages` a stocké toutes les données en mémoire Vue.
2. L'Utilisateur tape "Ciel" dans l'Input Text Frontend.
3. `<script>` : La variable `filteredImages` filtre la RAM locale et ne laisse apparentes dans le menu déroulant HTML que les images dont la clé JSON "keywords" contient "Ciel". C'est instantané.
4. L'utilisateur clique sur une de ses images (ex: ID `10`) et observe l'image demandée initialement à : `GET http://localhost:8080/images/10`.
5. L'utilisateur appuie fièrement sur "Supprimer l'image".
6. `Axios` transmet une requête `DELETE /images/10`.
7. `ImageController.java` intercepte et passe le relais via l'interface du DAO.
8. `ImageDao.java` retire la référence à "Ciel" (via un `ON DELETE CASCADE` SQL), la retire de son cache mémoire Java, supprime la photo du disque, puis l'acquitte.
9. Spring Boot renvoie `204 No Content`. Le Frontend avertit que l'image a bien été effacée !
