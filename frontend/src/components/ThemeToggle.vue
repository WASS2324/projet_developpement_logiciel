<script setup lang="ts">
import { ref } from 'vue'

const isNightMode = ref(false)

const toggleNightMode = () => {
  isNightMode.value = !isNightMode.value

  if (isNightMode.value) {
    document.body.classList.add('night-mode-body')
  } else {
    document.body.classList.remove('night-mode-body')
  }
}
</script>

<template>
  <button @click="toggleNightMode">
    {{ isNightMode ? '☀️ Mode Clair' : '🌙 Mode Sombre' }}
  </button>
</template>