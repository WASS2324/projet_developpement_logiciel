<script setup lang="ts">
import axios from 'axios'
import ThemeToggle from './components/ui/ThemeToggle.vue'
import { checkAuthStatus, isAuthenticated } from './auth'
import router from './router'

const logout = async () => {
  try {
    await axios.post('/auth/logout')
  } catch (e) {
    console.error(e)
  }
  checkAuthStatus()
  window.location.href = '/'
}
</script>

<template>
  <div id="app">
    <header class="header-bar">
      
      <!-- GAUCHE : Navigation -->
      <div class="nav-left">
        <nav class="main-nav">
          <router-link to="/">Galerie</router-link>
          <router-link to="/paint">Dessiner</router-link>
        </nav>
      </div>

      <!-- DROITE : Profil/Authentification + Theme -->
      <div class="nav-right">
        <template v-if="!isAuthenticated">
          <router-link to="/login" class="icon-btn" title="Se connecter">
            <i class="fa-solid fa-arrow-right-to-bracket"></i>
          </router-link>
        </template>
        
        <template v-else>
          <router-link to="/profile" class="icon-btn text-primary" title="Mon Profil">
            <i class="fa-solid fa-circle-user"></i>
          </router-link>
          <a href="#" @click.prevent="logout" class="icon-btn text-danger" title="Se déconnecter">
            <i class="fa-solid fa-arrow-right-from-bracket"></i>
          </a>
        </template>

        <div class="separator"></div>

        <ThemeToggle />
      </div>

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
  justify-content: space-between;
  align-items: center;
  margin-bottom: 30px;
  padding-bottom: 15px;
  border-bottom: 1px solid #ccc;
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 25px;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 15px;
}

.main-nav {
  display: flex;
  gap: 20px;
}

.main-nav a {
  text-decoration: none;
  color: inherit;
  font-weight: 600;
  font-size: 1.05rem;
  transition: color 0.2s;
}

.main-nav a:hover {
  color: #646cff;
}

.main-nav a.router-link-active {
  color: #646cff; 
}

.separator {
  width: 2px;
  height: 24px;
  background-color: #ddd;
  border-radius: 2px;
}

body.night-mode-body .separator {
  background-color: #555;
}

/* Boutons icônes pour le profil/auth */
.icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  background-color: transparent;
  color: #555;
  font-size: 1.3rem;
  transition: all 0.2s cubic-bezier(0.4, 0, 0.2, 1);
  text-decoration: none;
}

.icon-btn:hover {
  background-color: rgba(136, 136, 136, 0.1);
  transform: scale(1.05);
  color: #333;
}

.icon-btn.text-primary {
  color: #646cff;
}

.icon-btn.text-primary:hover {
  background-color: rgba(100, 108, 255, 0.1);
}

.icon-btn.text-danger {
  color: #f44336;
}

.icon-btn.text-danger:hover {
  background-color: rgba(244, 67, 54, 0.1);
}

body.night-mode-body .icon-btn {
  color: #aaa;
}

body.night-mode-body .icon-btn:hover {
  color: #eee;
  background-color: rgba(255, 255, 255, 0.05);
}

body.night-mode-body .icon-btn.text-primary {
  color: #818cf8;
}

body.night-mode-body .icon-btn.text-danger {
  color: #ef5350;
}

/* Mode nuit */
body.night-mode-body .header-bar {
  border-color: rgba(255, 255, 255, 0.1);
}
</style>