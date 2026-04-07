<script setup lang="ts">
import { ref } from 'vue'
import api from '../../services/api'

const emit = defineEmits(['uploaded'])

const selectedFile = ref<File | null>(null)
const uploadMessage = ref('')
const isUploading = ref(false)

const handleFileChange = (event: Event) => {
  const target = event.target as HTMLInputElement
  selectedFile.value = target.files?.[0] || null
  uploadMessage.value = ''
}

const uploadImage = async () => {
  if (!selectedFile.value || isUploading.value) return
  isUploading.value = true
  uploadMessage.value = ''

  const formData = new FormData()
  formData.append('file', selectedFile.value)

  try {
    await api.post('/images', formData)
    uploadMessage.value = "Posté avec succès !"
    selectedFile.value = null
    emit('uploaded')
    setTimeout(() => { uploadMessage.value = '' }, 3000)
  } catch (error) {
    uploadMessage.value = "Erreur lors de l'envoi."
    console.error(error)
  } finally {
    isUploading.value = false
  }
}
</script>

<template>
  <div class="upload-simple">
    <div class="upload-controls">
      <!-- Zone de sélection masquée -->
      <label class="file-label" :class="{ 'has-file': selectedFile }">
        <input type="file" @change="handleFileChange" accept="image/jpeg, image/png" class="hidden-input">
        <i class="fa-solid fa-folder-plus" v-if="!selectedFile"></i>
        <span v-if="selectedFile" class="file-name">{{ selectedFile.name }}</span>
        <i class="fa-solid fa-file-image" v-if="selectedFile"></i>
      </label>

      <!-- Bouton Envoyer -->
      <button 
        @click="uploadImage" 
        :disabled="!selectedFile || isUploading"
        class="post-btn"
        title="Publier l'image"
      >
        <i class="fa-solid fa-paper-plane" v-if="!isUploading"></i>
        <i class="fa-solid fa-spinner fa-spin" v-else></i>
      </button>
    </div>

    <transition name="fade">
      <p v-if="uploadMessage" :class="['status-msg', { 'error': uploadMessage.includes('Erreur') }]">
        {{ uploadMessage }}
      </p>
    </transition>
  </div>
</template>

<style scoped>
.upload-simple {
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 8px;
}

.upload-controls {
  display: flex;
  align-items: center;
  gap: 12px;
  background: rgba(255, 255, 255, 0.05);
  padding: 6px 12px;
  border-radius: 30px;
  border: 1px solid rgba(136, 136, 136, 0.2);
  transition: all 0.3s ease;
}

.upload-controls:hover {
  border-color: #646cff;
  background: rgba(100, 108, 255, 0.05);
}

.hidden-input {
  display: none;
}

.file-label {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: #666;
  font-size: 1.2rem;
  transition: color 0.2s;
  max-width: 200px;
}

.file-label:hover {
  color: #646cff;
}

.file-label.has-file {
  color: #646cff;
}

.file-name {
  font-size: 0.85rem;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.post-btn {
  background: #646cff;
  color: white;
  border: none;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: all 0.2s;
  box-shadow: 0 2px 8px rgba(100, 108, 255, 0.3);
}

.post-btn:hover:not(:disabled) {
  background: #535bf2;
  transform: scale(1.1);
}

.post-btn:disabled {
  background: #ccc;
  box-shadow: none;
  cursor: not-allowed;
}

.status-msg {
  font-size: 0.8rem;
  font-weight: bold;
  color: #646cff;
  margin: 0;
}

.status-msg.error {
  color: #ff4d4f;
}

body.night-mode-body .file-label {
  color: #aaa;
}

body.night-mode-body .file-label:hover {
  color: #818cf8;
}

body.night-mode-body .post-btn:disabled {
  background: #444;
  color: #666;
}

.fade-enter-active, .fade-leave-active {
  transition: opacity 0.5s;
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>