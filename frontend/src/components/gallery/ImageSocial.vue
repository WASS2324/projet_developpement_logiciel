<script setup lang="ts">
import { ref, watch } from 'vue'
import axios from 'axios'
import { isAuthenticated } from '../../auth'

const props = defineProps<{ imageId: number }>()

interface Comment {
  id: number
  userId: number
  user?: {
    id: number
    username: string
  }
  content: string
  createdAt: string
}

const comments = ref<Comment[]>([])
const newComment = ref("")
const loading = ref(false)
const errorMsg = ref("")
const showComments = ref(false)
const likeCount = ref(0)
const isLiking = ref(false)
const isLikedByMe = ref(false)

const loadLikes = async () => {
  if (!props.imageId) return
  try {
    const res = await axios.get(`/images/${props.imageId}/likes/count`)
    likeCount.value = res.data
  } catch (e) {
    console.error("Erreur récupération likes", e)
  }
}

const loadLikeState = async () => {
  if (!props.imageId || !isAuthenticated.value) {
    isLikedByMe.value = false
    return
  }
  try {
    const res = await axios.get(`/images/${props.imageId}/like/state`)
    isLikedByMe.value = res.data
  } catch (e) {
    console.error("Erreur récupération état du like", e)
  }
}

// Utilisation du statut isLikedByMe renvoyé par le backend
const toggleLike = async () => {
  if (!isAuthenticated.value || isLiking.value) return
  isLiking.value = true
  
  try {
    if (isLikedByMe.value) {
      await axios.delete(`/images/${props.imageId}/like`)
      isLikedByMe.value = false
    } else {
      await axios.post(`/images/${props.imageId}/like`)
      isLikedByMe.value = true
    }
  } catch (e) {
    console.error("Erreur ajout/retrait de like", e)
  } finally {
    await loadLikes()
    isLiking.value = false
  }
}

const loadComments = async () => {
  if (!props.imageId) return
  loading.value = true
  errorMsg.value = ""
  
  try {
    const res = await axios.get(`/images/${props.imageId}/comments`)
    comments.value = res.data
  } catch (e) {
    console.error(e)
    errorMsg.value = "Impossible de charger les commentaires"
  } finally {
    loading.value = false
  }
}

const addComment = async () => {
  if (!newComment.value.trim()) return
  
  try {
    await axios.post(`/images/${props.imageId}/comments`, { content: newComment.value })
    newComment.value = ""
    await loadComments()
  } catch (e) {
    console.error(e)
    errorMsg.value = "Erreur lors de l'ajout du commentaire"
  }
}

const formatDate = (dateStr: string) => {
  return new Date(dateStr).toLocaleString('fr-FR', {
    day: '2-digit', month: 'short', hour: '2-digit', minute: '2-digit'
  })
}

watch(() => props.imageId, () => {
  loadLikes()
  loadLikeState()
  if (showComments.value) loadComments()
}, { immediate: true })

watch(isAuthenticated, (val) => {
  if (val) {
    loadLikeState()
  } else {
    isLikedByMe.value = false
  }
})

watch(showComments, (val) => {
  if (val) loadComments()
})
</script>

<template>
  <div class="social-section">
    <div class="social-header">
      <button class="like-btn" @click="toggleLike" :disabled="!isAuthenticated || isLiking" :title="isAuthenticated ? 'Aimer cette image' : 'Connectez-vous pour aimer'">
        <i class="fa-solid fa-heart" :class="{'liked-icon': isLikedByMe}"></i>
        <span class="like-count">{{ likeCount }}</span>
      </button>
      
      <button class="toggle-btn" @click="showComments = !showComments">
        <i class="fa-solid fa-comments"></i>
        {{ showComments ? 'Masquer' : 'Commentaires' }}
      </button>
    </div>
    
      
    <div v-if="showComments" class="comments-container">
      <div class="add-comment-box" v-if="isAuthenticated">
        <textarea v-model="newComment" placeholder="Écrire un commentaire..." rows="2"></textarea>
        <button @click="addComment" :disabled="!newComment.trim()" class="submit-btn">
          Envoyer <i class="fa-solid fa-paper-plane"></i>
        </button>
      </div>
      <p v-else class="login-prompt">Connectez-vous pour participer à la discussion.</p>
      
      <p v-if="loading" class="loading-state">Chargement...</p>
      <p v-if="errorMsg" class="error-msg">{{ errorMsg }}</p>
      
      
      <div v-else class="comments-list">
        <p v-if="comments.length === 0" class="no-comments">Aucun commentaire pour le moment.</p>
        
        <div v-for="c in comments" :key="c.id" class="comment-item">
          <div class="comment-header">
            <strong>{{ c.user?.username || 'Utilisateur #' + c.userId }}</strong>
            <span class="comment-date">{{ formatDate(c.createdAt) }}</span>
          </div>
          <p class="comment-content">{{ c.content }}</p>
        </div>
      </div>
      
    </div>
  </div>
