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
│   │   ├── Image.java               # Modèle de données (Classe métier)
│   │   ├── Dao.java                 # Interface générique pour l'accès aux données
│   │   ├── ImageDao.java            # Implémentation de l'accès aux données (BDD + Disque)
│   │   ├── ImageController.java     # Contrôleur REST (Points d'entrée de l'API)
│   │   └── ImageSearchRequest.java  # Modèle pour les requêtes de recherche complexe
│   │
│   └── src/main/resources/
│       ├── application.yaml         # Fichier de configuration Spring (ex: connexion BDD)
│       └── images/                  # Dossier où sont physiquement stockées les images téléchargées
│
└── frontend/                 # 🔵 Client Web Vue.js
    ├── index.html                   # Point d'entrée HTML
    ├── package.json                 # Dépendances Node.js du frontend
    ├── vite.config.ts               # Configuration du bundler Vite (sert aussi de proxy vers le backend)
    └── src/
        ├── main.ts                  # Point d'entrée JavaScript/TypeScript (initialise Vue)
        ├── App.vue                  # Composant racine de l'interface graphique
        ├── router.ts                # Configuration des routes (navigation entre les pages)
        └── components/
            └── Home.vue             # Composant principal : Galerie et formulaire d'upload
```

---

## 🟢 Le Backend (Java / Spring Boot)

Le Backend a pour rôle de traiter les requêtes HTTP envoyées par le Frontend, de lire/écrire des fichiers sur le disque dur et de sauvegarder les méta-données en base de données SQL.

### Fichiers et leurs rôles :

#### 1. `ImageController.java` (Le réceptionniste)
C'est le composant qui expose l'API web. Il écoute les requêtes HTTP sur certaines adresses (URLs) et appelle les bonnes fonctions pour y répondre.
- **`getImage(id)`** `GET /images/{id}` : Renvoie le fichier image physique (en JPEG) correspondant à l'ID.
- **`deleteImage(id)`** `DELETE /images/{id}` : Supprime l'image.
- **`addImage(file)`** `POST /images` : Reçoit un fichier depuis le frontend, vérifie que c'est du JPEG, et l'enregistre via le DAO.
- **`getImageList()`** `GET /images` : Renvoie la liste JSON de toutes les images (ID et nom).
- **`getImageMetadata(id)`** `GET /images/{id}/metadata` : Calcule et renvoie les méta-données (Taille, Mots-clés, etc.).
- **Gestions des mots-clés** : Fonctions `addKeyword`, `removeKeyword`, et `getAllKeywords` mappées sur `/images/{id}/keywords`.
- **`searchImages(...)`** `GET /images/search` : Recherche des images par nom, taille, format ou mots-clés.

#### 2. `ImageDao.java` (L'archiviste - Data Access Object)
C'est lui qui fait le pont entre le code Java, la **base de données SQL (PostgreSQL via JdbcTemplate)** et les **fichiers sur le disque dur**.
- **`afterPropertiesSet()`** : S'exécute au démarrage. Elle crée les tables SQL (`images` et `image_keywords`) si elles n'existent pas. Elle lit le dossier `src/main/resources/images/`, vérifie quelles images sont sur le disque et les importe automatiquement en base de données. Elle gère aussi un cache (`HashMap`) en mémoire pour être rapide.
- **`create(Image)`** : Sauvegarde le fichier binaire de l'image sur le disque dur ET insère une ligne dans la base de données PostgreSQL.
- **`delete(Image)`** : Supprime l'image de la BDD, du disque dur et du cache en mémoire.
- **`search(...)`** : Filtre la liste des images en validant les différents critères de recherche (par mot clé, dimension en lisant le `BufferedImage`, etc.).

#### 3. `Image.java` (Le modèle)
C'est une simple classe Java qui définit ce qu'est une Image dans le programme.
Elle contient :
- `id` : L'identifiant unique.
- `name` : Le nom du fichier (ex: `photo.jpg`).
- `data` : Le vrai contenu du fichier stocké sous forme de tableau d'octets (`byte[]`).
- `keywords` : Une liste de mots-clés (`List<String>`).

#### 4. `Dao.java`
Une *Interface*. C'est une sorte de "contrat" que `ImageDao` doit respecter, définissant les fonctions de base : `create`, `retrieve`, `update`, `delete`.

---

## 🔵 Le Frontend (Vue.js 3)

Le Frontend est ce qui s'affiche dans le navigateur de l'utilisateur. Il fait des appels à l'API du Backend (grâce à la librairie `axios`) pour récupérer les données et les afficher.

### Fichiers et leurs rôles :

#### 1. `main.ts` & `App.vue`
- **`main.ts`** démarre l'application web, charge le routeur, et l'"attache" à la page `index.html`.
- **`App.vue`** est le squelette de l'application. Il contient le titre de la page ("PDL - L3") et la balise `<router-view>` qui permet d'afficher la page correspondante à l'URL actuelle.

#### 2. `components/Home.vue` (L'interface principale)
C'est là que toute la logique visuelle de la page d'accueil de la galerie se trouve.
- **La partie `<script setup>` (Logique TypeScript)** :
  - **`fetchImages()`** : Fait une requête `GET /images` au backend pour charger la liste des images disponibles et les met dans la variable `images`.
  - **`handleFileChange()`** : Détecte quand l'utilisateur choisit un fichier sur son ordinateur via l'input file.
  - **`uploadImage()`** : Prépare le fichier choisi et l'envoie au backend via une requête `POST /images`. Elle s'occupe aussi d'afficher un message de succès ou d'erreur (ex: si ce n'est pas un JPEG).
- **La partie `<template>` (Le code HTML dynamique)** :
  - Un formulaire `<input type="file">` pour uploader les images.
  - Un menu déroulant (`<select>`) qui liste toutes les images récupérées.
  - Une balise `<img :src="...">` qui affiche l'image sélectionnée en appelant directement l'URL du backend `http://localhost:8080/images/{id}`.

---

## 🔄 Comment tout cela interagit ? (Cycle de vie d'un Upload)

Imaginons que l'utilisateur veut uploader `vacances.jpeg` :

1. **Utilisateur** clique sur "Envoyer l'image" dans `Home.vue` (Frontend).
2. **`Home.vue`** envoie une requête HTTP `POST /images` contenant le fichier.
3. **`ImageController.java`** (Backend) reçoit la requête. Il vérifie que c'est bien une image JPEG. Il crée un objet `Image` et l'envoie à `ImageDao`.
4. **`ImageDao.java`** enregistre le fichier physique dans le dossier `backend/src/main/resources/images/vacances.jpeg` ET ajoute une ligne dans la base de données PostgreSQL pour se souvenir de cette image, en générant un nouvel ID (ex: `ID=5`).
5. **`ImageController.java`** répond au Frontend avec un "Code 200 OK".
6. **`Home.vue`** reçoit le OK, affiche un message "succès", et redemande la liste mise à jour des images au Backend (`fetchImages`).
7. L'utilisateur peut maintenant voir `vacances.jpeg` dans son menu déroulant !
