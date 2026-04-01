<script setup lang="ts">
import axios from 'axios'
import ThemeToggle from './components/ui/ThemeToggle.vue'
import { checkAuthStatus, isAuthenticated } from './auth'

const logout = async () => {
  try {
    await axios.post('/auth/logout')
  } catch (e) {
    console.error(e)
  }
  checkAuthStatus()
}
</script>

<template>
  <div id="app">
    <header class="header-bar">
      <nav class="main-nav">
        <router-link to="/">Galerie</router-link>
        <router-link to="/paint">Dessiner</router-link>
        <template v-if="!isAuthenticated">
          <router-link to="/login">Se connecter</router-link>
        </template>
        <template v-else>
          <router-link to="/profile">Profil</router-link>
          <a href="#" @click.prevent="logout" class="logout-link">Se déconnecter</a>
        </template>
      </nav>
      <ThemeToggle />
    </header>

    <main>
      <router-view />
    </main>
  </div>
</template>

<style>
/* Global body styles */
body.night-mode-body {
  background-color: #1a1a1a;
  color: #e0e0e0;
}
</style>

<style scoped>
#app {
  transition: background-color 0.3s, color 0.3s;
  min-height: 100vh;
  padding: 20px;
}

#app.night-mode {
  background-color: #1a1a1a;
  color: #e0e0e0;
}

.header-bar {
  display: flex;
  justify-content: space-between; /* Espace entre le menu et le bouton thème */
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ccc;
}

.main-nav {
  display: flex;
  gap: 20px;
}

/* Style basique pour les liens de navigation */
.main-nav a {
  text-decoration: none;
  color: inherit;
  font-weight: bold;
}

/* Classe automatiquement ajoutée par Vue Router sur la page active */
.main-nav a.router-link-active {
  color: #42b983; /* Vert Vue.js par exemple */
}
</style>