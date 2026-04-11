#!/bin/bash

# ==============================================================================
# L2G Project Setup Script
# This script automates the environment setup for new contributors.
# ==============================================================================

# Quitter si une commande échoue
set -e

# Couleurs pour le terminal
GREEN='\033[0;32m'
BLUE='\033[0;34m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m' # No Color

echo -e "${BLUE}====================================================${NC}"
echo -e "${BLUE}       Configuration de l'environnement L2G         ${NC}"
echo -e "${BLUE}====================================================${NC}"

# 1. Vérification des prérequis
echo -e "\n${YELLOW}[1/4] Vérification des prérequis...${NC}"

check_cmd() {
    if ! command -v $1 &> /dev/null; then
        echo -e "${RED}Erreur: $1 n'est pas installé.${NC}"
        return 1
    fi
    echo -e "${GREEN}✓ $1 est installé.${NC}"
    return 0
}

check_cmd "java" || (echo -e "Veuillez installer Java 21+." && exit 1)
check_cmd "node" || (echo -e "Veuillez installer Node.js." && exit 1)
check_cmd "npm" || (echo -e "Veuillez installer npm." && exit 1)
check_cmd "psql" || (echo -e "Veuillez installer PostgreSQL." && exit 1)

# 2. Configuration de la base de données
echo -e "\n${YELLOW}[2/4] Configuration de PostgreSQL...${NC}"

# Tentative de démarrage de PostgreSQL si local
if command -v systemctl &> /dev/null; then
    echo -e "Tentative de démarrage du service PostgreSQL..."
    sudo systemctl start postgresql || echo -e "${YELLOW}Note: Impossible de piquer systemctl, assurez-vous que PG est lancé.${NC}"
fi

# Demande des infos DB ou utilisation des défauts
DB_USER="saarous"
DB_PASS="6999"
DB_NAME="saarous"
DB_PORT="5432"

echo -e "Utilisation des identifiants par défaut : ${BLUE}$DB_USER / $DB_PASS${NC}"

# Création de l'utilisateur et de la base
# On utilise 'sudo -u postgres' pour l'admin local
echo -e "Création de l'utilisateur et de la base de données (nécessite les droits sudo)..."
sudo -u postgres psql -c "DO \$\$ BEGIN IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = '$DB_USER') THEN CREATE ROLE $DB_USER LOGIN PASSWORD '$DB_PASS'; END IF; END \$\$;"
sudo -u postgres psql -tc "SELECT 1 FROM pg_database WHERE datname = '$DB_NAME'" | grep -q 1 || sudo -u postgres psql -c "CREATE DATABASE $DB_NAME OWNER $DB_USER"
sudo -u postgres psql -d $DB_NAME -c "CREATE EXTENSION IF NOT EXISTS vector;"

echo -e "${GREEN}✓ Base de données configurée avec l'extension vector.${NC}"

# 3. Configuration du fichier .env
echo -e "\n${YELLOW}[3/4] Configuration du backend (.env)...${NC}"

if [ ! -f backend/.env ]; then
    echo -e "Création du fichier backend/.env..."
    cat > backend/.env << EOF
DATABASE_NAME=$DB_NAME
DATABASE_USER=$DB_USER
DATABASE_PASSWORD=$DB_PASS
DATABASE_PORT=$DB_PORT
HOST_NAME=localhost
EOF
    echo -e "${GREEN}✓ Fichier backend/.env créé.${NC}"
else
    echo -e "${BLUE}Note: backend/.env existe déjà. On ne l'écrase pas.${NC}"
fi

# 4. Installation des dépendances Frontend
echo -e "\n${YELLOW}[4/4] Installation des dépendances Frontend...${NC}"

cd frontend
echo -e "Running npm install..."
npm install
cd ..

echo -e "\n${GREEN}====================================================${NC}"
echo -e "${GREEN}       Installation terminée avec succès !          ${NC}"
echo -e "${GREEN}====================================================${NC}"

echo -e "\n${BLUE}Pour lancer le projet :${NC}"
echo -e "1. ${YELLOW}Backend :${NC}"
echo -e "   cd backend"
echo -e "   ./mvnw spring-boot:run"
echo -e "\n2. ${YELLOW}Frontend :${NC}"
echo -e "   cd frontend"
echo -e "   npm run dev"
echo -e "\n${BLUE}Bon développement !${NC}"
