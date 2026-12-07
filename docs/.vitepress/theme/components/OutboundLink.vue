<template>
  <!-- marks a link that leaves the site, as VuePress's built-in component did -->
  <svg class="outbound-link" aria-hidden="true" xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100" width="15" height="15">
    <path fill="currentColor" d="M18.8,85.1h56l0,0c2.2,0,4-1.8,4-4v-32h-8v28h-48v-48h28v-8h-32l0,0c-2.2,0-4,1.8-4,4v56C14.8,83.3,16.6,85.1,18.8,85.1z"/>
    <polygon fill="currentColor" points="45.7,48.7 51.3,54.3 77.2,28.5 77.2,37.2 85.2,37.2 85.2,14.9 62.8,14.9 62.8,22.9 71.5,22.9"/>
  </svg>
</template>

<script>
export default {
  name: "OutboundLink"
};
</script>

<style scoped>
.outbound-link {
  display: inline-block;
  vertical-align: middle;
  position: relative;
  top: -1px;
  margin-left: 2px;
  color: var(--vp-c-text-3);
}
</style>
