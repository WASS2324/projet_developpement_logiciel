# Roadmap de Sécurisation : Projet Image Gallery

Ce document définit la stratégie étape par étape pour résoudre les vulnérabilités identifiées dans le [SECURITY_AUDIT_REPORT.md](file:///home/saiy1n/extension/l2g/SECURITY_AUDIT_REPORT.md).

## 🛡️ Phase 1 : Urgences Absolues (Critique)
*Objectif : Stopper les fuites de données et les accès système non autorisés.*

1.  **Assainissement de l'historique Git** :
    *   Utiliser `git filter-repo` pour supprimer définitivement le fichier `backend/.env` de tous les commits passés.
    *   Changer immédiatement les mots de passe de la base de données.
2.  **Protection contre le Path Traversal** :
    *   Dans `ImageController`, utiliser `Paths.get().getFileName()` pour nettoyer les noms de fichiers avant enregistrement.
    *   Dans `ImageDao`, valider que tout chemin de fichier reste confiné dans le répertoire `images/`.
3.  **Masquage des données sensibles** :
    *   Ajouter `@JsonIgnore` sur le champ `passwordHash` de l'entité `User` pour éviter qu'il ne soit envoyé dans les réponses JSON.
4.  **Harcèlement des logs** :
    *   Désactiver `spring.jpa.show-sql` pour ne plus afficher les requêtes en clair dans la console.

---

## 🔐 Phase 2 : Renforcement de l'Authentification (Haute)
*Objectif : Passer d'un système temporaire à un système de production robuste.*

1.  **Migration vers les Sessions ou JWT** :
    *   Remplacer l'authentification HTTP Basic (stateless) par une gestion de session persistante ou des tokens JWT.
    *   Implémenter un véritable endpoint `/auth/logout`.
2.  **Activation de la protection CSRF** :
    *   Une fois les sessions en place, réactiver CSRF avec un `CookieCsrfTokenRepository`.
3.  **Validation stricte des entrées** :
    *   Ajouter `spring-boot-starter-validation`.
    *   Annoter les DTOs (`RegisterRequest`) avec `@NotBlank`, `@Email`, `@Size`.
4.  **Contrôle d'accès granulaire (IDOR)** :
    *   Vérifier systématiquement que l'utilisateur qui modifie un mot-clé est bien le propriétaire de l'image.

---

## 🏗️ Phase 3 : Hardening & Robustesse (Moyenne)
*Objectif : Protéger l'infrastructure contre les abus et les attaques par déni de service.*

1.  **Validation binaire des images** :
    *   Vérifier les "Magic Bytes" (signatures) des fichiers JPG/PNG avant de les écrire sur disque pour éviter l'upload de scripts malveillants.
2.  **Configuration CORS & Headers Sécurité** :
    *   Restreindre les domaines autorisés (CORS).
    *   Ajouter des headers CSP (Content Security Policy) et HSTS.
3.  **Rate Limiting** :
    *   Implémenter Bucket4j pour limiter le nombre de tentatives de login et d'uploads par minute/IP.
4.  **Nettoyage du code** :
    *   Supprimer `System.out.println` au profit d'un logger (SLF4J).
    *   Retirer `spring-boot-devtools` du scope runtime.
