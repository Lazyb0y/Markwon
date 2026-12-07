<template>
  <!-- above the home page and the 5.x pages, until 5.0.0 is released -->
  <div v-if="shown" class="info custom-block">
    <p class="custom-block-title">IN DEVELOPMENT</p>
    <p>
      These pages describe Markwon 5.0.0, which is in development. Apps get 4.6.2 from Maven
      Central; its documentation is under
      <a :href="withBase('/docs/v4/install.html')">API Version, 4.x.x</a>.
    </p>
  </div>
</template>

<script setup>
import { computed } from "vue";
import { useData, withBase } from "vitepress";

const { page } = useData();

const shown = computed(() => {
  const file = page.value.filePath;
  return file === "README.md" || file.startsWith("docs/v5/");
});
</script>
