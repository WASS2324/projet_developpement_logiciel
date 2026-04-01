<script setup lang="ts">

import ImageUpload from '../components/gallery/ImageUpload.vue'
import ImageGallery from '../components/gallery/ImageGallery.vue'
import { isAuthenticated } from '../auth'
</script>

<template>
  <div class="gallery-page">
    <h1>Galerie d'images</h1>
    <template v-if="isAuthenticated">
      <ImageUpload />
      <hr />
    </template>
    <ImageGallery />
  </div>
</template>