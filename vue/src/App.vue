<template>
  <div id="app">
    <router-view />
  </div>
</template>

<style>
#app {
  /* 1. 柔和的蓝绿渐变背景（适配侧边栏的青绿色调） */
  background: linear-gradient(120deg, #f0f9ff 0%, #e6f7ff 50%, #d9f2ff 100%);
  /* 2. 让背景占满整个屏幕高度 */
  min-height: 100vh;
  /* 3. 可选：添加轻微的“缓慢渐变动画”，让背景更灵动（不喜欢可以删掉） */
  background-size: 200% 200%;
  animation: gradientMove 15s ease infinite;
}

/* 动画关键帧：让渐变缓慢移动 */
@keyframes gradientMove {
  0% { background-position: 0% 50%; }
  50% { background-position: 100% 50%; }
  100% { background-position: 0% 50%; }
}
</style>