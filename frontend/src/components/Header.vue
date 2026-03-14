<script setup lang="ts">
</script>

<template>
  <header class="header">
    <div class="header-pattern"></div>
    <div class="header-content">
      <div class="logo-section">
        <h1 class="logo">Allo Allo</h1>
        <p class="tagline">Projet L2G </p>
      </div>
      <div class="stats-section">
        <div class="stat-item">
          <span class="stat-label">Organize</span>
          <span class="stat-value">Manage</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">Search</span>
          <span class="stat-value">Filter</span>
        </div>
        <div class="stat-item">
          <span class="stat-label">View</span>
          <span class="stat-value">Share</span>
        </div>
      </div>
    </div>
  </header>
</template>

<style scoped>
.header {
  position: relative;
  background: linear-gradient(135deg, #1e40af 0%, #1e3a8a 50%, #3b82f6 100%);
  padding: 48px 20px;
  overflow: hidden;
}

.header-pattern {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  opacity: 0.1;
  background-image: 
    radial-gradient(circle at 20% 50%, transparent 20%, rgba(255, 255, 255, 0.3) 20.5%),
    radial-gradient(circle at 80% 80%, transparent 15%, rgba(255, 255, 255, 0.3) 15.5%),
    radial-gradient(circle at 40% 20%, transparent 25%, rgba(255, 255, 255, 0.3) 25.5%),
    radial-gradient(circle at 90% 10%, transparent 20%, rgba(255, 255, 255, 0.3) 20.5%),
    radial-gradient(circle at 10% 90%, transparent 18%, rgba(255, 255, 255, 0.3) 18.5%);
  background-size: 200% 200%;
}

.header-content {
  position: relative;
  z-index: 2;
  max-width: 1200px;
  margin: 0 auto;
  display: flex;
  justify-content: space-between;
  align-items: center;
  gap: 40px;
}

.logo-section {
  flex: 1;
}

.logo {
  font-size: 2.5rem;
  font-weight: 700;
  color: white;
  margin: 0 0 8px 0;
  letter-spacing: -0.5px;
}

.tagline {
  font-size: 1rem;
  color: rgba(255, 255, 255, 0.9);
  margin: 0;
  font-weight: 400;
}

.stats-section {
  display: flex;
  gap: 24px;
}

.stat-item {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 4px;
}

.stat-label {
  font-size: 0.75rem;
  color: rgba(255, 255, 255, 0.7);
  font-weight: 600;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.stat-value {
  font-size: 1rem;
  color: white;
  font-weight: 600;
}

@media (max-width: 1024px) {
  .header-content {
    flex-direction: column;
    text-align: center;
  }

  .stats-section {
    justify-content: center;
  }
}

@media (max-width: 640px) {
  .header {
    padding: 32px 16px;
  }

  .logo {
    font-size: 2rem;
  }

  .tagline {
    font-size: 0.875rem;
  }

  .stats-section {
    gap: 16px;
  }

  .stat-label {
    font-size: 0.65rem;
  }

  .stat-value {
    font-size: 0.875rem;
  }
}
</style>
