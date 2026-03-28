<script setup lang="ts">

import ImageUpload from './components/ImageUpload.vue'
import ImageGallery from './components/ImageGallery.vue'
</script>

<template>
  <div class="gallery-page">
    <h1>Galerie d'images</h1>
    <ImageUpload />
    <hr />
    <ImageGallery />
  </div>
</template>