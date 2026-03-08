<script setup lang="ts">
import { ref, computed } from 'vue';
  import axios from 'axios';

  interface Image {
    id: number;
    name: string;
    keywords?: string[];
  }

  const images = ref<Image[]>([]);
  const selectedId = ref<number | null>(null);
  const selectedFile = ref<File | null>(null);
  const fileInputRef = ref<HTMLInputElement | null>(null);
  const uploadMessage = ref<string>('');
  const searchQuery = ref<string>('');

  const filteredImages = computed(() => {
    if (!searchQuery.value) return images.value;
    const query = searchQuery.value.toLowerCase();
    return images.value.filter(img => {
      const matchName = img.name.toLowerCase().includes(query);
      const matchId = img.id.toString().includes(query);
      const matchKeyword = img.keywords && img.keywords.some(k => k.toLowerCase().includes(query));
      return matchName || matchId || matchKeyword;
    });
  });

  const fetchImages = async () => {
    try {
      const response = await axios.get('/images');
      if (response.status === 200) {
        images.value = response.data;
      }
    } catch (error) {
      console.error('Erreur lors de la récupération des images:', error);
    }
  };

  const handleFileChange = (event: Event) => {
    const target = event.target as HTMLInputElement;
    selectedFile.value = target.files?.[0] || null;
  };

  const uploadImage = async () => {
    if (!selectedFile.value) return;

    const formData = new FormData();
    formData.append('file', selectedFile.value);

    try {
      const response = await axios.post('/images', formData, {
        headers: {
          'Content-Type': 'multipart/form-data',
        },
      });
      if (response.status === 201 || response.status === 200) {
        uploadMessage.value = 'Image uploadée avec succès !';
        fetchImages(); // Actualiser la liste
        selectedFile.value = null;
        if (fileInputRef.value) fileInputRef.value.value = '';
      }
    } catch (error: any) {
      if (error.response?.status === 415) {
        uploadMessage.value = 'Erreur : Seules les images JPEG et PNG sont acceptées.';
      } else {
        uploadMessage.value = 'Erreur lors de l\'upload de l\'image.';
      }
      console.error('Erreur upload:', error);
    }
  };

  const deleteImage = async () => {
    if (!selectedId.value) return;

    try {
      const response = await axios.delete(`/images/${selectedId.value}`);
      if (response.status === 204 || response.status === 200) {
        uploadMessage.value = 'Image supprimée avec succès !';
        selectedId.value = null;
        fetchImages();
      }
    } catch (error) {
      console.error('Erreur lors de la suppression:', error);
      uploadMessage.value = 'Erreur lors de la suppression de l\'image.';
    }
  };

  // Appel initial pour charger les images
  fetchImages();
</script>
<template>
  <div id="app">

    <div class="upload-container">
      <h2>Uploader une nouvelle image</h2>
      <div class="form-group">
        <input
          type="file"
          ref="fileInputRef"
          @change="handleFileChange"
          accept="image/jpeg, image/png"
        />
        <button @click="uploadImage" :disabled="!selectedFile">
          Envoyer l'image
        </button>
      </div>
      <p v-if="uploadMessage" :class="{ 'success-msg': uploadMessage.includes('succès'), 'error-msg': uploadMessage.includes('Erreur') }">
        {{ uploadMessage }}
      </p>
    </div>

    <hr />

    <div class="gallery-container">
      <h2>Available images :</h2>
      <div class="search-group">
        <input 
          type="text" 
          v-model="searchQuery" 
          placeholder="Rechercher par nom, ID ou mot-clé..." 
          class="search-input"
        />
      </div>
      <select v-model="selectedId">
        <option :value="null" disabled>Choisir une image</option>
        <option v-for="image in filteredImages" :key="image.id" :value="image.id">
          {{ image.name }} (ID: {{ image.id }})
        </option>
      </select>

      <div v-if="selectedId" class="image-preview">
        <h3>Image sélectionnée :</h3>
        <button @click="deleteImage" class="delete-btn">Supprimer l'image</button>
        <br/><br/>
        <img :src="`http://localhost:8080/images/${selectedId}`" alt="Image sélectionnée" />
      </div>
    </div>
  </div>
</template>

<style scoped>
.success-msg {
  color: green;
}

.error-msg {
  color: red;
}

.search-input {
  width: 100%;
  padding: 8px;
  margin-bottom: 10px;
  box-sizing: border-box;
}

.delete-btn {
  background-color: #ff4d4f;
  color: white;
  border: none;
  padding: 8px 16px;
  cursor: pointer;
  border-radius: 4px;
}

.delete-btn:hover {
  background-color: #ff7875;
}
</style>
