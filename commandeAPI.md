# Commandes API pour tester l'authentification et les fonctionnalités sociales

Ce fichier contient les commandes `curl` permettant de tester rapidement le backend (création de compte, connexion avec gestion de session via cookies, ajout d'images et commentaires).

---

### 1. Créer un compte
```bash
curl -i -X POST http://localhost:8080/auth/register \
     -H "Content-Type: application/json" \
     -d '{"username":"testuser", "email":"test@test.com", "password":"password123"}'
```

### 2. Se connecter (Sauvegarde la session)
Cette commande sauvegarde le cookie de session (`JSESSIONID`) dans un fichier local `cookies.txt` pour prouver votre identité lors des requêtes suivantes.
```bash
curl -i -X POST http://localhost:8080/auth/login \
     -H "Content-Type: application/json" \
     -c cookies.txt \
     -d '{"username":"testuser", "password":"password123"}'
```

### 3. Poster une image
Utilise le fichier `cookies.txt` pour envoyer la requête en tant qu'utilisateur connecté.
```bash
curl -i -X POST http://localhost:8080/images \
     -b cookies.txt \
     -F "file=@chemin/vers/votre/image.jpg"
```
*(L'API vous renverra en retour un code HTTP 201 Created si le fichier est valide)*

### 4. Commenter l'image
Une fois l'image créée (ici on suppose qu'elle a l'ID `1`), vous pouvez poster un commentaire dessus.
```bash
curl -i -X POST http://localhost:8080/images/1/comments \
     -H "Content-Type: application/json" \
     -b cookies.txt \
     -d '{"content": "Ceci est mon premier super commentaire !"}'
```

### 5. Ajouter un Like sur l'image
Pour tester le système de favoris/likes sur l'image ayant l'ID `1`.
```bash
curl -i -X POST http://localhost:8080/images/1/like \
     -b cookies.txt
```
