<template>
  <div class="module-view">
    <div class="page-head">
      <div>
        <h2>{{ title }}</h2>
        <p>{{ title }} · 演示数据</p>
      </div>
      <span class="badge">M1 待填充</span>
    </div>
    <div class="module-body paper-card">
      <div class="module-icon seal">禾</div>
      <p>{{ title }}模块内容将在后续里程碑填充</p>
      <small>当前为 M0 脚手架占位 · 数据均为模拟</small>
    </div>
  </div>
</template>

<script setup lang="ts">
import { computed } from 'vue'
import { useRoute } from 'vue-router'

const route = useRoute()
const title = computed(() => (route.meta.title as string) ?? '模块')
</script>

<style scoped>
.page-head {
  display: flex;
  justify-content: space-between;
  align-items: flex-end;
  margin-bottom: 20px;
}
h2 {
  font-family: var(--font-serif);
  font-size: 22px;
  margin: 0 0 4px;
  font-weight: 500;
}
.page-head p {
  margin: 0;
  font-size: 12px;
  color: var(--ink-soft);
}
.badge {
  font-size: 11px;
  color: var(--cinnabar);
  border: 1px solid var(--line);
  padding: 4px 10px;
  border-radius: 3px;
}
.module-body {
  padding: 60px 20px;
  display: flex;
  flex-direction: column;
  align-items: center;
  gap: 12px;
}
.module-icon {
  width: 48px;
  height: 48px;
  font-size: 16px;
  border-radius: 50%;
}
.module-body p {
  margin: 0;
  font-size: 14px;
  color: var(--ink-soft);
}
.module-body small {
  font-size: 11px;
  color: var(--ink-faint);
}
</style>
