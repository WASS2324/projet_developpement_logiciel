<script setup lang="ts">
import { ref, watch } from 'vue';
import axios from 'axios';


interface Image {
  id: number;
  name: string;
  keywords?: string[];
}


const searchById = ref(true);
const searchByName = ref(true);
const searchByKeyword = ref(true);


const isNightMode = ref(false);


const toggleNightMode = () => {
  isNightMode.value = !isNightMode.value;
  // Apply class to body for global styling if needed
  if (isNightMode.value) {
    document.body.classList.add('night-mode-body');
  } else {
    document.body.classList.remove('night-mode-body');
  }
};


const images = ref<Image[]>([]);
const selectedId = ref<number | null>(null);
const selectedFile = ref<File | null>(null);
const fileInputRef = ref<HTMLInputElement | null>(null);
const uploadMessage = ref<string>('');
const searchQuery = ref<string>('');


const similarImages = ref<{id: number, score: number}[]>([]);
const simCount = ref<number>(5);
const simDescriptor = ref<string>('rgb');
const simError = ref<string>('');


const newKeyword = ref<string>('');
const keywordMessage = ref<string>('');
const selectedImageKeywords = ref<string[]>([]);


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


const refreshKeywords = async () => {
  await fetchImages();
  const updated = images.value.find(img => img.id === selectedId.value);
  selectedImageKeywords.value = updated?.keywords ?? [];
};


watch(selectedId, (newId) => {
  similarImages.value = [];
  simError.value = '';
  keywordMessage.value = '';
  newKeyword.value = '';
  if (newId) {
    const img = images.value.find(i => i.id === newId);
    selectedImageKeywords.value = img?.keywords ?? [];
  } else {
    selectedImageKeywords.value = [];
  }
});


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
      headers: { 'Content-Type': 'multipart/form-data' },
    });
    if (response.status === 201 || response.status === 200) {
      uploadMessage.value = 'Image uploadée avec succès !';
      fetchImages();
      selectedFile.value = null;
      if (fileInputRef.value) fileInputRef.value.value = '';
    }
  } catch (error: any) {
    if (error.response?.status === 415) {
      uploadMessage.value = 'Erreur : Seules les images JPEG et PNG sont acceptées.';
    } else {
      uploadMessage.value = "Erreur lors de l'upload de l'image.";
    }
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
    uploadMessage.value = "Erreur lors de la suppression de l'image.";
  }
};


const searchImages = async () => {
  if (!searchQuery.value.trim()) {
    fetchImages();
    return;
  }
  try {
    const response = await axios.post('/images/search', {
      query: searchQuery.value,
      searchId: searchById.value,
      searchName: searchByName.value,
      searchKeyword: searchByKeyword.value,
    });
    if (response.status === 200) {
      const ids: number[] = response.data;
      const allLoaded = images.value;
      images.value = ids.map(id => allLoaded.find(img => img.id === id) ?? { id, name: `Image ${id}` });
    }
  } catch (error) {
    console.error('Erreur recherche :', error);
  }
};


const addKeyword = async () => {
  if (!selectedId.value || !newKeyword.value.trim()) return;
  try {
    await axios.put(`/images/${selectedId.value}/keywords`, null, {
      params: { tag: newKeyword.value.trim() }
    });
    newKeyword.value = '';
    keywordMessage.value = '';
    await refreshKeywords();
  } catch (error) {
    keywordMessage.value = "Erreur lors de l'ajout du mot-clé.";
  }
};


const removeKeyword = async (tag: string) => {
  if (!selectedId.value) return;
  try {
    await axios.delete(`/images/${selectedId.value}/keywords`, {
      params: { tag }
    });
    keywordMessage.value = '';
    await refreshKeywords();
  } catch (error) {
    keywordMessage.value = 'Erreur lors de la suppression du mot-clé.';
  }
};


const fetchSimilarImages = async () => {
  if (!selectedId.value) return;
  try {
    similarImages.value = [];
    simError.value = '';
    const response = await axios.get(
      `/images/${selectedId.value}/similar?number=${simCount.value}&descriptor=${simDescriptor.value}`
    );
    if (response.status === 200) {
      similarImages.value = response.data;
    }
  } catch (error: any) {
    if (error.response?.status === 400) {
      simError.value = 'Erreur : Descripteur invalide.';
    } else {
      simError.value = "Erreur lors de la recherche d'images similaires.";
    }
  }
};


