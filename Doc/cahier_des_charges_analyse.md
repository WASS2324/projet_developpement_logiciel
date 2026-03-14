# Analyse des Besoins (Cahier des charges) - Projet L2G

Voici l'analyse complète du projet par rapport au cahier des charges (`besoins.pdf`). Plusieurs fonctionnalités du Backend sont déjà prêtes mais nécessitent des compléments, tandis que le Frontend est encore au stade de prototype de base.

---

## 🟢 Backend (Serveur)

Le backend respecte une bonne partie des besoins (ajout, suppression, accès, récupération des métadonnées, recherche SQL de base). Cependant, il manque des éléments centraux pour la recherche par similarité :

- ❌ **Besoin 3 (Indexer une image)** : Actuellement, le vecteur de caractéristiques dans la base de données est mocké (rempli physiquement par un vecteur vide `[0.0, ...]`). Il faut implémenter les 3 descripteurs demandés en utilisant la bibliothèque **BoofCV** :
  1. Histogramme 1D des orientations du gradient.
  2. Histogramme 2D Teinte/Saturation.
  3. Histogramme 3D RGB.
- ❌ **Besoin 10 (Rechercher les images similaires)** : Il manque l'endpoint REST `GET /images/{id}/similar?number=N&descriptor=DESCR` dans `ImageController.java`. Il faudra aussi implémenter la logique Mathématique/SQL permettant de comparer les distances (ex: distance Euclidienne) entre les vecteurs enregistrés grâce à **pgvector**.

## 🔵 Frontend (Client)

Le composant `/src/components/Home.vue` actuel ne permet que d'uploader une image et d'en sélectionner une dans une liste déroulante (`<select>`). Il manque la quasi-totalité de l'interface utilisateur exigée :

- ❌ **Besoin 16 (Parcourir les images)** : Il faut remplacer la liste déroulante par une véritable **galerie d'images** ou un **carrousel** avec des vignettes de taille fixe.
- ❌ **Besoin 17 (Afficher les images similaires)** : En cliquant sur une image de la galerie, l'utilisateur doit pouvoir voir ses **méta-données** (taille, nom, format...) et déclencher une **recherche de similarité** (en choisissant le descripteur et le nombre d'images). Les résultats doivent s'afficher avec leur **score de similarité**.
- ❌ **Besoin 18 (Enregistrer une image)** : Ajouter un bouton permettant au client de télécharger une image sur son disque local.
- ❌ **Besoin 20 (Supprimer une image)** : Ajouter un bouton "Supprimer" appelant l'API `DELETE /images/{id}`.
- ❌ **Besoin 21 & 22 (Gestion des mots-clés)** : Ajouter une interface (champs de texte / étiquettes) permettant d'ajouter ou supprimer des mots-clés dynamiquement sur une image sélectionnée.
- ❌ **Besoin 23 (Recherche par attributs)** : Créer un formulaire de recherche avancé appelant l'endpoint `GET /images/search` (recherche par nom, format, taille ou mots-clés).

## 📄 Documentation

- ❌ **Besoin 27 (README.md)** : Il manque le fichier `README.md` à la racine du projet contenant la documentation de l'installation, les systèmes d'exploitation testés (Windows, Ubuntu, MacOS...) et les navigateurs Web validés.
