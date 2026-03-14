<script setup lang="ts">
import { computed } from 'vue';

interface Image {
  id: number;
  name: string;
  keywords?: string[];
}

interface Props {
  images: Image[];
  selectedKeywords: string[];
}

const props = defineProps<Props>();

const emit = defineEmits<{
  'keyword-selected': [keyword: string];
  'keyword-deselected': [keyword: string];
  'clear-keywords': [];
}>();

// Extract unique keywords from all images
const allKeywords = computed(() => {
  const keywordSet = new Set<string>();
  props.images.forEach(image => {
    if (image.keywords) {
      image.keywords.forEach(keyword => keywordSet.add(keyword));
    }
  });
  return Array.from(keywordSet).sort();
});

const toggleKeyword = (keyword: string) => {
  if (props.selectedKeywords.includes(keyword)) {
    emit('keyword-deselected', keyword);
  } else {
    emit('keyword-selected', keyword);
  }
};

const isKeywordSelected = (keyword: string) => {
  return props.selectedKeywords.includes(keyword);
};
</script>

<template>
  <div class="keyword-filter">
    <div class="filter-header">
      <h3>Filter by Keywords</h3>
      <button
        v-if="selectedKeywords.length > 0"
        @click="emit('clear-keywords')"
        class="clear-btn"
      >
        Clear All
      </button>
    </div>
    
    <div class="keywords-container">
      <button
        v-for="keyword in allKeywords"
        :key="keyword"
        :class="['keyword-btn', { active: isKeywordSelected(keyword) }]"
        @click="toggleKeyword(keyword)"
      >
        {{ keyword }}
      </button>
    </div>

    <p v-if="selectedKeywords.length > 0" class="active-keywords">
      <span class="count">{{ selectedKeywords.length }}</span> keyword(s) selected
    </p>
    <p v-else class="no-keywords">No keywords available. Add tags to your images to enable keyword filtering.</p>
  </div>
</template>

<style scoped>
.keyword-filter {
  background-color: white;
  padding: 20px;
  border-radius: 8px;
  border: 1px solid #e5e7eb;
  margin-bottom: 24px;
}

.filter-header {
  display: flex;
  justify-content: space-between;
  align-items: center;
  margin-bottom: 16px;
}

.filter-header h3 {
  margin: 0;
  font-size: 14px;
  font-weight: 600;
  color: #1f2937;
  text-transform: uppercase;
  letter-spacing: 0.5px;
}

.clear-btn {
  padding: 6px 12px;
  background-color: #f3f4f6;
  color: #4b5563;
  border: 1px solid #d1d5db;
  border-radius: 4px;
  font-size: 12px;
  font-weight: 500;
  cursor: pointer;
  transition: all 0.2s;
}

.clear-btn:hover {
  background-color: #e5e7eb;
  color: #1f2937;
}

.keywords-container {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 12px;
}

.keyword-btn {
  padding: 8px 14px;
  background-color: #f3f4f6;
  color: #4b5563;
  border: 1px solid #d1d5db;
  border-radius: 20px;
  cursor: pointer;
  font-size: 13px;
  font-weight: 500;
  transition: all 0.2s;
}

.keyword-btn:hover {
  background-color: #e5e7eb;
  border-color: #3b82f6;
}

.keyword-btn.active {
  background-color: #3b82f6;
  color: white;
  border-color: #3b82f6;
}

.active-keywords {
  margin: 0;
  font-size: 12px;
  color: #6b7280;
  text-align: center;
}

.count {
  font-weight: 600;
  color: #3b82f6;
}

.no-keywords {
  margin: 0;
  font-size: 12px;
  color: #9ca3af;
  text-align: center;
  font-style: italic;
}

@media (max-width: 640px) {
  .keyword-filter {
    padding: 16px;
  }

  .filter-header h3 {
    font-size: 12px;
  }

  .keywords-container {
    gap: 6px;
  }

  .keyword-btn {
    padding: 6px 12px;
    font-size: 12px;
  }
}
</style>
