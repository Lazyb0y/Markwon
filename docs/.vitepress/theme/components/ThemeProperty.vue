<template>
    <!-- with its tbody, as a browser parses the page, or the rendered page and Vue disagree -->
    <table>
        <tbody>
            <tr><td><b>name</b></td><td><code>{{name}}</code></td></tr>
            <tr><td><b>type</b></td><td><code>{{type}}</code></td></tr>
            <tr><td><b>default</b></td><td v-html="defaults"></td></tr>
        </tbody>
    </table>
</template>

<script>
export default {
  name: "ThemeProperty",
  props: ["name", "type", "defaults"]
};
</script>

