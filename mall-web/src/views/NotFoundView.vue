<template>
  <div class="container notfound-page">
    <div class="notfound-code">404</div>
    <h1 class="notfound-title">哎呀，页面走丢了</h1>
    <p class="notfound-text">您访问的页面不存在或已被移除，去首页逛逛吧。</p>
    <RouterLink to="/" class="btn btn-primary btn-lg">返回首页</RouterLink>
  </div>
</template>

<script setup lang="ts">
import { RouterLink } from 'vue-router'
</script>