const downloadImage = async () => {
  if (!selectedId.value) return;
  try {
    const response = await axios.get(`/images/${selectedId.value}`, {
      responseType: 'blob'
    });
    const url = window.URL.createObjectURL(new Blob([response.data]));
    const link = document.createElement('a');
    link.href = url;
   
    const img = images.value.find(i => i.id === selectedId.value);
    const fileName = img?.name || `image_${selectedId.value}.jpg`;
   
    link.setAttribute('download', fileName);
    document.body.appendChild(link);
    link.click();
   
    if (link.parentNode) {
      link.parentNode.removeChild(link);
    }
    window.URL.revokeObjectURL(url);
  } catch (error) {
    console.error('Erreur lors du téléchargement:', error);
    uploadMessage.value = "Erreur lors du téléchargement de l'image.";
  }
};


fetchImages();
</script>


<template>
  <div id="app" :class="{ 'night-mode': isNightMode }">
    <div class="header-bar">
      <button @click="toggleNightMode" class="theme-toggle-btn">
        {{ isNightMode ? '☀️ Mode Clair' : '🌙 Mode Sombre' }}
      </button>
    </div>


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
          placeholder="Rechercher..."
          class="search-input"
          @keyup.enter="searchImages"
        />
        <div class="search-options">
          <label><input type="checkbox" v-model="searchById"> ID</label>
          <label><input type="checkbox" v-model="searchByName"> Nom</label>
          <label><input type="checkbox" v-model="searchByKeyword"> Keyword</label>
        </div>
        <button @click="searchImages">Rechercher</button>
        <button @click="() => { searchQuery = ''; fetchImages(); }" class="reset-btn">
          Réinitialiser
        </button>
      </div>


      <select v-model="selectedId">
        <option :value="null" disabled>Choisir une image</option>
        <option v-for="image in images" :key="image.id" :value="image.id">
          {{ image.name }} (ID: {{ image.id }})
        </option>
      </select>


      <div v-if="selectedId" class="image-preview">
        <h3>Image sélectionnée :</h3>
        <div class="action-buttons">
          <button @click="deleteImage" class="delete-btn">Supprimer l'image</button>
          <button @click="downloadImage" class="download-btn">Télécharger l'image</button>
        </div>
        <br/><br/>
        <img :src="`/images/${selectedId}`" alt="Image sélectionnée" style="max-width: 500px;" />


        <!-- Section Mots-clés -->
        <div class="keywords-section">
          <h3>Mots-clés</h3>


          <div class="keywords-list" v-if="selectedImageKeywords.length > 0">
            <span
              v-for="kw in selectedImageKeywords"
              :key="kw"
              class="keyword-tag"
              @click="removeKeyword(kw)"
              title="Cliquer pour supprimer"
            >
              {{ kw }}<span class="remove-x">✕</span>
            </span>
          </div>
          <p v-else class="no-keywords">Aucun mot-clé pour cette image.</p>


          <div class="keyword-add">
            <input
              type="text"
              v-model="newKeyword"
              placeholder="Nouveau mot-clé..."
              @keyup.enter="addKeyword"
            />
            <button @click="addKeyword" :disabled="!newKeyword.trim()">Ajouter</button>
          </div>
          <p v-if="keywordMessage" class="error-msg">{{ keywordMessage }}</p>
        </div>


        <!-- Section Similarité -->
        <div class="similarity-section">
          <h3>Rechercher des images similaires</h3>
          <div class="sim-controls">
            <label>
              Nombre :
              <input type="number" v-model.number="simCount" min="1" max="50" style="width: 60px;" />
            </label>
            <label>
              Descripteur :
              <select v-model="simDescriptor">
                <option value="rgb">RGB 3D</option>
                <option value="hsv">Teinte/Saturation 2D</option>
                <option value="gradient">Gradient 1D</option>
              </select>
            </label>
            <button @click="fetchSimilarImages">Chercher</button>
          </div>
          <p v-if="simError" class="error-msg">{{ simError }}</p>


          <div v-if="similarImages.length > 0" class="sim-results">
            <h4>Résultats :</h4>
            <div class="sim-grid">
              <div v-for="sim in similarImages" :key="sim.id" class="sim-item">
                <img :src="`/images/${sim.id}`" :alt="`Image ${sim.id}`" />
                <p>ID: {{ sim.id }}</p>
                <p>Score: {{ sim.score.toFixed(2) }}</p>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>
  </div>
</template>


<style>
/* Global body styles for scrollbars and background outside #app if needed */
body.night-mode-body {
  background-color: #1a1a1a;
  color: #e0e0e0;
}
</style>


<style scoped>
#app {
  transition: background-color 0.3s, color 0.3s;
  min-height: 100vh;
  padding: 20px;
}


#app.night-mode {
  background-color: #1a1a1a;
  color: #e0e0e0;
}


.header-bar {
  display: flex;
  justify-content: flex-end;
  margin-bottom: 20px;
}


.theme-toggle-btn {
  background-color: transparent;
  border: 1px solid currentColor;
  padding: 8px 16px;
  border-radius: 20px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  transition: all 0.3s ease;
  color: inherit;
}


