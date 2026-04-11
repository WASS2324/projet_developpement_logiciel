# L2G – Galerie d'Images (Image Gallery)

Application **full-stack** de galerie d'images avec authentification, interactions sociales, recherche par similarité et pipeline CI/CD.

### Aperçu de l'application

![Galerie d'Images](Doc/interace_site.webp)
![Studio de Peinture](Doc/paint_page.webp)
![Page de Profil](Doc/profile_page.webp)

---

## Architecture globale

Le projet suit une architecture **Client-Serveur** en deux parties distinctes :

| Couche | Technologie | Dossier |
|--------|-------------|---------|
| Backend | Java 21 + Spring Boot 3.5 | `backend/` |
| Frontend | Vue.js 3 + Vite + TypeScript | `frontend/` |
| Base de données | PostgreSQL + pgvector | — |

![Schéma de la base de données](Doc/DB_struct.png)

---

## Backend (Spring Boot)

### Fichiers principaux

| Fichier | Rôle |
|---------|------|
| `BackendApplication.java` | Point d'entrée Spring Boot |
| `Image.java` | Modèle métier image |
| `ImageDao.java` | DAO : persistance BDD + disque, cache mémoire, indexation au démarrage |
| `ImageController.java` | Endpoints REST images (CRUD, recherche, similarité, keywords) |
| `controllers/AuthController.java` | Inscription, connexion, déconnexion (sessions) |
| `controllers/SocialController.java` | Likes et commentaires |
| `config/SecurityConfig.java` | Configuration Spring Security (CORS, CSRF, sessions) |
| `config/RateLimitFilter.java` | Rate limiting sur `/auth/login` (Bucket4j) |
| `application.yaml` | Configuration Spring Boot (BDD, taille fichiers, port) |

### Endpoints API

#### Images
| Méthode | URL | Description | Auth |
|---------|-----|-------------|------|
| `GET` | `/images` | Liste toutes les images (id, nom, keywords) | Non |
| `GET` | `/images/{id}` | Binaire de l'image (JPEG/PNG) | Non |
| `GET` | `/images/{id}/metadata` | Métadonnées (nom, dimensions, keywords) | Non |
| `POST` | `/images` | Upload d'une image (multipart JPEG/PNG) | Oui |
| `DELETE` | `/images/{id}` | Supprime une image (owner uniquement) | Oui |
| `PUT` | `/images/{id}/keywords?tag=` | Ajoute un mot-clé (owner uniquement) | Oui |
| `DELETE` | `/images/{id}/keywords?tag=` | Supprime un mot-clé (owner uniquement) | Oui |
| `GET` | `/images/keywords` | Tous les mots-clés existants | Non |
| `POST` | `/images/search` | Recherche par ID / nom / mot-clé | Non |
| `GET` | `/images/{id}/similar` | Images similaires (rgb/hsv/gradient/ai) | Non |
| `GET` | `/images/{id}/similar-roi` | Images similaires par région d'intérêt | Non |
| `GET` | `/images/mine` | Images de l'utilisateur connecté | Oui |
| `GET` | `/images/favorites` | Images likées par l'utilisateur | Oui |

#### Authentification
| Méthode | URL | Description |
|---------|-----|-------------|
| `POST` | `/auth/register` | Créer un compte |
| `POST` | `/auth/login` | Se connecter (session) |
| `POST` | `/auth/logout` | Se déconnecter |

#### Social
| Méthode | URL | Description | Auth |
|---------|-----|-------------|------|
| `POST` | `/images/{id}/like` | Liker une image | Oui |
| `DELETE` | `/images/{id}/like` | Retirer son like | Oui |
| `GET` | `/images/{id}/likes/count` | Nombre de likes | Non |
| `GET` | `/images/{id}/like/state` | L'utilisateur a-t-il liké ? | Oui |
| `POST` | `/images/{id}/comments` | Ajouter un commentaire (max 1000 chars) | Oui |
| `GET` | `/images/{id}/comments` | Lire les commentaires | Non |

### Recherche de similarité (pgvector)

Les images sont comparées via des **vecteurs de caractéristiques** calculés par BoofCV et DJL (ResNet50) :

| Descripteur | Dimensions | Description |
|-------------|------------|-------------|
| `rgb` | 512 | Histogramme de couleurs RGB |
| `hsv` | 64 | Histogramme teintes/saturation |
| `gradient` | 18 | Histogramme de contours |
| `ai` | 1000 | Vecteur ResNet50 (deep learning) |

Les vecteurs sont stockés dans PostgreSQL via l'extension **pgvector** et la distance utilisée est la distance L2 (`<->`).

---

## Tests

| Fichier | Couverture |
|---------|------------|
| `BackendApplicationTests.java` | Démarrage du contexte Spring |
| `ImageControllerTests.java` | CRUD images, upload, keywords (owner/non-owner/404), CSRF |
| `ImageDaoTests.java` | Initialisation DAO, indexation fichiers valides/invalides |
| `SocialControllerTests.java` | Commentaires (succès, vide, trop long, limite 1000), likes, auth |

Lancer les tests :
```bash
cd backend
mvn test
```

---

## Sécurité

Un audit de sécurité OWASP Top 10 a été réalisé sur l'ensemble de l'application.

**Vulnérabilités traitées :**
- Protection contre le Path Traversal (`getOriginalFilename()` sanitisé)
- Validation des Magic Bytes avant écriture sur disque
- IDOR corrigé sur les endpoints keywords (vérification du propriétaire)
- `@JsonIgnore` sur `passwordHash`
- Sessions persistantes (remplacement HTTP Basic stateless)
- CSRF réactivé (`CookieCsrfTokenRepository`)
- Rate limiting sur `/auth/login` (Bucket4j)
- Configuration CORS restrictive
- Headers de sécurité HTTP (CSP, X-Frame-Options, etc.)
- `show-sql: false` en production

---

## Prérequis

- Java 21+ (OpenJDK 21 recommandé)
- Maven (le projet inclut `./mvnw`)
- Node.js + npm
- PostgreSQL avec l'extension `pgvector`

---

### 1. Installation Automatisée (Recommandé)

Vous pouvez configurer l'ensemble de l'environnement (base de données local, .env, dépendances frontend) avec le script fourni :

```bash
chmod +x setup_env.sh
./setup_env.sh
```

### 2. Installation manuelle

### 2. Variables d'environnement

Créer `backend/.env` (ce fichier ne doit **jamais** être commité) :

```env
DATABASE_NAME=<nom_de_la_base>
DATABASE_USER=<utilisateur>
DATABASE_PASSWORD=<mot_de_passe>
DATABASE_PORT=5432
HOST_NAME=localhost
```

### 3. Backend

```bash
cd backend
./mvnw spring-boot:run
```

Le backend écoute sur **http://localhost:8080**.

### 4. Frontend

```bash
cd frontend
npm install
npm run dev
```

Le frontend s'ouvre sur **http://localhost:5173**.

---

## Structure du projet

```
l2g/
├── backend/
│   ├── src/
│   │   ├── main/java/pdl/backend/   # Code source Java
│   │   └── test/java/pdl/backend/   # Tests unitaires
│   ├── images/                       # Images runtime (indexées au démarrage)
│   └── pom.xml
├── frontend/
│   └── src/                         # Code Vue.js
├── Doc/                             # Schémas et captures d'écran
├── .gitlab-ci.yml                   # Pipeline CI/CD (build + test)
└── setup_env.sh                     # Script d'initialisation environnement
```

---

## CI/CD

Le pipeline GitLab (`.gitlab-ci.yml`) exécute automatiquement à chaque push :
1. **build** — compilation Maven
2. **test** — `mvn test` (32 tests)
