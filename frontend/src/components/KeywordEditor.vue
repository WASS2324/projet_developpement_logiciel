<script setup lang="ts">
import { ref, computed } from 'vue';
import axios from 'axios';

interface Props {
  imageId: number;
  imageName: string;
  currentKeywords: string[];
  isOpen: boolean;
}

const props = defineProps<Props>();

const emit = defineEmits<{
  close: [];
  updated: [keywords: string[]];
}>();

const newKeyword = ref<string>('');
const isLoading = ref(false);
const errorMessage = ref<string>('');
const successMessage = ref<string>('');

const keywords = computed(() => [...props.currentKeywords]);

const addKeyword = async () => {
  const tag = newKeyword.value.trim().toLowerCase();
  
  if (!tag) {
    errorMessage.value = 'Please enter a keyword';
    return;
  }

  if (keywords.value.includes(tag)) {
    errorMessage.value = 'This keyword already exists';
    return;
  }

  isLoading.value = true;
  errorMessage.value = '';
  successMessage.value = '';

  try {
    const response = await axios.put(
      `/images/${props.imageId}/keywords?tag=${encodeURIComponent(tag)}`
    );

    if (response.status === 204 || response.status === 200) {
      keywords.value.push(tag);
      newKeyword.value = '';
      successMessage.value = 'Keyword added successfully';
      setTimeout(() => {
        successMessage.value = '';
      }, 2000);
      
      emit('updated', keywords.value);
    }
  } catch (error) {
    console.error('Error adding keyword:', error);
    if (axios.isAxiosError(error)) {
      errorMessage.value = error.response?.data?.message || 'Failed to add keyword';
    } else {
      errorMessage.value = 'Failed to add keyword';
    }
  } finally {
    isLoading.value = false;
  }
};

const removeKeyword = async (keyword: string) => {
  isLoading.value = true;
  errorMessage.value = '';
  successMessage.value = '';

  try {
    const response = await axios.delete(
      `/images/${props.imageId}/keywords?tag=${encodeURIComponent(keyword)}`
    );

    if (response.status === 204 || response.status === 200) {
      const index = keywords.value.indexOf(keyword);
      if (index > -1) {
        keywords.value.splice(index, 1);
      }
      successMessage.value = 'Keyword removed successfully';
      setTimeout(() => {
        successMessage.value = '';
      }, 2000);
      
      emit('updated', keywords.value);
    }
  } catch (error) {
    console.error('Error removing keyword:', error);
    if (axios.isAxiosError(error)) {
      errorMessage.value = error.response?.data?.message || 'Failed to remove keyword';
    } else {
      errorMessage.value = 'Failed to remove keyword';
    }
  } finally {
    isLoading.value = false;
  }
};

const close = () => {
  newKeyword.value = '';
  errorMessage.value = '';
  successMessage.value = '';
  emit('close');
};
</script>

<template>
  <div v-if="isOpen" class="keyword-editor-overlay">
    <div class="keyword-editor-modal">
      <div class="modal-header">
        <h2>Edit Keywords</h2>
        <button class="close-btn" @click="close">×</button>
      </div>

      <div class="modal-body">
        <p class="image-name"><strong>Image:</strong> {{ imageName }}</p>

        <!-- Messages -->
        <div v-if="errorMessage" class="message error">
          {{ errorMessage }}
        </div>
        <div v-if="successMessage" class="message success">
          {{ successMessage }}
        </div>

        <!-- Add keyword form -->
        <div class="keyword-input-group">
          <input
            v-model="newKeyword"
            type="text"
            placeholder="Enter a new keyword (lowercase)"
            class="keyword-input"
            @keyup.enter="addKeyword"
            :disabled="isLoading"
          />
          <button
            @click="addKeyword"
            class="add-btn"
            :disabled="isLoading || !newKeyword.trim()"
          >
            {{ isLoading ? 'Adding...' : 'Add' }}
          </button>
        </div>

        <!-- Current keywords -->
        <div class="current-keywords">
          <h3>Current Keywords</h3>
          <div v-if="keywords.length === 0" class="no-keywords">
            No keywords yet. Add one above!
          </div>
          <div v-else class="keywords-list">
            <div
              v-for="keyword in keywords"
              :key="keyword"
              class="keyword-item"
            >
              <span class="keyword-text">{{ keyword }}</span>
              <button
                @click="removeKeyword(keyword)"
                class="remove-keyword-btn"
                :disabled="isLoading"
                title="Remove keyword"
              >
                ×
              </button>
            </div>
          </div>
        </div>
      </div>

      <div class="modal-footer">
        <button @click="close" class="close-modal-btn">Done</button>
      </div>
    </div>
  </div>
