<script setup lang="ts">
import { computed } from 'vue';

interface Props {
  message: string;
  type?: 'error' | 'success' | 'warning' | 'info';
  dismiss?: boolean;
}

const props = withDefaults(defineProps<Props>(), {
  type: 'error',
  dismiss: true,
});

const emit = defineEmits<{
  close: [];
}>();

const alertClass = computed(() => ({
  'alert': true,
  'alert-error': props.type === 'error',
  'alert-success': props.type === 'success',
  'alert-warning': props.type === 'warning',
  'alert-info': props.type === 'info',
}));

const handleClose = () => {
  emit('close');
};

const getIcon = () => {
  switch (props.type) {
    case 'error': return '✕';
    case 'success': return '✓';
    case 'warning': return '!';
    case 'info': return 'i';
    default: return 'i';
  }
};
</script>

<template>
  <div v-if="message" :class="alertClass">
    <div class="alert-content">
      <span class="alert-icon">{{ getIcon() }}</span>
      <span class="alert-message">{{ message }}</span>
      <button v-if="dismiss" class="alert-close" @click="handleClose">×</button>
    </div>
  </div>
</template>

<style scoped>
.alert {
  padding: 14px 16px;
  margin-bottom: 12px;
  border-radius: 6px;
  border-left: 4px solid;
  animation: slideIn 0.3s ease-in-out;
  font-size: 14px;
}

@keyframes slideIn {
  from {
    opacity: 0;
    transform: translateX(-10px);
  }
  to {
    opacity: 1;
    transform: translateX(0);
  }
}

.alert-content {
  display: flex;
  align-items: center;
  gap: 12px;
}

.alert-error {
  background-color: #fee2e2;
  border-color: #ef4444;
  color: #7f1d1d;
}

.alert-success {
  background-color: #dcfce7;
  border-color: #22c55e;
  color: #15803d;
}

.alert-warning {
  background-color: #fef3c7;
  border-color: #f59e0b;
  color: #92400e;
}

.alert-info {
  background-color: #dbeafe;
  border-color: #3b82f6;
  color: #1e40af;
}

.alert-icon {
  flex-shrink: 0;
  font-weight: bold;
  font-size: 16px;
  width: 20px;
  height: 20px;
  display: flex;
  align-items: center;
  justify-content: center;
  border-radius: 50%;
  background-color: rgba(0, 0, 0, 0.1);
}

.alert-message {
  flex: 1;
  line-height: 1.5;
}

.alert-close {
  flex-shrink: 0;
  background: none;
  border: none;
  padding: 0;
  cursor: pointer;
  font-size: 20px;
  opacity: 0.6;
  transition: opacity 0.2s;
  color: inherit;
  width: 24px;
  height: 24px;
  display: flex;
  align-items: center;
  justify-content: center;
}

.alert-close:hover {
  opacity: 1;
}
</style>
