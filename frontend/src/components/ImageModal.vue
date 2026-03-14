<script setup lang="ts">
interface Props {
  imageUrl: string;
  imageName: string;
  isOpen: boolean;
}

defineProps<Props>();

const emit = defineEmits<{
  close: [];
}>();

const handleBackdropClick = (event: MouseEvent) => {
  if (event.target === event.currentTarget) {
    emit('close');
  }
};

const handleEscapeKey = (event: KeyboardEvent) => {
  if (event.key === 'Escape') {
    emit('close');
  }
};
</script>

<template>
  <div v-if="isOpen" class="modal-backdrop" @click="handleBackdropClick" @keydown="handleEscapeKey">
    <div class="modal-container">
      <button class="close-btn" @click="emit('close')" aria-label="Close">×</button>
      
      <div class="image-wrapper">
        <img :src="imageUrl" :alt="imageName" class="image" />
      </div>

      <div class="modal-footer">
        <h3>{{ imageName }}</h3>
      </div>
    </div>
  </div>
</template>

<style scoped>
.modal-backdrop {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.8);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
  animation: fadeIn 0.3s ease-in-out;
}

@keyframes fadeIn {
  from {
    opacity: 0;
  }
  to {
    opacity: 1;
  }
}

.modal-container {
  position: relative;
  background-color: white;
  border-radius: 8px;
  overflow: hidden;
  max-width: 90vw;
  max-height: 90vh;
  display: flex;
  flex-direction: column;
  box-shadow: 0 20px 60px rgba(0, 0, 0, 0.3);
  animation: scaleIn 0.3s ease-in-out;
}

@keyframes scaleIn {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

.close-btn {
  position: absolute;
  top: 16px;
  right: 16px;
  background-color: rgba(0, 0, 0, 0.6);
  color: white;
  border: none;
  width: 40px;
  height: 40px;
  border-radius: 50%;
  cursor: pointer;
  font-size: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
  z-index: 1;
}

.close-btn:hover {
  background-color: rgba(0, 0, 0, 0.8);
  transform: scale(1.1);
}

.image-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  background-color: #f9fafb;
  padding: 20px;
  overflow: auto;
  min-height: 300px;
}

.image {
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  border-radius: 4px;
}

.modal-footer {
  padding: 20px;
  border-top: 1px solid #e5e7eb;
  background-color: white;
}

.modal-footer h3 {
  margin: 0;
  font-size: 16px;
  color: #1f2937;
  word-break: break-all;
}

@media (max-width: 640px) {
  .modal-container {
    max-width: 95vw;
    max-height: 95vh;
  }

  .image-wrapper {
    padding: 12px;
    min-height: 200px;
  }

  .close-btn {
    width: 36px;
    height: 36px;
    font-size: 20px;
  }
}
</style>
