<script setup lang="ts">

import ImageUpload from '../components/gallery/ImageUpload.vue'
import ImageGallery from '../components/gallery/ImageGallery.vue'
import { isAuthenticated } from '../auth'
</script>

<template>
  <div class="gallery-page">
    <div class="page-header">
      <h1 class="page-title">Galerie</h1>
      <template v-if="isAuthenticated">
        <ImageUpload />
      </template>
    </div>
    <ImageGallery />
  </div>
</template>

<style scoped>
.page-header {
  display: flex;
  align-items: center;
  justify-content: space-between;
  margin-bottom: 1.75rem;
  padding-bottom: 1.25rem;
  border-bottom: 1px solid var(--border);
}

.page-title {
  font-size: 1.5rem;
  font-weight: 700;
  letter-spacing: -0.025em;
  color: var(--text);
}
</style>