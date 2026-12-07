import fs from 'node:fs'
import path from 'node:path'
import { fileURLToPath } from 'node:url'
import { defineConfig, type DefaultTheme } from 'vitepress'

const base = '/Markwon/'
const srcDir = path.resolve(path.dirname(fileURLToPath(import.meta.url)), '..')

// Each folder's README.md is its page, so the pages also read well on GitHub. VitePress serves
// index.md for a folder, so every README.md is served as one.
const readmes = (dir: string): string[] => fs.readdirSync(path.join(srcDir, dir), { withFileTypes: true })
  .flatMap((entry) => {
    const relative = dir ? `${dir}/${entry.name}` : entry.name
    if (entry.isDirectory()) {
      return entry.name.startsWith('.') || entry.name === 'node_modules' || entry.name === 'public' ? [] : readmes(relative)
    }
    return entry.name === 'README.md' ? [relative] : []
  })

const rewrites = Object.fromEntries(readmes('').map((file) => [file, file.replace(/README\.md$/, 'index.md')]))

// A sidebar entry as VuePress wrote it ('', a folder ending with '/', or a page ending with
// '.md'), titled with the page's title, as VuePress did.
const page = (link: string): DefaultTheme.SidebarItem => {
  const file = link === '' ? 'README.md' : link.endsWith('/') ? `${link.slice(1)}README.md` : link.slice(1)
  const text = fs.readFileSync(path.join(srcDir, file), 'utf-8')
  const title = text.match(/^---[\s\S]*?^title:\s*['"]?(.+?)['"]?\s*$[\s\S]*?^---/m)?.[1]
    ?? text.match(/^#\s+(.+)$/m)?.[1]
    ?? file
  return { text: title, link: link === '' ? '/' : link.replace(/\.md$/, '') }
}

const group = (text: string, links: string[]): DefaultTheme.SidebarItem => ({ text, items: links.map(page) })

export default defineConfig({
  base,
  title: 'Markwon',
  description: 'Android markdown library based on commonmark specification that renders markdown as system-native Spannables (no WebView)',
  rewrites,
  lastUpdated: true,
  head: [
    ['link', { rel: 'apple-touch-icon', sizes: '180x180', href: `${base}apple-touch-icon.png?v=1` }],
    ['link', { rel: 'icon', type: 'image/png', sizes: '16x16', href: `${base}favicon-16x16.png?v=1` }],
    ['link', { rel: 'icon', href: `${base}favicon.ico?v=1` }],
    ['link', { rel: 'icon', type: 'image/png', sizes: '32x32', href: `${base}favicon-32x32.png?v=1` }],
    ['link', { rel: 'manifest', href: `${base}manifest.json?v=1` }],
    ['meta', { name: 'keywords', content: 'android,markdown,library,spannable,markwon,commonmark' }],
  ],
  markdown: {
    // Gradle scripts highlighted as Groovy; other unknown languages (proguard) show as plain text
    languageAlias: {
      gradle: 'groovy',
    },
  },
  themeConfig: {
    nav: [
      { text: 'Install', link: '/docs/v4/install' },
      {
        text: 'API Version',
        items: [
          { text: 'Latest', items: [{ text: '4.x.x', link: '/' }] },
          {
            text: 'Legacy',
            items: [
              { text: '3.x.x', link: '/docs/v3/install' },
              { text: '2.x.x', link: '/docs/v2/' },
            ],
          },
        ],
      },
      { text: 'Changelog', link: 'https://github.com/noties/Markwon/blob/master/CHANGELOG.md' },
    ],
    socialLinks: [{ icon: 'github', link: 'https://github.com/noties/Markwon' }],
    search: { provider: 'local' },
    outline: [2, 3],
    sidebar: {
      '/docs/v2/': [
        '/docs/v2/getting-started.md',
        '/docs/v2/install.md',
        '/docs/v2/configure.md',
        '/docs/v2/theme.md',
        '/docs/v2/factory.md',
        '/docs/v2/image-loader.md',
        '/docs/v2/syntax-highlight.md',
        '/docs/v2/html.md',
        '/docs/v2/view.md',
      ].map(page),
      '/docs/v3/': [
        page('/docs/v3/install.md'),
        group('Core', [
          '/docs/v3/core/getting-started.md',
          '/docs/v3/core/plugins.md',
          '/docs/v3/core/theme.md',
          '/docs/v3/core/images.md',
          '/docs/v3/core/configuration.md',
          '/docs/v3/core/visitor.md',
          '/docs/v3/core/spans-factory.md',
          '/docs/v3/core/html-renderer.md',
          '/docs/v3/core/core-plugin.md',
          '/docs/v3/core/movement-method-plugin.md',
          '/docs/v3/core/render-props.md',
        ]),
        ...[
          '/docs/v3/ext-latex/',
          '/docs/v3/ext-strikethrough/',
          '/docs/v3/ext-tables/',
          '/docs/v3/ext-tasklist/',
          '/docs/v3/html/',
          '/docs/v3/image/gif.md',
          '/docs/v3/image/okhttp.md',
          '/docs/v3/image/svg.md',
          '/docs/v3/recycler/',
          '/docs/v3/recycler-table/',
          '/docs/v3/syntax-highlight/',
          '/docs/v3/migration-2-3.md',
        ].map(page),
      ],
      '/': [
        page(''),
        group('Core', [
          '/docs/v4/core/getting-started.md',
          '/docs/v4/core/plugins.md',
          '/docs/v4/core/registry.md',
          '/docs/v4/core/theme.md',
          '/docs/v4/core/configuration.md',
          '/docs/v4/core/visitor.md',
          '/docs/v4/core/spans-factory.md',
          '/docs/v4/core/core-plugin.md',
          '/docs/v4/core/movement-method-plugin.md',
          '/docs/v4/core/render-props.md',
          '/docs/v4/core/text-setter.md',
        ]),
        ...[
          '/docs/v4/editor/',
          '/docs/v4/ext-latex/',
          '/docs/v4/ext-strikethrough/',
          '/docs/v4/ext-tables/',
          '/docs/v4/ext-tasklist/',
          '/docs/v4/html/',
          '/docs/v4/image/',
          '/docs/v4/image-coil/',
          '/docs/v4/image-glide/',
          '/docs/v4/image-picasso/',
          '/docs/v4/inline-parser/',
          '/docs/v4/linkify/',
          '/docs/v4/recycler/',
          '/docs/v4/recycler-table/',
          '/docs/v4/simple-ext/',
          '/docs/v4/syntax-highlight/',
          '/docs/v4/recipes.md',
        ].map(page),
      ],
    },
  },
})