</template>

<style scoped>
.social-section {
  margin-top: 1.5rem;
  background: rgba(0,0,0,0.02);
  border-radius: 8px;
  overflow: hidden;
  border: 1px solid rgba(136,136,136,0.1);
}

body.night-mode-body .social-section {
  background: rgba(255,255,255,0.03);
  border-color: rgba(255,255,255,0.05);
}

.social-header {
  display: flex;
  border-bottom: 1px solid rgba(136,136,136,0.1);
}

body.night-mode-body .social-header {
  border-bottom-color: rgba(255,255,255,0.05);
}

.like-btn, .toggle-btn {
  flex: 1;
  padding: 12px;
  border: none;
  background: transparent;
  font-weight: 600;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 8px;
  transition: background 0.2s;
  color: inherit;
}

.like-btn:hover:not(:disabled), .toggle-btn:hover {
  background: rgba(136,136,136,0.1);
}

.like-btn:disabled {
  opacity: 0.7;
  cursor: not-allowed;
}

.like-btn {
  border-right: 1px solid rgba(136,136,136,0.1);
}

body.night-mode-body .like-btn {
  border-right-color: rgba(255,255,255,0.05);
}

.liked-icon {
  color: #e91e63;
  font-size: 1.1rem;
}

.comments-container {
  padding: 1rem;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 12px;
  margin-bottom: 1rem;
  max-height: 250px;
  overflow-y: auto;
}

.comment-item {
  background: #fff;
  padding: 12px;
  border-radius: 6px;
  box-shadow: 0 1px 2px rgba(0,0,0,0.05);
  border: 1px solid rgba(0,0,0,0.05);
}

body.night-mode-body .comment-item {
  background: #2a2a2a;
  border-color: rgba(255,255,255,0.05);
}

.comment-header {
  display: flex;
  justify-content: space-between;
  font-size: 0.85rem;
  margin-bottom: 8px;
  color: #555;
}

body.night-mode-body .comment-header {
  color: #aaa;
}

.comment-content {
  margin: 0;
  font-size: 0.95rem;
  line-height: 1.4;
  word-break: break-word;
}

.add-comment-box {
  display: flex;
  flex-direction: column;
  gap: 10px;
}

textarea {
  width: 100%;
  padding: 10px;
  border: 1px solid #ccc;
  border-radius: 6px;
  resize: vertical;
  font-family: inherit;
  box-sizing: border-box;
}

textarea:focus {
  outline: none;
  border-color: #2196F3;
}

body.night-mode-body textarea {
  background: #333;
  color: #fff;
  border-color: #555;
}

body.night-mode-body textarea:focus {
  border-color: #64b5f6;
}

.submit-btn {
  align-self: flex-end;
  background: #2196F3;
  color: white;
  border: none;
  padding: 8px 18px;
  border-radius: 4px;
  cursor: pointer;
  display: flex;
  align-items: center;
  gap: 8px;
  font-weight: 600;
  transition: background-color 0.2s;
}

.submit-btn:hover:not(:disabled) {
  background: #1976D2;
}

.submit-btn:disabled {
  opacity: 0.5;
  cursor: not-allowed;
  background: #ccc;
}

body.night-mode-body .submit-btn:disabled {
  background: #555;
  color: #888;
}

.login-prompt {
  text-align: center;
  font-style: italic;
  color: #666;
  font-size: 0.9rem;
  margin: 10px 0 0 0;
}

.no-comments {
  text-align: center;
  color: #888;
  padding: 1rem 0;
  font-style: italic;
}
</style>
