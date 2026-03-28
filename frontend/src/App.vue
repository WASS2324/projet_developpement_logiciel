<script setup lang="ts">
import ThemeToggle from './components/ThemeToggle.vue'
</script>

<template>
  <div id="app">
    <header class="header-bar">
      <nav class="main-nav">
        <router-link to="/">Galerie</router-link>
        <router-link to="/paint">Dessiner</router-link>
        <router-link to="/login">Se connecter</router-link>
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