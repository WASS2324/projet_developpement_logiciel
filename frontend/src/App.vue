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
  window.location.href = '/'
}
</script>

<template>
  <div id="app">
    <header class="header-bar">

      <!-- GAUCHE : Brand + Navigation -->
      <div class="nav-left">
        <router-link to="/" class="brand-mark">l2g</router-link>
        <div class="nav-divider-v"></div>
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
          <router-link to="/profile" class="icon-btn accent" title="Mon Profil">
            <i class="fa-solid fa-circle-user"></i>
          </router-link>
          <a href="#" @click.prevent="logout" class="icon-btn danger" title="Se déconnecter">
            <i class="fa-solid fa-arrow-right-from-bracket"></i>
          </a>
        </template>

        <div class="separator"></div>

        <ThemeToggle />
      </div>

    </header>

    <main class="page-content">
      <router-view />
    </main>
  </div>
</template>

<style scoped>
/* === Header ============================================================ */

.header-bar {
  display: flex;
  justify-content: space-between;
  align-items: center;
  height: 62px;
  margin: 0 -32px 48px;
  padding: 0 32px;
  background: var(--bg-elevated);
  border-bottom: 1px solid var(--border);
  position: sticky;
  top: 0;
  z-index: 100;
  backdrop-filter: blur(12px);
  -webkit-backdrop-filter: blur(12px);
}

.nav-left {
  display: flex;
  align-items: center;
  gap: 20px;
}

.nav-right {
  display: flex;
  align-items: center;
  gap: 8px;
}

/* Brand */
.brand-mark {
  font-size: 1.1rem;
  font-weight: 700;
  letter-spacing: -0.03em;
  color: var(--text);
  text-transform: uppercase;
  text-decoration: none;
  padding: 4px 0;
}

.brand-mark:hover {
  color: var(--accent);
}

.nav-divider-v {
  width: 1px;
  height: 20px;
  background: var(--border);
}

/* Nav links */
.main-nav {
  display: flex;
  gap: 4px;
}

.main-nav a {
  color: var(--text-secondary);
  font-weight: 500;
  font-size: 0.9rem;
  padding: 6px 12px;
  border-radius: var(--r-md);
  transition: background var(--t) var(--ease), color var(--t) var(--ease);
  text-decoration: none;
}

.main-nav a:hover {
  color: var(--text);
  background: var(--bg-subtle);
}

.main-nav a.router-link-active {
  color: var(--accent);
  background: var(--accent-subtle);
  font-weight: 600;
}

/* Separator */
.separator {
  width: 1px;
  height: 20px;
  background: var(--border);
  margin: 0 4px;
}

/* Icon buttons */
.icon-btn {
  display: flex;
  align-items: center;
  justify-content: center;
  width: 38px;
  height: 38px;
  border-radius: var(--r-md);
  background: transparent;
  color: var(--text-secondary);
  font-size: 1.15rem;
  transition: background var(--t) var(--ease), color var(--t) var(--ease), transform var(--t) var(--ease);
  text-decoration: none;
}

.icon-btn:hover {
  background: var(--bg-subtle);
  color: var(--text);
  transform: scale(1.05);
}

.icon-btn.accent {
  color: var(--accent);
}

.icon-btn.accent:hover {
  background: var(--accent-subtle);
  color: var(--accent-hover);
}

.icon-btn.danger {
  color: var(--danger);
}

.icon-btn.danger:hover {
  background: var(--danger-subtle);
}

/* === Main content ======================================================= */

.page-content {
  padding-top: 4px;
}
</style>