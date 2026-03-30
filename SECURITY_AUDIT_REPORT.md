# Rapport d'Audit de Sécurité — Application Image Gallery (Spring Boot + Vue.js)

**Date :** 30 mars 2026
**Auditeur :** Claude Code (Anthropic)
**Branche auditée :** `features/loginPage`
**Périmètre :** Backend Spring Boot + Frontend Vue.js/Vite

---

## Résumé Exécutif

L'application présente **5 vulnérabilités CRITIQUES, 8 HAUTES, 10 MOYENNES et 5 FAIBLES**.
Les failles les plus graves permettent : exposition définitive des credentials en base de données, traversée de chemin (écriture arbitraire sur le système de fichiers), absence totale de protection CSRF, et absence de session réelle malgré une interface de login.

---

## Table des Vulnérabilités

| ID | Sévérité | Catégorie OWASP | Description |
|---|---|---|---|
| CRIT-1 | 🔴 Critique | A02/A05 | Credentials DB commités dans git |
| CRIT-2 | 🔴 Critique | A01/A05 | CSRF désactivé globalement |
| CRIT-3 | 🔴 Critique | A07 | Auth HTTP Basic stateless — pas de session, pas de logout |
| CRIT-4 | 🔴 Critique | A01/A03 | Path traversal via `getOriginalFilename()` |
| CRIT-5 | 🔴 Critique | A03 | Construction SQL dynamique (risque injection) |
| HIGH-1 | 🟠 Haute | A01 | IDOR — tout utilisateur peut modifier les keywords d'autrui |
| HIGH-2 | 🟠 Haute | A04/A08 | Validation type fichier par Content-Type uniquement (pas de magic bytes) |
| HIGH-3 | 🟠 Haute | A03/A07 | Aucune validation des champs à l'inscription |
| HIGH-4 | 🟠 Haute | A05 | Pas de quota upload ni rate limiting — DoS disque/mémoire |
| HIGH-5 | 🟠 Haute | A05 | Spring Boot DevTools actif en runtime |
| HIGH-6 | 🟠 Haute | A05 | Aucune configuration CORS dans Spring Security |
| HIGH-7 | 🟠 Haute | A02 | `passwordHash` non annoté `@JsonIgnore` |
| HIGH-8 | 🟠 Haute | A09 | `show-sql: true` — logs de toutes les requêtes SQL |
| MED-1 | 🟡 Moyenne | A01 | IDOR keywords (absence de vérification de propriété) |
| MED-2 | 🟡 Moyenne | A09 | Stack traces via `e.printStackTrace()` en stdout |
| MED-3 | 🟡 Moyenne | A04 | Paramètre `number` sans borne maximale |
| MED-4 | 🟡 Moyenne | A07 | Pas de rate limiting sur `/auth/login` (brute-force) |
| MED-5 | 🟡 Moyenne | A04 | Accès réflexif aux champs privés (`setAccessible(true)`) |
| MED-6 | 🟡 Moyenne | A04 | Pas de limite de longueur sur le contenu des commentaires |
| MED-7 | 🟡 Moyenne | A02 | `passwordHash` exposable via réponse JSON |
| MED-8 | 🟡 Moyenne | A05 | `vite-plugin-vue-devtools` chargé sans condition |
| MED-9 | 🟡 Moyenne | A05 | Aucun header Content Security Policy |
| MED-10 | 🟡 Moyenne | A03 | XSS stocké latent — contenu commentaire non sanitisé |
| LOW-1 | 🔵 Faible | A05 | `IMAGE_DIR` chemin relatif — dépendant du répertoire de démarrage |
| LOW-2 | 🔵 Faible | A04 | Race condition sur le compteur statique d'ID image |
| LOW-3 | 🔵 Faible | Info | Emails des développeurs dans le dépôt git |
| LOW-4 | 🔵 Faible | A09 | Pas de framework de logging — usernames loggés via `System.out` |
| LOW-5 | 🔵 Faible | A01 | Pas de guards de route côté frontend |

---

## Détail des Vulnérabilités

---

### CRIT-1 — Credentials base de données commités dans git

**Fichier :** `backend/.env` (suivi par git malgré `.gitignore`)
**OWASP :** A02:2021 Cryptographic Failures / A05:2021 Security Misconfiguration

```
# Credentials exposés dans l'historique git sur plusieurs commits
DATABASE_NAME=ankasdi
DATABASE_USER=ankasdi
DATABASE_PASSWORD=anismca1
DATABASE_PORT=5433

# Second jeu (commit plus ancien)
DATABASE_NAME=saarous
DATABASE_PASSWORD=6999
```

