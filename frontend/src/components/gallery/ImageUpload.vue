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
  margin-bottom: 1.25rem;
}

.upload-controls {
  display: flex;
  align-items: center;
  gap: 10px;
  background: var(--bg-elevated);
  padding: 6px 6px 6px 14px;
  border-radius: var(--r-full);
  border: 1px solid var(--border);
  box-shadow: var(--shadow-xs);
  transition: border-color var(--t) var(--ease), box-shadow var(--t) var(--ease);
}

.upload-controls:hover {
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-ring);
}

.hidden-input {
  display: none;
}

.file-label {
  display: flex;
  align-items: center;
  gap: 8px;
  cursor: pointer;
  color: var(--text-muted);
  font-size: 1rem;
  transition: color var(--t) var(--ease);
  max-width: 200px;
}

.file-label:hover {
  color: var(--accent);
}

.file-label.has-file {
  color: var(--accent);
}

.file-name {
  font-size: 0.825rem;
  font-weight: 600;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
  color: var(--text-secondary);
}

.post-btn {
  background: var(--accent);
  color: #fff;
  border: none;
  width: 36px;
  height: 36px;
  border-radius: 50%;
  flex-shrink: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  cursor: pointer;
  transition: background var(--t) var(--ease), transform var(--t) var(--ease);
  box-shadow: 0 2px 8px var(--accent-ring);
}

.post-btn:hover:not(:disabled) {
  background: var(--accent-hover);
  transform: scale(1.08);
}

.post-btn:disabled {
  background: var(--border);
  color: var(--text-muted);
  box-shadow: none;
  cursor: not-allowed;
  transform: none;
}

.status-msg {
  font-size: 0.8rem;
  font-weight: 600;
  color: var(--success);
  margin: 0;
}

.status-msg.error {
  color: var(--danger);
}

.fade-enter-active, .fade-leave-active {
  transition: opacity 0.4s var(--ease);
}
.fade-enter-from, .fade-leave-to {
  opacity: 0;
}
</style>