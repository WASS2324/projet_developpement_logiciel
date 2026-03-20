<script setup lang="ts">
import ImageUpload from './components/ImageUpload.vue'
import Paint from './components/Paint.vue'
import ImageGallery from './components/ImageGallery.vue'
import ThemeToggle from './components/ThemeToggle.vue'
</script>

<template>
  <div id="app">
    <div class="header-bar">
      <ThemeToggle />
    </div>

    <ImageUpload />
    <hr />
    <Paint />
    <hr />
    <ImageGallery />
    <hr />
    
  </div>
</template>

<style>
/* Global body styles for scrollbars and background outside #app if needed */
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
  justify-content: flex-end;
  margin-bottom: 20px;
}
</style>