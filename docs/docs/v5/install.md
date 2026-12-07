---
prev: false
next: /docs/v5/core/getting-started.md
---

# Installation

<table>
    <tbody>
        <tr>
            <td><img alt="stable" src="https://img.shields.io/maven-central/v/io.noties.markwon/core.svg?label=stable"></td>
            <td><a href="https://github.com/noties/Markwon/blob/master/CHANGELOG.md">changelog<OutboundLink/></a></td>
        </tr>
    </tbody>
</table>

<ArtifactPicker4 />

:::tip Info
All artifacts share the same version number.
:::

## Requirements

- Android 7.0 (API 24) or later: `minSdk` 24.
- The libraries are compiled to Java 11 bytecode, which the Android build tools desugar for every
  supported Android version.
- `core` depends on commonmark-java 0.33 (`org.commonmark:commonmark`), which comes with it.
  Extensions that you add to commonmark-java's parser yourself must be for the same version.
- `image-coil` is written in Kotlin; Coil 3, which it uses, brings `kotlin-stdlib` with it.

## Trying 5.0.0

5.0.0 isn't published to a Maven repository yet. To try it, build it from the source and publish
it to your local Maven repository:

```
./gradlew publishToMavenLocal
```

Then add `mavenLocal()` to your project's repositories and use the version `5.0.0-SNAPSHOT`:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
        mavenLocal()
    }
}
```

