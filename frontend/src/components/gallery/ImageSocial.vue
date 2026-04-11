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
    console.error("Error fetching like count", e)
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
    console.error("Error fetching like state", e)
  }
}

// Use the isLikedByMe status returned by the backend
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
    console.error("Error toggling like", e)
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
  background: var(--bg-subtle);
  border-radius: var(--r-lg);
  overflow: hidden;
  border: 1px solid var(--border);
}

.social-header {
  display: flex;
  border-bottom: 1px solid var(--border);
}

.like-btn, .toggle-btn {
  flex: 1;
  padding: 11px 12px;
  border: none;
  background: transparent;
  font-weight: 600;
  font-size: 0.875rem;
  font-family: inherit;
  cursor: pointer;
  display: flex;
  align-items: center;
  justify-content: center;
  gap: 7px;
  transition: background var(--t) var(--ease), color var(--t) var(--ease);
  color: var(--text-secondary);
}

.like-btn:hover:not(:disabled), .toggle-btn:hover {
  background: var(--border-muted);
  color: var(--text);
}

.like-btn:disabled {
  opacity: 0.6;
  cursor: not-allowed;
}

.like-btn {
  border-right: 1px solid var(--border);
}

.liked-icon {
  color: #E11D48;
}

/* Comments */
.comments-container {
  padding: 1rem;
  display: flex;
  flex-direction: column;
  gap: 12px;
}

.comments-list {
  display: flex;
  flex-direction: column;
  gap: 8px;
  max-height: 240px;
  overflow-y: auto;
  scrollbar-width: thin;
  scrollbar-color: var(--border) transparent;
}

.comment-item {
  background: var(--bg-elevated);
  padding: 11px 13px;
  border-radius: var(--r-md);
  border: 1px solid var(--border);
}

.comment-header {
  display: flex;
  justify-content: space-between;
  font-size: 0.8rem;
  margin-bottom: 6px;
  color: var(--text-muted);
}

.comment-header strong {
  color: var(--text-secondary);
  font-weight: 600;
}

.comment-content {
  margin: 0;
  font-size: 0.9rem;
  line-height: 1.5;
  word-break: break-word;
  color: var(--text);
}

/* Add comment */
.add-comment-box {
  display: flex;
  flex-direction: column;
  gap: 8px;
}

textarea {
  width: 100%;
  padding: 10px 12px;
  border: 1px solid var(--border);
  border-radius: var(--r-md);
  resize: vertical;
  font-family: inherit;
  font-size: 0.875rem;
  background: var(--bg-input);
  color: var(--text);
  box-sizing: border-box;
  transition: border-color var(--t) var(--ease), box-shadow var(--t) var(--ease);
  min-height: 70px;
}

textarea::placeholder {
  color: var(--text-muted);
}

textarea:focus {
  outline: none;
  border-color: var(--accent);
  box-shadow: 0 0 0 3px var(--accent-ring);
}

.submit-btn {
  align-self: flex-end;
  background: var(--accent);
  color: #fff;
  border: none;
  padding: 8px 18px;
  border-radius: var(--r-md);
  cursor: pointer;
  font-family: inherit;
  font-size: 0.875rem;
  font-weight: 600;
  display: flex;
  align-items: center;
  gap: 7px;
  transition: background var(--t) var(--ease);
}

.submit-btn:hover:not(:disabled) {
  background: var(--accent-hover);
}

.submit-btn:disabled {
  opacity: 0.45;
  cursor: not-allowed;
}

.login-prompt {
  text-align: center;
  font-style: italic;
  color: var(--text-muted);
  font-size: 0.875rem;
  margin: 0;
  padding: 6px 0;
}

.no-comments {
  text-align: center;
  color: var(--text-muted);
  padding: 1.25rem 0;
  font-size: 0.875rem;
  font-style: italic;
}

.loading-state, .error-msg {
  text-align: center;
  font-size: 0.875rem;
  color: var(--text-muted);
}

.error-msg {
  color: var(--danger);
}

.like-count {
  font-weight: 700;
  font-size: 0.9rem;
}
</style>