</template>

<style scoped>
.keyword-editor-overlay {
  position: fixed;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 1000;
}

.keyword-editor-modal {
  background-color: white;
  border-radius: 12px;
  box-shadow: 0 20px 25px -5px rgba(0, 0, 0, 0.1);
  max-width: 500px;
  width: 90%;
  max-height: 80vh;
  overflow-y: auto;
  display: flex;
  flex-direction: column;
}

.modal-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 24px;
  border-bottom: 1px solid #e5e7eb;
  position: sticky;
  top: 0;
  background-color: white;
}

.modal-header h2 {
  margin: 0;
  font-size: 20px;
  font-weight: 600;
  color: #1f2937;
}

.close-btn {
  width: 32px;
  height: 32px;
  border: none;
  background-color: #f3f4f6;
  color: #6b7280;
  border-radius: 6px;
  cursor: pointer;
  font-size: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.close-btn:hover {
  background-color: #e5e7eb;
  color: #1f2937;
}

.modal-body {
  padding: 24px;
  flex: 1;
}

.image-name {
  margin: 0 0 16px 0;
  color: #4b5563;
  font-size: 14px;
}

.message {
  padding: 12px 16px;
  border-radius: 6px;
  margin-bottom: 16px;
  font-size: 14px;
  font-weight: 500;
}

.message.error {
  background-color: #fee2e2;
  color: #991b1b;
  border: 1px solid #fecaca;
}

.message.success {
  background-color: #dcfce7;
  color: #166534;
  border: 1px solid #bbf7d0;
}

.keyword-input-group {
  display: flex;
  gap: 8px;
  margin-bottom: 24px;
}

.keyword-input {
  flex: 1;
  padding: 10px 12px;
  border: 1px solid #d1d5db;
  border-radius: 6px;
  font-size: 14px;
  color: #1f2937;
  transition: all 0.2s;
}

.keyword-input:focus {
  outline: none;
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.keyword-input:disabled {
  background-color: #f9fafb;
  cursor: not-allowed;
}

.add-btn {
  padding: 10px 20px;
  background-color: #3b82f6;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.add-btn:hover:not(:disabled) {
  background-color: #2563eb;
}

.add-btn:disabled {
  background-color: #9ca3af;
  cursor: not-allowed;
}

.current-keywords {
  margin-top: 24px;
  padding-top: 24px;
  border-top: 1px solid #e5e7eb;
}

.current-keywords h3 {
  margin: 0 0 12px 0;
  font-size: 15px;
  font-weight: 600;
  color: #1f2937;
}

.no-keywords {
  color: #9ca3af;
  font-size: 13px;
  font-style: italic;
  text-align: center;
  padding: 20px;
  background-color: #f9fafb;
  border-radius: 6px;
}

.keywords-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
}

.keyword-item {
  display: flex;
  align-items: center;
  gap: 8px;
  padding: 8px 12px;
  background-color: #dbeafe;
  border: 1px solid #bfdbfe;
  border-radius: 20px;
  animation: slideIn 0.2s ease-out;
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: scale(0.9);
  }
  to {
    opacity: 1;
    transform: scale(1);
  }
}

.keyword-text {
  font-size: 14px;
  color: #1e40af;
  font-weight: 500;
}

.remove-keyword-btn {
  width: 20px;
  height: 20px;
  border: none;
  background-color: transparent;
  color: #1e40af;
  cursor: pointer;
  font-size: 18px;
  padding: 0;
  display: flex;
  align-items: center;
  justify-content: center;
  transition: all 0.2s;
}

.remove-keyword-btn:hover:not(:disabled) {
  background-color: #bfdbfe;
  border-radius: 50%;
  color: #991b1b;
}

.remove-keyword-btn:disabled {
  cursor: not-allowed;
  opacity: 0.5;
}

.modal-footer {
  padding: 16px 24px;
  border-top: 1px solid #e5e7eb;
  background-color: #f9fafb;
  display: flex;
  justify-content: flex-end;
  gap: 8px;
  position: sticky;
  bottom: 0;
}

.close-modal-btn {
  padding: 10px 24px;
  background-color: #3b82f6;
  color: white;
  border: none;
  border-radius: 6px;
  font-size: 14px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.close-modal-btn:hover {
  background-color: #2563eb;
}

@media (max-width: 640px) {
  .keyword-editor-modal {
    width: 95%;
    max-height: 90vh;
  }

  .modal-header,
  .modal-body,
  .modal-footer {
    padding: 16px;
  }

  .keyword-input-group {
    flex-direction: column;
  }

  .add-btn {
    width: 100%;
  }
}
</style>
