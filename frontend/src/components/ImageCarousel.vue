<script setup lang="ts">
import { ref, computed } from 'vue';

interface Image {
  id: number;
  name: string;
  keywords?: string[];
}

interface Props {
  images: Image[];
  selectedImageId?: number | null;
}

const props = withDefaults(defineProps<Props>(), {
  selectedImageId: null,
});

const currentIndex = ref(0);

const currentImage = computed(() => {
  if (!props.images.length) return null;
  return props.images[currentIndex.value];
});

const progressPercentage = computed(() => {
  if (!props.images.length) return 0;
  return ((currentIndex.value + 1) / props.images.length) * 100;
});

const goToPrevious = () => {
  if (currentIndex.value > 0) {
    currentIndex.value--;
  } else {
    currentIndex.value = props.images.length - 1;
  }
};

const goToNext = () => {
  if (currentIndex.value < props.images.length - 1) {
    currentIndex.value++;
  } else {
    currentIndex.value = 0;
  }
};

const goToImage = (index: number) => {
  currentIndex.value = index;
};
</script>

<template>
  <div v-if="currentImage" class="carousel-container">
    <div class="carousel-header">
      <h3>{{ currentImage.name }}</h3>
      <span class="carousel-counter">{{ currentIndex + 1 }} / {{ images.length }}</span>
    </div>

    <div class="carousel-main">
      <button class="carousel-btn prev" @click="goToPrevious" aria-label="Image précédente">
        ←
      </button>

      <div class="carousel-image-wrapper">
        <img
          :src="`http://localhost:8080/images/${currentImage.id}`"
          :alt="currentImage.name"
          class="carousel-image"
        />
      </div>

      <button class="carousel-btn next" @click="goToNext" aria-label="Image suivante">
        →
      </button>
    </div>

    <div class="carousel-progress">
      <div class="progress-bar" :style="{ width: progressPercentage + '%' }"></div>
    </div>

    <div v-if="currentImage.keywords && currentImage.keywords.length > 0" class="carousel-keywords">
      <span v-for="keyword in currentImage.keywords" :key="keyword" class="keyword-badge">
        {{ keyword }}
      </span>
    </div>

    <div class="carousel-thumbnails">
      <button
        v-for="(image, index) in images"
        :key="image.id"
        class="carousel-thumb"
        :class="{ active: index === currentIndex }"
        @click="goToImage(index)"
        :title="image.name"
      >
        <img
          :src="`http://localhost:8080/images/${image.id}`"
          :alt="image.name"
          loading="lazy"
        />
      </button>
    </div>
  </div>

  <div v-else class="carousel-empty">
    <p>Sélectionnez une image pour commencer</p>
  </div>
</template>

<style scoped>
.carousel-container {
  width: 100%;
  background-color: white;
  border-radius: 6px;
  overflow: hidden;
  box-shadow: 0 1px 3px rgba(0, 0, 0, 0.1);
}

.carousel-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  padding: 20px;
  border-bottom: 1px solid #e5e7eb;
  background-color: #f9fafb;
}

.carousel-header h3 {
  margin: 0;
  color: #1f2937;
  font-size: 16px;
  font-weight: 600;
}

.carousel-counter {
  color: #6b7280;
  font-size: 13px;
  font-weight: 500;
}

.carousel-main {
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 16px;
  padding: 24px;
  background-color: #f9fafb;
  min-height: 400px;
  position: relative;
  overflow: hidden;
}

.carousel-btn {
  flex-shrink: 0;
  background-color: #3b82f6;
  color: white;
  border: none;
  width: 44px;
  height: 44px;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  font-size: 18px;
  font-weight: bold;
  transition: background-color 0.2s, transform 0.2s;
  z-index: 2;
}

.carousel-btn:hover {
  background-color: #2563eb;
}

.carousel-btn:active {
  transform: scale(0.95);
}

.carousel-image-wrapper {
  flex: 1;
  display: flex;
  align-items: center;
  justify-content: center;
  min-width: 0;
  max-width: calc(100% - 100px);
  height: 100%;
  min-height: 300px;
}

.carousel-image {
  width: 100%;
  height: 100%;
  max-width: 100%;
  max-height: 100%;
  object-fit: contain;
  border-radius: 4px;
}

.carousel-progress {
  height: 2px;
  background-color: #e5e7eb;
  overflow: hidden;
}

.progress-bar {
  height: 100%;
  background-color: #3b82f6;
  transition: width 0.3s ease;
}

.carousel-keywords {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  padding: 16px 20px;
  border-bottom: 1px solid #e5e7eb;
  background-color: #f9fafb;
}

.keyword-badge {
  background-color: #e5e7eb;
  color: #374151;
  padding: 4px 10px;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
}

.carousel-thumbnails {
  display: flex;
  overflow-x: auto;
  gap: 8px;
  padding: 12px 20px;
  background-color: #f9fafb;
}

.carousel-thumb {
  flex-shrink: 0;
  width: 60px;
  height: 60px;
  border: 2px solid #e5e7eb;
  border-radius: 4px;
  overflow: hidden;
  background: none;
  padding: 0;
  cursor: pointer;
  transition: border-color 0.2s;
}

.carousel-thumb img {
  width: 100%;
  height: 100%;
  object-fit: cover;
}

.carousel-thumb:hover {
  border-color: #3b82f6;
}

.carousel-thumb.active {
  border-color: #3b82f6;
  box-shadow: 0 0 0 2px rgba(59, 130, 246, 0.1);
}

.carousel-empty {
  padding: 40px;
  text-align: center;
  color: #6b7280;
  background-color: white;
  border-radius: 6px;
}
</style>
