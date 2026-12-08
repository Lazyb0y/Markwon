# Image Coil

<MavenBadge4 :artifact="'image-coil'" />

Image loading based on [Coil](https://github.com/coil-kt/coil/) library.

:::tip Coil 3
Since <Badge text="5.0.0" /> this module uses Coil 3 (`io.coil-kt.coil3`). It depends on
`coil-core`; your app adds the rest:
- a network artifact, to load images over the network, for example
  `io.coil-kt.coil3:coil-network-okhttp`;
- `io.coil-kt.coil3:coil`, to use `CoilImagesPlugin.create(Context)` with Coil's singleton
  image loader.

See the artifacts in [Coil's getting started](https://coil-kt.github.io/coil/getting_started/).
:::

There are 3 factory methods to obtain `CoilImagesPlugin`:

```kotlin
// Coil's singleton image loader, from the io.coil-kt.coil3:coil artifact
val coilPlugin: CoilImagesPlugin
  get() = CoilImagesPlugin.create(context)
```

```kotlin
val coilPlugin: CoilImagesPlugin
  get() = CoilImagesPlugin.create(context, imageLoader)

val imageLoader: ImageLoader
  get() = ImageLoader.Builder(context)
    .memoryCache { MemoryCache.Builder().maxSizePercent(context, 0.5).build() }
    .crossfade(true)
    .build()
```

```kotlin
val coilPlugin: CoilImagesPlugin
  get() {
    val loader = imageLoader
    return CoilImagesPlugin.create(
      object : CoilImagesPlugin.CoilStore {
        override fun load(drawable: AsyncDrawable): ImageRequest {
          return ImageRequest.Builder(context)
            .defaults(loader.defaults)
            .data(drawable.destination)
            .crossfade(true)
            .transformations(CircleCropTransformation())
            .build()
        }

        override fun cancel(disposable: Disposable) {
          disposable.dispose()
        }
      },
      loader
    )
  }
```

Finally, use as a regular plugin:

```kotlin
val markwon = Markwon.builder(context)
  .usePlugin(coilPlugin)
  .build()
```

:::tip Java
`CoilImagesPlugin` is written in Kotlin; from Java, call its `create` methods as static methods,
for example `CoilImagesPlugin.create(context)`.
:::
