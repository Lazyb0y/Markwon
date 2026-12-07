import { h } from 'vue'
import DefaultTheme from 'vitepress/theme'
import { withBase } from 'vitepress'
import type { Theme } from 'vitepress'

import ArtifactPicker from './components/ArtifactPicker.vue'
import ArtifactPicker4 from './components/ArtifactPicker4.vue'
import AwesomeSection from './components/AwesomeSection.vue'
import CommonmarkSandbox from './components/CommonmarkSandbox.vue'
import DevelopmentNotice from './components/DevelopmentNotice.vue'
import GithubIssue from './components/GithubIssue.vue'
import LegacyWarning from './components/LegacyWarning.vue'
import Link from './components/Link.vue'
import MavenBadge from './components/MavenBadge.vue'
import MavenBadge2xx from './components/MavenBadge2xx.vue'
import MavenBadge4 from './components/MavenBadge4.vue'
import MavenBadges2xx from './components/MavenBadges2xx.vue'
import OutboundLink from './components/OutboundLink.vue'
import ThemeProperty from './components/ThemeProperty.vue'

import './custom.css'

export default {
  extends: DefaultTheme,
  // the 5.x pages say that 5.0.0 is in development
  Layout: () => h(DefaultTheme.Layout, null, { 'doc-before': () => h(DevelopmentNotice) }),
  enhanceApp({ app }) {
    // the pages use these components without importing them, as VuePress registered them
    app.component('ArtifactPicker', ArtifactPicker)
    app.component('ArtifactPicker4', ArtifactPicker4)
    app.component('AwesomeSection', AwesomeSection)
    app.component('CommonmarkSandbox', CommonmarkSandbox)
    app.component('GithubIssue', GithubIssue)
    app.component('LegacyWarning', LegacyWarning)
    app.component('Link', Link)
    app.component('MavenBadge', MavenBadge)
    app.component('MavenBadge2xx', MavenBadge2xx)
    app.component('MavenBadge4', MavenBadge4)
    app.component('MavenBadges2xx', MavenBadges2xx)
    app.component('OutboundLink', OutboundLink)
    app.component('ThemeProperty', ThemeProperty)

    // the pages and components prefix public files with $withBase, as in VuePress
    app.config.globalProperties.$withBase = withBase
  }
} satisfies Theme