Et dans `setup_env.sh` ligne 13 :
```bash
sudo -u postgres psql -c "DO \$\$ BEGIN IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'saarous') THEN CREATE ROLE saarous LOGIN PASSWORD '6999'; END IF; END \$\$;"
```

**Impact :** Toute personne ayant accès au dépôt git (y compris via l'historique) peut récupérer les credentials avec `git show <commit>:backend/.env`. Ces credentials sont **permanents dans l'historique** même si le fichier est supprimé.

**Remédiation :**
1. **Changer immédiatement** tous les mots de passe exposés.
2. Purger le fichier de l'historique git :
   ```bash
   git filter-repo --path backend/.env --invert-paths
   # OU
   git filter-branch --force --index-filter \
     "git rm --cached --ignore-unmatch backend/.env" \
     --prune-empty --tag-name-filter cat -- --all
   ```
3. Utiliser des variables d'environnement injectées par le système de déploiement, jamais des fichiers `.env` commités.
4. Ajouter `backend/.env` dans `.gitignore` **avant** de créer le fichier.

---

### CRIT-2 — CSRF désactivé globalement

**Fichier :** `backend/src/main/java/pdl/backend/config/SecurityConfig.java`, ligne 20
**OWASP :** A01:2021 Broken Access Control

```java
// SecurityConfig.java, ligne 20
.csrf(csrf -> csrf.disable())
```

**Impact :** N'importe quel site malveillant peut déclencher des requêtes authentifiées à la place de l'utilisateur (upload d'images, suppression, ajout de keywords, commentaires, likes) car le navigateur envoie automatiquement le header `Authorization: Basic ...`.

**Remédiation :**
```java
// Après migration vers sessions : utiliser CookieCsrfTokenRepository
.csrf(csrf -> csrf
    .csrfTokenRepository(CookieCsrfTokenRepository.withHttpOnlyFalse())
    .csrfTokenRequestHandler(new SpaCsrfTokenRequestHandler())
)
```

---

### CRIT-3 — HTTP Basic Auth stateless — pas de vraie session

**Fichier :** `backend/src/main/java/pdl/backend/controllers/AuthController.java`, lignes 52–62
**OWASP :** A07:2021 Identification and Authentication Failures

```java
// AuthController.java — authentifie mais ne crée pas de session persistante
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
    Authentication authentication = authenticationManager.authenticate(
        new UsernamePasswordAuthenticationToken(loginRequest.getUsername(), loginRequest.getPassword())
    );
    SecurityContextHolder.getContext().setAuthentication(authentication);
    return ResponseEntity.ok("Login successful"); // session non persistée
}
```

**Problèmes :**
- Le `SecurityContext` n'est pas persisté entre les requêtes
- Aucun mécanisme de logout
- Aucun rate limiting / lockout sur les tentatives d'authentification
- L'endpoint `/auth/login` est effectivement non fonctionnel pour la gestion de session

**Remédiation :**
```java
// Option 1 : JWT
// Générer un token JWT signé et le retourner dans la réponse
// Le client l'inclut dans Authorization: Bearer <token>

// Option 2 : Session HTTP
@PostMapping("/login")
public ResponseEntity<?> login(@RequestBody LoginRequest req, HttpSession session) {
    Authentication auth = authenticationManager.authenticate(...);
    SecurityContextHolder.getContext().setAuthentication(auth);
    session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                         SecurityContextHolder.getContext());
    return ResponseEntity.ok().build();
}
```

Pour le logout :
```java
@PostMapping("/logout")
public ResponseEntity<?> logout(HttpSession session) {
    session.invalidate();
    SecurityContextHolder.clearContext();
    return ResponseEntity.ok().build();
}
```

---

### CRIT-4 — Path Traversal via `getOriginalFilename()`

**Fichier :** `backend/src/main/java/pdl/backend/ImageController.java`, ligne 121 ; `ImageDao.java`, lignes 221, 332
**OWASP :** A01:2021 Broken Access Control / A03:2021 Injection

```java
// ImageController.java, ligne 121 — nom non sanitisé
Image img = new Image(file.getOriginalFilename(), file.getBytes());

// ImageDao.java, ligne 221 — écriture avec chemin arbitraire
try (FileOutputStream fos = new FileOutputStream(IMAGE_DIR + img.getName())) {
    fos.write(img.getData());
}

// ImageDao.java, ligne 332 — suppression avec chemin arbitraire
Files.deleteIfExists(Paths.get(IMAGE_DIR + img.getName()));
```

**Impact :** Un attaquant peut uploader un fichier nommé `../../etc/cron.d/evil` ou `../application.yaml` pour écrire ou supprimer des fichiers arbitraires sur le système de fichiers.

**Remédiation :**
```java
// ImageController.java — sanitiser le nom AVANT de créer l'objet Image
String originalName = file.getOriginalFilename();
if (originalName == null || originalName.isBlank()) {
    return ResponseEntity.badRequest().body("Nom de fichier invalide");
}
// Extraire uniquement le nom de fichier (supprime les composants de chemin)
String safeName = Paths.get(originalName).getFileName().toString();
// Rejeter les noms suspects
if (safeName.contains("..") || safeName.contains("/") || safeName.contains("\\")) {
    return ResponseEntity.badRequest().body("Nom de fichier non autorisé");
}
// Ajouter un UUID pour éviter les collisions et les noms malveillants
String uniqueName = UUID.randomUUID() + "_" + safeName;
Image img = new Image(uniqueName, file.getBytes());

// ImageDao.java — valider que le chemin résolu reste dans IMAGE_DIR
Path base = Paths.get(IMAGE_DIR).toAbsolutePath().normalize();
Path resolved = base.resolve(img.getName()).normalize();
if (!resolved.startsWith(base)) {
    throw new SecurityException("Tentative de path traversal détectée");
}
```

---

### CRIT-5 — Construction SQL dynamique (risque injection)

**Fichier :** `backend/src/main/java/pdl/backend/ImageDao.java`, lignes 439–443
**OWASP :** A03:2021 Injection

```java
// ImageDao.java, lignes 439–443 — colonne injectée dans la requête SQL
String sql = "SELECT id, " + column + " <-> (SELECT " + column
           + " FROM images WHERE id = ?) AS distance "
           + "FROM images WHERE id != ? ORDER BY distance ASC LIMIT ?";
return jdbcTemplate.queryForList(sql, id, id, limit);
```

**Contexte :** La valeur `column` est bien validée par un switch en amont, mais le pattern est architecturalement dangereux. Toute modification future qui contourne la validation est immédiatement une injection SQL.

**Remédiation :**
```java
// Utiliser un enum et mapper vers des noms de colonnes vérifiés statiquement
private static final Map<String, String> ALLOWED_COLUMNS = Map.of(
    "rgb", "rgb_histogram",
    "hsv", "hsv_histogram",
    "gradient", "gradient_histogram"
);

private String resolveColumn(String descriptor) {
    String col = ALLOWED_COLUMNS.get(descriptor.toLowerCase());
    if (col == null) throw new IllegalArgumentException("Descriptor invalide : " + descriptor);
    return col;
}
```

---

### HIGH-1 / MED-1 — IDOR sur les endpoints Keywords

**Fichier :** `backend/src/main/java/pdl/backend/ImageController.java`, lignes 191–217
**OWASP :** A01:2021 Broken Access Control

```java
// Aucune vérification de propriété — tout utilisateur authentifié peut modifier
@RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
public ResponseEntity<?> addKeyword(@PathVariable long id, @RequestParam("tag") String tag) {
    imageDao.addKeyword(id, tag); // aucun check userId
    return ResponseEntity.noContent().build();
}
```

Comparer avec `deleteImage` qui fait correctement :
```java
// Bon exemple déjà en place dans deleteImage
if (image.getUserId() != null && !image.getUserId().equals(user.getId())) {
    return ResponseEntity.status(HttpStatus.FORBIDDEN).body("You are not the owner of this image");
}
```

**Remédiation :** Appliquer le même pattern dans `addKeyword` et `removeKeyword` :
```java
@RequestMapping(value = "/images/{id}/keywords", method = RequestMethod.PUT)
public ResponseEntity<?> addKeyword(@PathVariable long id, @RequestParam("tag") String tag,
                                     Authentication authentication) {
    return imageDao.retrieve(id).map(image -> {
        UserDetails user = (UserDetails) authentication.getPrincipal();
        User dbUser = userRepository.findByUsername(user.getUsername()).orElseThrow();
        if (image.getUserId() != null && !image.getUserId().equals(dbUser.getId())) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).build();
        }
        imageDao.addKeyword(id, tag);
        return ResponseEntity.noContent().build();
    }).orElseGet(() -> ResponseEntity.notFound().build());
}
```

---

### HIGH-2 — Validation du type de fichier insuffisante

**Fichier :** `backend/src/main/java/pdl/backend/ImageController.java`, lignes 110–113 ; `ImageDao.java`, ligne 221
**OWASP :** A04:2021 Insecure Design

```java
// Contrôle uniquement le Content-Type header — entièrement contrôlé par l'attaquant
if (!MediaType.IMAGE_JPEG_VALUE.equals(file.getContentType())
    && !MediaType.IMAGE_PNG_VALUE.equals(file.getContentType())) {
    return ResponseEntity.status(HttpStatus.UNSUPPORTED_MEDIA_TYPE).build();
}

// PIRE : le fichier est écrit sur disque AVANT validation par BoofCV
try (FileOutputStream fos = new FileOutputStream(IMAGE_DIR + img.getName())) {
    fos.write(img.getData()); // fichier malveillant déjà sur le disque
}
indexExistingFile(img); // validation tardive
```

**Remédiation :**
```java
// 1. Vérifier les magic bytes (signatures binaires)
private static boolean isValidImageBytes(byte[] data) {
    if (data == null || data.length < 4) return false;
    // JPEG : FF D8 FF
    if (data[0] == (byte)0xFF && data[1] == (byte)0xD8 && data[2] == (byte)0xFF) return true;
    // PNG : 89 50 4E 47
    if (data[0] == (byte)0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47) return true;
    return false;
}

// 2. Valider AVANT d'écrire sur disque
@Override
public void create(final Image img) {
    if (!isValidImageBytes(img.getData())) {
        throw new IllegalArgumentException("Format de fichier non autorisé");
    }
    // Écriture seulement après validation
    try (FileOutputStream fos = new FileOutputStream(resolvedPath(img.getName()))) {
        fos.write(img.getData());
    } catch (IOException e) {
        log.error("Erreur écriture fichier image", e);
        throw new RuntimeException("Impossible d'écrire l'image", e);
    }
    indexExistingFile(img);
}
```

---

### HIGH-3 — Aucune validation des champs à l'inscription

**Fichier :** `backend/src/main/java/pdl/backend/DTO/RegisterRequest.java`
**OWASP :** A03:2021 Injection / A07:2021 Identification and Authentication Failures

```java
// Aucune annotation de validation
@Data
public class RegisterRequest {
    private String username;  // peut être vide, null, ou 1 million de caractères
    private String email;     // n'importe quelle chaîne acceptée
    private String password;  // mot de passe vide accepté
}
```

**Remédiation :**
```java
// RegisterRequest.java
@Data
public class RegisterRequest {
    @NotBlank(message = "Le nom d'utilisateur est requis")
    @Size(min = 3, max = 50, message = "Le nom d'utilisateur doit faire entre 3 et 50 caractères")
    @Pattern(regexp = "^[a-zA-Z0-9_-]+$", message = "Caractères non autorisés dans le nom d'utilisateur")
    private String username;

    @NotBlank(message = "L'email est requis")
    @Email(message = "Format d'email invalide")
    @Size(max = 255)
    private String email;

    @NotBlank(message = "Le mot de passe est requis")
    @Size(min = 8, max = 72, message = "Le mot de passe doit faire entre 8 et 72 caractères")  // 72 = limite BCrypt
    private String password;
}

// AuthController.java — activer la validation
@PostMapping("/register")
public ResponseEntity<?> register(@Valid @RequestBody RegisterRequest request) { ... }
```

> **Note :** BCrypt est limité à 72 caractères. Un mot de passe plus long est silencieusement tronqué. Limiter à 72 évite un faux sentiment de sécurité ET un vecteur DoS (BCrypt sur 1 Mo est coûteux en CPU).

---

### HIGH-4 — Pas de quota d'upload ni de rate limiting (DoS)

**Fichier :** `backend/src/main/resources/application.yaml`, lignes 5–7 ; `ImageDao.java`, ligne 38
**OWASP :** A05:2021 Security Misconfiguration

```java
// ImageDao.java — images complètes en mémoire (heap exhaustion possible)
private final Map<Long, Image> images = new HashMap<>();
```

```yaml
# application.yaml — limite multipart mais pas de quota global
max-file-size: 10MB
max-request-size: 10MB
```

**Remédiation :**
1. Ajouter un filtre de rate limiting (ex. Bucket4j) sur les endpoints d'upload
2. Limiter le nombre d'images par utilisateur
3. Implémenter une stratégie de cache (ne pas stocker tous les bytes en mémoire)
4. Configurer des limites OS-level sur le répertoire images (quota disque)

---

### HIGH-5 — Spring Boot DevTools actif en runtime

**Fichier :** `backend/pom.xml`, lignes 39–43
**OWASP :** A05:2021 Security Misconfiguration

```xml
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>runtime</scope>  <!-- actif en production ! -->
    <optional>true</optional>
</dependency>
```

**Remédiation :**
```xml
<!-- Garder uniquement en scope provided pour éviter l'inclusion dans le JAR -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-devtools</artifactId>
    <scope>provided</scope>  <!-- ou supprimer complètement -->
    <optional>true</optional>
</dependency>
```

---

### HIGH-6 — Aucune configuration CORS

**Fichier :** `backend/src/main/java/pdl/backend/config/SecurityConfig.java` (absent)
**OWASP :** A05:2021 Security Misconfiguration

**Remédiation :**
```java
// SecurityConfig.java
@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();
    config.setAllowedOrigins(List.of("https://votre-domaine.com")); // jamais "*" avec credentials
    config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
    config.setAllowedHeaders(List.of("Authorization", "Content-Type", "X-XSRF-TOKEN"));
    config.setAllowCredentials(true);
    config.setMaxAge(3600L);
    UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
    source.registerCorsConfiguration("/**", config);
    return source;
}

// Dans la chaîne de sécurité :
.cors(cors -> cors.configurationSource(corsConfigurationSource()))
```

---

### HIGH-7 / MED-7 — `passwordHash` non protégé de la sérialisation JSON

**Fichier :** `backend/src/main/java/pdl/backend/entities/User.java`, ligne 27
**OWASP :** A02:2021 Cryptographic Failures

```java
// User.java — aucun @JsonIgnore
private String passwordHash;
```

**Remédiation :**
```java
import com.fasterxml.jackson.annotation.JsonIgnore;

@JsonIgnore
private String passwordHash;
```

---

### HIGH-8 — `show-sql: true` en production

**Fichier :** `backend/src/main/resources/application.yaml`, ligne 13
**OWASP :** A09:2021 Security Logging and Monitoring Failures

```yaml
show-sql: true  # journalise toutes les requêtes SQL avec paramètres
```

**Remédiation :**
```yaml
# application.yaml
spring:
  jpa:
    show-sql: false  # désactiver en production
    properties:
      hibernate:
        format_sql: false
```

---

### MED-4 — Pas de rate limiting sur `/auth/login` (brute-force)

**Fichier :** `backend/src/main/java/pdl/backend/controllers/AuthController.java`
**OWASP :** A07:2021 Identification and Authentication Failures

**Remédiation avec Bucket4j :**
```java
// LoginRateLimitFilter.java
@Component
public class LoginRateLimitFilter extends OncePerRequestFilter {
    private final Cache<String, Bucket> buckets = Caffeine.newBuilder()
        .expireAfterWrite(1, TimeUnit.HOURS).build();

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res,
                                    FilterChain chain) throws ServletException, IOException {
        if (req.getRequestURI().equals("/auth/login") && req.getMethod().equals("POST")) {
            String ip = req.getRemoteAddr();
            Bucket bucket = buckets.get(ip, k -> Bucket.builder()
                .addLimit(Bandwidth.classic(5, Refill.intervally(5, Duration.ofMinutes(1))))
                .build());
            if (!bucket.tryConsume(1)) {
                res.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
                return;
            }
        }
        chain.doFilter(req, res);
    }
}
```

---

### MED-6 — Pas de limite de longueur sur les commentaires

**Fichier :** `backend/src/main/java/pdl/backend/controllers/SocialController.java`, lignes 101–103

```java
// Seul le vide est rejeté — un commentaire de 1 Go est accepté
if (content == null || content.trim().isEmpty()) {
    return ResponseEntity.badRequest().body("Comment content cannot be empty");
}
```

**Remédiation :**
```java
if (content == null || content.trim().isEmpty()) {
    return ResponseEntity.badRequest().body("Le commentaire ne peut pas être vide");
}
if (content.length() > 2000) {
    return ResponseEntity.badRequest().body("Le commentaire ne peut pas dépasser 2000 caractères");
}
```

---

### MED-8 — Vue DevTools chargé sans condition

**Fichier :** `frontend/vite.config.ts`, ligne 6

```typescript
plugins: [vue(), vueDevTools()],  // actif aussi en production build
```

**Remédiation :**
```typescript
import { defineConfig, loadEnv } from 'vite'

export default defineConfig(({ mode }) => {
  const isDev = mode === 'development'
  return {
    plugins: [
      vue(),
      ...(isDev ? [vueDevTools()] : []),
    ],
    // ...
  }
})
```

---

### MED-9 — Aucun header de sécurité HTTP (CSP)

**Fichier :** `SecurityConfig.java` (absent)
**OWASP :** A05:2021 Security Misconfiguration

**Remédiation :**
```java
// SecurityConfig.java
.headers(headers -> headers
    .contentSecurityPolicy(csp -> csp.policyDirectives(
        "default-src 'self'; " +
        "script-src 'self'; " +
        "style-src 'self' 'unsafe-inline'; " +
        "img-src 'self' data: blob:; " +
        "connect-src 'self'; " +
        "frame-ancestors 'none';"
    ))
    .frameOptions(frame -> frame.deny())
    .contentTypeOptions(Customizer.withDefaults())
    .referrerPolicy(referrer ->
        referrer.policy(ReferrerPolicyHeaderWriter.ReferrerPolicy.STRICT_ORIGIN_WHEN_CROSS_ORIGIN))
)
```

---

### LOW-5 — Pas de guards de routes côté frontend

**Fichier :** `frontend/src/router.ts`

```typescript
// Aucune vérification d'authentification
const routes: Array<RouteRecordRaw> = [
  { path: "/", component: () => import("./HomePage.vue") },
  { path: "/paint", component: () => import("./PaintPage.vue") },
  { path: "/login", component: () => import("./SignInUpPage.vue") }
];
```

**Remédiation :**
```typescript
// router.ts
router.beforeEach((to, from, next) => {
  const publicRoutes = ['/login'];
  const isAuthenticated = !!localStorage.getItem('authToken'); // ou store Pinia
  if (!publicRoutes.includes(to.path) && !isAuthenticated) {
    next('/login');
  } else {
    next();
  }
});
```

---

## Plan de Remédiation Priorisé

### Priorité 1 — Immédiat (avant tout déploiement)

| Action | Fichier(s) |
|--------|-----------|
| Changer tous les mots de passe exposés | DB + .env |
| Purger `.env` de l'historique git | `git filter-repo` |
| Sanitiser `getOriginalFilename()` (path traversal) | `ImageController.java`, `ImageDao.java` |
| Ajouter `@JsonIgnore` sur `passwordHash` | `User.java` |
| Désactiver `show-sql` | `application.yaml` |

### Priorité 2 — Court terme (sprint suivant)

| Action | Fichier(s) |
|--------|-----------|
| Remplacer HTTP Basic par JWT ou sessions | `SecurityConfig.java`, `AuthController.java` |
| Réactiver CSRF avec `CookieCsrfTokenRepository` | `SecurityConfig.java` |
| Valider les magic bytes avant écriture sur disque | `ImageDao.java` |
| Ajouter `@Valid` + annotations Bean Validation sur DTOs | `RegisterRequest.java`, `AuthController.java` |
| Ajouter vérification de propriété sur keywords | `ImageController.java` |
| Configurer CORS dans Spring Security | `SecurityConfig.java` |

### Priorité 3 — Moyen terme

| Action | Fichier(s) |
|--------|-----------|
| Rate limiting sur `/auth/login` (Bucket4j) | Nouveau filtre |
| Supprimer Spring Boot DevTools du scope runtime | `pom.xml` |
| Ajouter headers CSP + sécurité HTTP | `SecurityConfig.java` |
| Limiter la taille des commentaires | `SocialController.java` |
| Borner le paramètre `number` dans la recherche | `ImageController.java` |
| Guards de routes Vue Router | `router.ts` |
| Conditionner Vue DevTools au mode développement | `vite.config.ts` |
| Migrer vers SLF4J/Logback (supprimer `System.out`) | Tous les fichiers Java |

---

## Références

- [OWASP Top 10 2021](https://owasp.org/Top10/)
- [OWASP Path Traversal](https://owasp.org/www-community/attacks/Path_Traversal)
- [Spring Security Reference](https://docs.spring.io/spring-security/reference/)
- [Bucket4j Rate Limiting](https://bucket4j.com/)
- [git-filter-repo](https://github.com/newren/git-filter-repo)
- [OWASP File Upload Cheat Sheet](https://cheatsheetseries.owasp.org/cheatsheets/File_Upload_Cheat_Sheet.html)
