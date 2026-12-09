# Migration 4.x.x → 5.x.x

Markwon <Badge text="5.0.0" /> moves to commonmark-java 0.33, Android 7.0 and the current major
versions of Coil and Glide. This page lists what an app may need to change when it updates from
4.6.2, and what renders differently.

## Requirements

* `minSdk` 24 (Android 7.0). 4.x supported API 16, and apps with a `minSdk` below 24 stay on 4.6.2.
* The libraries are compiled to Java 11 bytecode, which the Android build tools desugar for every
  supported Android version.

See [Installation](/docs/v5/install.md#requirements).

## commonmark-java 0.33

Markwon 4.x used commonmark-java 0.13 from the `com.atlassian.commonmark` group. 5.0.0 uses 0.33,
which is published as `org.commonmark`. The Java packages are still `org.commonmark`, so imports
stay the same, but commonmark-java artifacts that an app declares itself, such as extensions,
need the new group and version:

```kotlin
// 4.x
implementation("com.atlassian.commonmark:commonmark-ext-ins:0.13.0")
// 5.x
implementation("org.commonmark:commonmark-ext-ins:0.33.0")
```

Code written against commonmark-java's API may need changes:

* `OrderedList.getStartNumber()` and `getDelimiter()` are deprecated: use `getMarkerStartNumber()`
  and `getMarkerDelimiter()`. `BulletList.getBulletMarker()` is deprecated too: use `getMarker()`.
* In custom block parsers, `ParserState.getLine()` returns a `SourceLine`, and
  `BlockParser.addLine` takes one: `getContent()` gives the line's text.
* Custom delimiter processors implement `process(DelimiterRun, DelimiterRun)` instead of
  `getDelimiterUse` and `process(Text, Text, int)`. It returns the number of delimiters used, or
  `0` to leave them as text, and the `Text` nodes come from the runs:

```java
// 4.x
@Override
public int getDelimiterUse(DelimiterRun opener, DelimiterRun closer) {
    return opener.length() >= 1 && closer.length() >= 1 ? 1 : 0;
}

@Override
public void process(Text opener, Text closer, int delimiterUse) {
    // wrap the nodes between opener and closer
}
```

```java
// 5.x
@Override
public int process(DelimiterRun openingRun, DelimiterRun closingRun) {
    if (openingRun.length() < 1 || closingRun.length() < 1) {
        return 0;
    }
    final Text opener = openingRun.getOpener();
    final Text closer = closingRun.getCloser();
    // wrap the nodes between opener and closer
    return 1;
}
```

* The text between two delimiters can be several `Text` nodes, since the parser merges adjacent
  text only at the end. A processor that expects one `Text` node should go through all the nodes
  between `opener` and `closer`.
* Classes in `org.commonmark.internal` changed as well.

Markdown is parsed following CommonMark spec 0.31.2 (4.x: 0.29), so some edge cases render
differently.

## Inline parser

`inline-parser` is rebuilt on commonmark-java 0.33's inline parser. Inline processors that work
with `input`, `index` and `match` keep working, but the methods that exposed commonmark-java's
brackets and delimiters are removed, and the bracket, bang and new line processors only turn their
syntax on. See [Changes in 5.0.0](/docs/v5/inline-parser/#changes-in-5-0-0).

## Images

### Coil

`image-coil` uses Coil 3 instead of Coil 0.13:

* The module depends on `io.coil-kt.coil3:coil-core` instead of `io.coil-kt:coil-base`.
* `CoilImagesPlugin.create` and `CoilStore` take Coil 3's `coil3.ImageLoader`,
  `coil3.request.ImageRequest` and `coil3.request.Disposable`, instead of the `coil` package.
* Coil 3 loads network images only with a network artifact, such as
  `io.coil-kt.coil3:coil-network-okhttp`, which the app adds. `CoilImagesPlugin.create(Context)`
  uses Coil's singleton image loader, which needs `io.coil-kt.coil3:coil` too.
* The plugin is written in Kotlin. Java code calls the static `create` methods as before. They
  are final, so a subclass can't declare a static `create` method with the same parameters.

See [Coil](/docs/v5/image-coil/) for the examples.

### Glide

`image-glide` brings Glide 5 (4.6.2: Glide 4.11). Apps that use Glide's API themselves should
check it against Glide 5's release notes.

### OkHttp

`image` is compiled against OkHttp 5 and uses only calls that OkHttp 4 also has. OkHttp is still
an optional dependency that the app adds.

## Rendering

* Bullets are drawn a third of the line height wide; 4.x drew them half the line height wide.
  `MarkwonTheme.Builder#bulletWidth` sets the size: a value of half the line height or more gives
  the 4.x size, since a bullet is never wider than half the line height or half the block margin.
* With the strikethrough extension, text between single tildes (`~text~`) is struck through too.
  `StrikethroughPlugin.create(true)` takes two tildes only, as 4.x did.
* Table cells are centered vertically between the row's borders, and right-to-left tables start
  on the right. See [Tables](/docs/v5/ext-tables/#layout).
* An ordered list number that is wider than the block margin and wasn't measured before the text
  was set is drawn smaller. 4.x widened the margin while drawing, which pushed the item's text
  past the end of the line.

## Other changes

* `editor` ships edit handlers for strikethrough, inline code, code blocks, headings and block
  quotes in `io.noties.markwon.editor.handler`. Apps that copied a handler from the sample app can
  use the editor's own instead. See [Editor](/docs/v5/editor/).
* `syntax-highlight` no longer brings `org.jetbrains:annotations-java5` from Prism4j, whose classes
  clash with `org.jetbrains:annotations` in Kotlin apps. Apps that excluded it themselves no longer
  need to.
* Markdown in a `Toast` is shown without styling in apps that target API 30 or later, since
  Android draws text toasts itself. This comes from Android, not from Markwon.
