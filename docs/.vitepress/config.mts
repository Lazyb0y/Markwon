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

// The 4.x and 5.x pages, which have the same layout, after each version's first page
const modulePages = (version: string): DefaultTheme.SidebarItem[] => [
  group('Core', [
    'getting-started.md',
    'plugins.md',
    'registry.md',
    'theme.md',
    'configuration.md',
    'visitor.md',
    'spans-factory.md',
    'core-plugin.md',
    'movement-method-plugin.md',
    'render-props.md',
    'text-setter.md',
  ].map((name) => `/docs/${version}/core/${name}`)),
  ...[
    'editor/',
    'ext-latex/',
    'ext-strikethrough/',
    'ext-tables/',
    'ext-tasklist/',
    'html/',
    'image/',
    'image-coil/',
    'image-glide/',
    'image-picasso/',
    'inline-parser/',
    'linkify/',
    'recycler/',
    'recycler-table/',
    'simple-ext/',
    'syntax-highlight/',
    'recipes.md',
  ].map((name) => page(`/docs/${version}/${name}`)),
]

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
      { text: 'Install', link: '/docs/v5/install' },
      {
        text: 'API Version',
        items: [
          // once 5.0.0 is released: 5.x.x is Latest, and 4.x.x joins Legacy
          { text: 'In development', items: [{ text: '5.x.x', link: '/' }] },
          { text: 'Released', items: [{ text: '4.x.x', link: '/docs/v4/install' }] },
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
      '/docs/v4/': [page('/docs/v4/install.md'), ...modulePages('v4')],
      '/': [page(''), page('/docs/v5/migration-4-5.md'), ...modulePages('v5')],
    },
  },
})
