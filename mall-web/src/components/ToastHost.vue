<template>
  <div class="toast-host" aria-live="polite">
    <TransitionGroup name="toast">
      <div v-for="item in state.toasts" :key="item.id" class="toast" :class="'toast-' + item.type" @click="dismissToast(item.id)">
        {{ item.text }}
      </div>
    </TransitionGroup>
  </div>
</template>

<script setup lang="ts">
import { useToasts, dismissToast } from '../composables/toast'

const state = useToasts()
</script>
