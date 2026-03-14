#!/bin/bash

# Quitter si une commande échoue
set -e

echo "========================================="
echo "Configuration de la base de données..."
echo "========================================="
# Démarrer le service PostgreSQL s'il n'est pas déjà lancé
systemctl start postgresql || true

# Création de l'utilisateur tel que défini dans backend/.env
sudo -u postgres psql -c "DO \$\$ BEGIN IF NOT EXISTS (SELECT FROM pg_catalog.pg_roles WHERE rolname = 'saarous') THEN CREATE ROLE saarous LOGIN PASSWORD '6999'; END IF; END \$\$;"

# Création de la base de données de manière plus robuste (sans \gexec qui échoue avec psql -c)
sudo -u postgres psql -tc "SELECT 1 FROM pg_database WHERE datname = 'saarous'" | grep -q 1 || sudo -u postgres psql -c "CREATE DATABASE saarous OWNER saarous"

sudo -u postgres psql -d saarous -c "CREATE EXTENSION IF NOT EXISTS vector;"

echo "========================================="
echo "Installation des dépendances Frontend..."
echo "========================================="
cd frontend
npm install

echo "========================================="
echo "Installation terminée avec succès !"
echo "Vous pouvez maintenant lancer le backend et le frontend."
echo "========================================="
