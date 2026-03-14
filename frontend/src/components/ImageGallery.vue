<script setup lang="ts">
import { ref } from 'vue';

interface Image {
  id: number;
  name: string;
  keywords?: string[];
}

interface Props {
  images: Image[];
  loading?: boolean;
}

defineProps<Props>();

const emit = defineEmits<{
  select: [imageId: number];
  delete: [imageId: number];
  view: [imageId: number];
  edit: [imageId: number];
}>();

const selectedImageId = ref<number | null>(null);
const showDeleteConfirm = ref<number | null>(null);

const selectImage = (imageId: number) => {
  selectedImageId.value = imageId;
  emit('select', imageId);
};

const deleteImage = (imageId: number) => {
  emit('delete', imageId);
  showDeleteConfirm.value = null;
  selectedImageId.value = null;
};
</script>

<template>
  <div class="gallery-wrapper">
    <div v-if="loading" class="loading">Chargement des images...</div>
    
    <div v-else-if="images.length === 0" class="empty-state">
      <p class="empty-title">Aucune image disponible</p>
      <p class="empty-subtext">Commencez par uploader une image</p>
    </div>

    <div v-else class="gallery-grid">
      <div
        v-for="image in images"
        :key="image.id"
        class="gallery-item"
        :class="{ active: selectedImageId === image.id }"
        @click="selectImage(image.id)"
      >
        <div class="thumbnail-container">
          <img
            :src="`http://localhost:8080/images/${image.id}`"
            :alt="image.name"
            class="thumbnail"
            loading="lazy"
          />
          <div class="thumbnail-overlay">
            <button class="view-btn" @click.stop="emit('view', image.id)">Voir</button>
          </div>
        </div>
        <div class="image-info">
          <h4 class="image-name" :title="image.name">{{ image.name }}</h4>
          <p class="image-id">ID: {{ image.id }}</p>
          <div v-if="image.keywords && image.keywords.length > 0" class="image-keywords">
            <span v-for="keyword in image.keywords" :key="keyword" class="keyword-tag">
              {{ keyword }}
            </span>
          </div>
        </div>

        <!-- Delete button visible on selection -->
        <div v-if="selectedImageId === image.id" class="action-bar">
          <button
            @click.stop="emit('edit', image.id)"
            class="edit-btn"
          >
            Mots-clés
          </button>
          <button
            @click.stop="showDeleteConfirm = image.id"
            class="delete-btn"
          >
            Supprimer
          </button>
        </div>

        <!-- Delete confirmation modal -->
        <div v-if="showDeleteConfirm === image.id" class="delete-confirm" @click.stop>
          <div class="confirm-content">
            <p>Êtes-vous sûr de vouloir supprimer cette image ?</p>
            <div class="confirm-actions">
              <button @click="deleteImage(image.id)" class="confirm-btn">Supprimer</button>
              <button @click="showDeleteConfirm = null" class="cancel-btn">Annuler</button>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>

<style scoped>
.gallery-wrapper {
  width: 100%;
}

.loading {
  text-align: center;
  padding: 40px;
  color: #6b7280;
  font-style: italic;
}

.empty-state {
  text-align: center;
  padding: 60px 20px;
  color: #6b7280;
}

.empty-title {
  margin: 0 0 8px 0;
  font-size: 16px;
  font-weight: 500;
}

.empty-subtext {
  margin: 0;
  font-size: 14px;
}

.gallery-grid {
  display: grid;
  grid-template-columns: repeat(auto-fill, minmax(180px, 1fr));
  gap: 16px;
}

.gallery-item {
  position: relative;
  background-color: white;
  border-radius: 6px;
  overflow: hidden;
  cursor: pointer;
  transition: transform 0.2s, box-shadow 0.2s, border-color 0.2s;
  border: 2px solid #e5e7eb;
}

.gallery-item:hover {
  transform: translateY(-2px);
  box-shadow: 0 4px 12px rgba(0, 0, 0, 0.08);
}

.gallery-item.active {
  border-color: #3b82f6;
  box-shadow: 0 0 0 3px rgba(59, 130, 246, 0.1);
}

.thumbnail-container {
  position: relative;
  width: 100%;
  height: 160px;
  overflow: hidden;
  background-color: #f3f4f6;
}

.thumbnail {
  width: 100%;
  height: 100%;
  object-fit: cover;
  object-position: center;
}

.thumbnail-overlay {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.5);
  display: flex;
  align-items: center;
  justify-content: center;
  opacity: 0;
  transition: opacity 0.2s;
}

.gallery-item:hover .thumbnail-overlay {
  opacity: 1;
}

.view-btn {
  background-color: #3b82f6;
  color: white;
  border: none;
  padding: 8px 16px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: background-color 0.2s;
}

.view-btn:hover {
  background-color: #2563eb;
}

.image-info {
  padding: 12px;
  border-top: 1px solid #f3f4f6;
}

.image-name {
  margin: 0 0 4px 0;
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
  white-space: nowrap;
  overflow: hidden;
  text-overflow: ellipsis;
}

.image-id {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
}

.image-keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 4px;
  margin-top: 6px;
}

.keyword-tag {
  display: inline-block;
  background-color: #f3f4f6;
  color: #4b5563;
  padding: 2px 6px;
  border-radius: 3px;
  font-size: 11px;
}

.action-bar {
  position: absolute;
  bottom: 0;
  left: 0;
  right: 0;
  background-color: rgba(0, 0, 0, 0.8);
  padding: 8px;
  display: flex;
  gap: 8px;
}

.edit-btn {
  flex: 1;
  background-color: #3b82f6;
  color: white;
  border: none;
  padding: 6px 10px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  font-weight: 500;
  transition: background-color 0.2s;
}

.edit-btn:hover {
  background-color: #2563eb;
}

.delete-btn {
  flex: 1;
  background-color: #ef4444;
  color: white;
  border: none;
  padding: 6px 10px;
  border-radius: 4px;
  cursor: pointer;
  font-size: 12px;
  font-weight: 500;
  transition: background-color 0.2s;
}

.delete-btn:hover {
  background-color: #dc2626;
}

.delete-confirm {
  position: absolute;
  top: 0;
  left: 0;
  right: 0;
  bottom: 0;
  background-color: rgba(0, 0, 0, 0.8);
  display: flex;
  align-items: center;
  justify-content: center;
  z-index: 10;
}

.confirm-content {
  background-color: white;
  padding: 24px;
  border-radius: 6px;
  text-align: center;
  border: 1px solid #ef4444;
}

.confirm-content p {
  margin-bottom: 16px;
  color: #1f2937;
  font-size: 14px;
}

.confirm-actions {
  display: flex;
  gap: 8px;
  justify-content: center;
}

.confirm-btn,
.cancel-btn {
  padding: 8px 16px;
  border: none;
  border-radius: 4px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: background-color 0.2s;
}

.confirm-btn {
  background-color: #ef4444;
  color: white;
}

.confirm-btn:hover {
  background-color: #dc2626;
}

.cancel-btn {
  background-color: #e5e7eb;
  color: #1f2937;
}

.cancel-btn:hover {
  background-color: #d1d5db;
}

@media (max-width: 640px) {
  .gallery-grid {
    grid-template-columns: repeat(2, 1fr);
    gap: 12px;
  }

  .thumbnail-container {
    height: 120px;
  }
}
</style>
