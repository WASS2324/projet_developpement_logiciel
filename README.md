# L2G – Galerie d’Images (Image Gallery)

Ce repository contient une application **full-stack** (Frontend + Backend) servant de galerie d’images avec indexation (keywords), stockage disque et gestion de métadonnées.

![Interface de l'application](Doc/interace_site.png)

---

## Version française

### Objectif du projet
**L2G** est une application web qui permet :
- d’uploader des images (JPEG/PNG) via une interface web,
- de stocker ces images sur le disque serveur,
- d’indexer les images dans une base PostgreSQL (métadonnées + mots-clés),
- de rechercher / filtrer / supprimer des images.

### Architecture globale
Le projet est séparé en deux parties :

#### Backend (Java + Spring Boot)
- Dossier : `backend/`
- Serveur REST qui expose une API JSON et sert les fichiers images.
- Il utilise **PostgreSQL** pour stocker les métadonnées (images, keywords, dimensions) et le dossier `images/` pour stocker les fichiers réels.

Fichiers principaux :
- `backend/src/main/java/pdl/backend/BackendApplication.java` : point d’entrée Spring Boot.
- `backend/src/main/java/pdl/backend/Image.java` : modèle métier représentant une image.
- `backend/src/main/java/pdl/backend/Dao.java` : interface générique d’accès aux données.
- `backend/src/main/java/pdl/backend/ImageDao.java` : implémentation du DAO (BDD + disque). Création de la base, indexation au démarrage, CRUD et suppression.
- `backend/src/main/java/pdl/backend/ImageController.java` : contrôleur REST exposant les endpoints (upload, liste, suppression, recherche, métadonnées).
- `backend/src/main/java/pdl/backend/controllers/AuthController.java` : gestion de l'inscription et la connexion (sessions/cookies).
- `backend/src/main/java/pdl/backend/controllers/SocialController.java` : interactions sociales (commentaires et likes).
- `backend/src/main/resources/application.yaml` : configuration Spring Boot (connexion BDD, limitations de taille, port). Utilise les variables d’environnement définies dans `backend/.env`.

Tests :
- `backend/src/test/java/pdl/backend/BackendApplicationTests.java`
- `backend/src/test/java/pdl/backend/ImageControllerTests.java`
- `backend/src/test/java/pdl/backend/ImageDaoTests.java`
Le dossier d’images runtime (indexé au démarrage) se trouve dans `backend/images/`.
### Principales méthodes (backend)

#### `ImageController` (endpoints)
- `GET /images/{id}` : renvoie le binaire de l’image (content-type dynamique JPEG/PNG).
- `DELETE /images/{id}` : supprime l’image (BDD + fichier) et renvoie 204.
- `POST /images` : upload d’une image multipart (JPEG/PNG), insertion en BDD + disque.
- `GET /images` : liste JSON de toutes les images (id, nom, mots-clés).
- `GET /images/{id}/metadata` : retourne le nom + type + dimensions + mots-clés de l’image.
- `PUT /images/{id}/keywords?tag=` : ajoute un mot-clé à une image.
- `DELETE /images/{id}/keywords?tag=` : supprime un mot-clé d’une image.
- `GET /images/keywords` : liste de tous les mots-clés existants.
- `POST /images/search` : recherche combinée (ID / nom / mot-clé) avec filtres.
- `GET /images/{id}/similar?descriptor=[rgb|hsv|gradient]&number=...` : renvoie les images les plus proches selon les vecteurs (pgvector).

#### `AuthController` & `SocialController` (nouveautés)
- `POST /auth/register` : création d'un nouveau compte utilisateur.
- `POST /auth/login` : authentification et création d'une session.
- `POST /images/{id}/comments` : ajouter un commentaire sur une image.
- `GET /images/{id}/comments` : lister les commentaires d'une image.
- `POST /images/{id}/like` : ajouter ou retirer un "like" sur une image (bouton toggle).
- `GET /images/{id}/likes/count` : obtenir le nombre total de likes d'une image.

### Recherche de similarité d’images (pgvector)

La similarité est effectuée en comparant des **vecteurs de caractéristiques** extraits de l’image :
- **RGB** : histogramme de couleurs (512 dimensions)
- **HSV** : histogramme de teintes/saturation (64 dimensions)
- **Gradient** : histogramme de contours (18 dimensions)

✅ Le backend stocke ces vecteurs dans PostgreSQL grâce à l’extension **pgvector**.
La requête `GET /images/{id}/similar` retourne les images les plus proches en distance **cosine** (ou L2 selon l’implémentation de pgvector).

---

#### `ImageDao` (gestion BDD + disque)
- `afterPropertiesSet()` :
  - crée les tables (`images`, `image_keywords`) et ajoute l’extension `vector` si possible,
  - indexe les fichiers déjà présents dans `backend/images/`,
  - remplit le cache mémoire (`HashMap<Long, Image> images`).
- `create(Image)` : sauvegarde sur disque + insertion en BDD (dimensions + vecteurs + mots-clés).
- `retrieve(long)` / `retrieveAll()` : lecture en cache (pour rapidité) et renvoi d’objets `Image`.
- `delete(Image)` : supprime BDD + supprime le fichier du disque.
- `addKeyword(long, String)` / `removeKeyword(long, String)` : gestion des mots-clés.
- `getAllKeywords()` : renvoie tous les mots-clés (liste unique).
- `getSimilarImages(long, int, String)` : recherche par similarité via `pgvector` (rgb/hsv/gradient).

#### Frontend (Vue.js 3 + Vite)
- Dossier : `frontend/`
- Application SPA (Single-Page App) gérée avec **Vue 3** et **Vite**.

Fichiers principaux :
- `frontend/src/main.ts` : initialisation de l’application Vue.
- `frontend/src/App.vue` : composant racine.
- `frontend/src/components/Home.vue` : composant principal contenant la galerie, l’upload, la recherche et les actions (suppression, ajout de mots-clés, etc.).
- `frontend/src/components/Paint.vue` : studio de dessin créatif intégré (choix de couleurs, taille de pinceau, gomme, historique undo/redo, téléchargement local et sauvegarde directe en galerie).
- `frontend/vite.config.ts` : configuration du proxy pour rediriger les appels vers le backend (`localhost:8080`).

---

### Prérequis (pour exécuter localement)
- Java 21+ (OpenJDK 21 recommandé)
- Maven (le projet inclut `./mvnw`)
- Node.js + npm (pour le frontend)
- PostgreSQL (ou un conteneur Docker PostgreSQL)

---

## Exécution (local)

### 1) Backend
1. Copier ou adapter `backend/.env` :

```env
DATABASE_NAME=saarous
DATABASE_PASSWORD=6999
HOST_NAME=localhost
```

> `HOST_NAME` doit résoudre ("localhost" si vous utilisez Postgres en local).

2. Lancer le backend :

```bash
cd backend
./mvnw spring-boot:run
```

Le backend écoute par défaut sur **http://localhost:8080**.

### 2) Frontend
1. Installer les dépendances :

```bash
cd frontend
npm install
```

2. Lancer le frontend :

```bash
npm run dev
```

Le frontend s’ouvre en général sur **http://localhost:5173**.

---

## Comment ça fonctionne (flux principal)

1. Le frontend envoie des requêtes HTTP (GET/POST/DELETE) vers le backend.
2. Le backend stocke le binaire de l’image dans `images/` et les métadonnées dans PostgreSQL.
3. Les recherches / filtres utilisent l’index des mots-clés et les dimensions pour répondre rapidement.

---

## Structure des dossiers (courte)

- `backend/` : code Java + configuration + tests
- `frontend/` : code Vue + configuration frontend
- `images/` : dossier créé et utilisé par le backend pour stocker les images téléchargées
- `Doc/` : documentation technique (analyse, architecture, cahier des charges)

## Schéma de la base de données

Voici le schéma de la base utilisé par le backend (tables + relations) :

![Schéma de la base de données](Doc/DB/DB_structure.png)

---

## English version

### Project Goal
**L2G** is a web application that lets users upload images (JPEG/PNG), store them on disk, index metadata and keywords in a PostgreSQL database, and search/delete images.

### Overall Architecture
The project uses a **Client-Server** architecture:

#### Backend (Java + Spring Boot)
- Folder: `backend/`
- REST API serving JSON and binary image content.
- Uses **PostgreSQL** to store metadata and `images/` folder for actual files.

Main files:
- `backend/src/main/java/pdl/backend/BackendApplication.java`: Spring Boot entry point.
- `backend/src/main/java/pdl/backend/Image.java`: image business model.
- `backend/src/main/java/pdl/backend/Dao.java`: generic data access interface.
- `backend/src/main/java/pdl/backend/ImageDao.java`: DAO implementation (DB + disk). Initializes database and indexes images on startup.
- `backend/src/main/java/pdl/backend/ImageController.java`: REST controller (upload, list, delete, search, metadata).
- `backend/src/main/java/pdl/backend/controllers/AuthController.java`: handles user registration and login sessions.
- `backend/src/main/java/pdl/backend/controllers/SocialController.java`: handles comments and likes.
- `backend/src/main/resources/application.yaml`: Spring configuration (DB connection, file size limits, server port). Uses env variables from `backend/.env`.

Tests:
- `backend/src/test/java/pdl/backend/BackendApplicationTests.java`
- `backend/src/test/java/pdl/backend/ImageControllerTests.java`
- `backend/src/test/java/pdl/backend/ImageDaoTests.java`

#### Frontend (Vue.js 3 + Vite)
- Folder: `frontend/`
- SPA using **Vue 3** and **Vite**.

Main files:
- `frontend/src/main.ts`: Vue app bootstrap.
- `frontend/src/App.vue`: root component.
- `frontend/src/components/Home.vue`: main UI component (gallery, upload, search, delete, keywords).
- `frontend/src/components/Paint.vue`: built-in drawing studio (brush size, colors, eraser, undo/redo history, local download, and direct save to gallery).
- `frontend/vite.config.ts`: proxy settings to forward API calls to backend (`localhost:8080`).

---

### Prerequisites (local run)
- Java 21+
- Maven (`./mvnw` included)
- Node.js + npm
- PostgreSQL (or Docker Postgres)

---

## Run locally

### 1) Backend
Update `backend/.env` with your DB settings:

```env
DATABASE_NAME=saarous
DATABASE_PASSWORD=6999
HOST_NAME=localhost
```

Then run:

```bash
cd backend
./mvnw spring-boot:run
```

Backend will run at **http://localhost:8080**.

### Génération de la documentation JavaDoc (backend)
Pour générer la documentation Javadoc du backend (Java) :

```bash
cd backend
./mvnw javadoc:javadoc
```

Les fichiers générés sont placés dans :

- `backend/target/reports/apidocs/index.html`

(Ouvrez ce fichier dans un navigateur pour voir la documentation API.)

### 2) Frontend
Install dependencies:

```bash
cd frontend
npm install
```

Start the dev server:

```bash
npm run dev
```

The UI will launch at **http://localhost:5173**.

---

## How it works (main flow)

1. Frontend sends HTTP requests (GET/POST/DELETE) to the backend.
2. Backend writes the image binary to `images/` and saves metadata in PostgreSQL.
3. Searches/filters use keywords and dimensions to respond quickly.

---

## Folder structure (short)

- `backend/`: Java backend + configuration + tests
- `frontend/`: Vue frontend + configuration
- `images/`: folder used to store uploaded images (created at runtime)
- `Doc/`: technical documentation (architecture, analysis, specifications)