.theme-toggle-btn:hover {
  background-color: rgba(136,136,136,0.1);
}


.success-msg { color: green; }
.error-msg { color: red; }


.search-input {
  width: 100%;
  padding: 8px;
  margin-bottom: 10px;
  box-sizing: border-box;
}


.search-group {
  display: flex;
  flex-direction: column;
  gap: 8px;
  margin-bottom: 12px;
}


.search-options {
  display: flex;
  gap: 12px;
}


.delete-btn {
  background-color: #ff4d4f;
  color: white;
  border: none;
  padding: 8px 16px;
  cursor: pointer;
  border-radius: 4px;
}
.delete-btn:hover { background-color: #ff7875; }


.action-buttons {
  display: flex;
  gap: 10px;
  margin-bottom: 10px;
}


.download-btn {
  background-color: #1890ff;
  color: white;
  border: none;
  padding: 8px 16px;
  cursor: pointer;
  border-radius: 4px;
}
.download-btn:hover { background-color: #40a9ff; }


.reset-btn {
  background-color: transparent;
  border: 1px solid rgba(136,136,136,0.4);
  padding: 6px 12px;
  border-radius: 4px;
  cursor: pointer;
  color: inherit;
}


/* ===== Keywords ===== */
.keywords-section {
  margin-top: 20px;
  padding: 16px 20px;
  border: 1px solid rgba(136,136,136,0.2);
  border-radius: 8px;
  text-align: left;
}


.keywords-section h3 {
  margin-top: 0;
  margin-bottom: 12px;
}


.keywords-list {
  display: flex;
  flex-wrap: wrap;
  gap: 8px;
  margin-bottom: 14px;
}


.keyword-tag {
  display: inline-flex;
  align-items: center;
  gap: 6px;
  background-color: rgba(99, 179, 237, 0.12);
  border: 1px solid rgba(99, 179, 237, 0.35);
  padding: 4px 12px;
  border-radius: 20px;
  font-size: 0.85rem;
  cursor: pointer;
  transition: background-color 0.18s, border-color 0.18s;
  user-select: none;
}


.keyword-tag:hover {
  background-color: rgba(255, 77, 79, 0.18);
  border-color: rgba(255, 77, 79, 0.45);
}


.remove-x {
  font-size: 0.7rem;
  opacity: 0.5;
  transition: opacity 0.18s, color 0.18s;
}


.keyword-tag:hover .remove-x {
  opacity: 1;
  color: #ff4d4f;
}


.no-keywords {
  color: rgba(136,136,136,0.65);
  font-style: italic;
  font-size: 0.9rem;
  margin-bottom: 12px;
}


.keyword-add {
  display: flex;
  gap: 8px;
  align-items: center;
  margin-top: 4px;
}


.keyword-add input {
  flex: 1;
  padding: 6px 10px;
}


/* ===== Similarité ===== */
.similarity-section {
  margin-top: 30px;
  padding: 20px;
  background-color: transparent;
  border-radius: 8px;
  text-align: left;
}


.sim-controls {
  display: flex;
  gap: 15px;
  align-items: center;
  margin-bottom: 20px;
}


.sim-grid {
  display: flex;
  gap: 20px;
  flex-wrap: wrap;
}


.sim-item {
  background: transparent;
  border: 1px solid rgba(136,136,136,0.2);
  padding: 15px;
  text-align: center;
  border-radius: 8px;
  box-shadow: 0 2px 4px rgba(0,0,0,0.1);
  transition: background-color 0.3s, border-color 0.3s;
}


#app.night-mode .sim-item {
  border-color: rgba(255,255,255,0.2);
  background: #2a2a2a;
}
#app.night-mode .keywords-section {
    border-color: rgba(255,255,255,0.2);
}


#app.night-mode .search-input,
#app.night-mode select,
#app.night-mode .keyword-add input,
#app.night-mode .sim-controls input {
   background-color: #2a2a2a;
   color: #e0e0e0;
   border-color: rgba(255,255,255,0.3);
}


#app.night-mode button:not(.delete-btn):not(.download-btn):not(.theme-toggle-btn) {
    background-color: #333;
    color: #e0e0e0;
    border: 1px solid rgba(255,255,255,0.3);
}


#app.night-mode button:not(.delete-btn):not(.download-btn):not(.theme-toggle-btn):hover {
    background-color: #444;
}


.sim-item img {
  max-width: 200px;
  max-height: 200px;
  object-fit: contain;
  margin-bottom: 10px;
}


input, select {
  background-color: transparent;
  color: inherit;
  border: 1px solid rgba(136,136,136,0.4);
  padding: 8px;
  border-radius: 4px;
}


select option {
  background-color: #242424;
  color: white;
}
</style>


