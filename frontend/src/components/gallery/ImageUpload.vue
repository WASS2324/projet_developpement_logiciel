<script setup lang="ts">
import { ref } from 'vue'
import api from '../../services/api'

const selectedFile = ref<File | null>(null)
const uploadMessage = ref('')

const handleFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  selectedFile.value = target.files?.[0] || null
}

const uploadImage = async () => {
  if (!selectedFile.value) return

  const formData = new FormData()
  formData.append('file', selectedFile.value)

  try {
    await api.post('/images', formData)
    uploadMessage.value = "Image uploadée avec succès !"
  } catch {
    uploadMessage.value = "Erreur lors de l'upload de l'image."
  }
}
</script>

<template>
  <div class="upload-container">
    <h2>Uploader une nouvelle image</h2>

    <div class="form-group">
      <input type="file" @change="handleFileChange" accept="image/jpeg, image/png">

      <button @click="uploadImage" :disabled="!selectedFile">
        Envoyer l'image
      </button>
    </div>

    <p v-if="uploadMessage" :class="{ 'success-msg': uploadMessage.includes('succès'), 'error-msg': uploadMessage.includes('Erreur') }">
      {{ uploadMessage }}
    </p>
  </div>
</template>

<style scoped>
.success-msg { color: green; }
.error-msg { color: red; }

input {
  background-color: transparent;
  color: inherit;
  border: 1px solid rgba(136,136,136,0.4);
  padding: 8px;
  border-radius: 4px;
}

body.night-mode-body input {
   background-color: #2a2a2a;
   color: #e0e0e0;
   border-color: rgba(255,255,255,0.3);
}

body.night-mode-body button {
    background-color: #333;
    color: #e0e0e0;
    border: 1px solid rgba(255,255,255,0.3);
}

body.night-mode-body button:hover {
    background-color: #444;
}

body.night-mode-body button:disabled {
    opacity: 0.5;
    cursor: not-allowed;
}

</style>