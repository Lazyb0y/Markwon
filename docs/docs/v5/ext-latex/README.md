# LaTeX extension

<MavenBadge4 :artifact="'ext-latex'" />

This is an extension that will help you display LaTeX content in your markdown.
Since <Badge text="4.3.0" /> supports both blocks and inlines markdown structures (blocks only before `4.3.0`).

## Blocks
Start a line with 2 (or more) `$` symbols followed by a new line:
```markdown
$$
\\text{A long division \\longdiv{12345}{13}
$$
```
LaTeX block content will be considered ended when a starting sequence of `$` is found on
a new line. If block was started with `$$$` it must be ended with `$$$` symbols.

## Inline
Exactly `$$` before and after _inline_ LaTeX content:
```markdown
$$\\text{A long division \\longdiv{12345}{13}$$
```

:::warning
By default inline nodes are disabled and must be enabled explicitly:
```java
final Markwon markwon = Markwon.builder(this)
        // required plugin to support inline parsing
        .usePlugin(MarkwonInlineParserPlugin.create())
        .usePlugin(JLatexMathPlugin.create(textView.getTextSize(), new JLatexMathPlugin.BuilderConfigure() {
            @Override
            public void configureBuilder(@NonNull JLatexMathPlugin.Builder builder) {
                // ENABLE inlines
                builder.inlinesEnabled(true);
            }
        }))
        .build();
```
Please note that usage of inline nodes **require** [MarkwonInlineParserPlugin](../inline-parser/)
:::

### Single dollar signs <Badge text="5.0.0" />
An inline formula can also be between single dollar signs, as in Pandoc, once this is enabled:
```java
builder.inlinesEnabled(true);
builder.inlinesWithSingleDollar(true);
```
```markdown
The area is $\pi r^2$.
```

So that prices stay text, the opening dollar sign must have a non-space character after it,
and the formula ends at the next dollar sign, which must have a non-space character before it
and no digit after it. Otherwise there is no formula. `It costs $5 and $10` is text, and so is
an escaped dollar sign, `\$`. `$$` keeps working as before.

### LaTeX's own delimiters <Badge text="5.0.0" />
Formulas can also be written as in LaTeX, as many chat models write them, once this is enabled:
```java
builder.inlinesEnabled(true);
builder.backslashDelimiters(true);
```
```markdown
The area is \(\pi r^2\), and

\[
E = mc^2
\]
```

`\( … \)` is an inline formula. `\[ … \]` is a block when `\[` and `\]` are each on a line of
their own, or when the formula is a whole line, as `\[ E = mc^2 \]`; elsewhere in a line it is
an inline formula. Inline formulas need inlines enabled, and blocks need blocks enabled.

Without this option, `\(` and `\[` are Markdown escapes, so `\[note\]` shows as `[note]`. With
it, that is a formula, which is why it's off by default. A `\(` or `\[` with no closing one after
it is still an escape.

This extension uses [jlatexmath-android](https://github.com/noties/jlatexmath-android) artifact to create LaTeX drawable. 

## Config

```java
// create default instance of plugin and use specified text size for both blocks and inlines
JLatexMathPlugin.create(textView.getTextSize());

// create default instance of plugin and use specified text sizes
JLatexMathPlugin.create(inlineTextSize, blockTextSize);

JLatexMathPlugin.create(textView.getTextSize(), new JLatexMathPlugin.BuilderConfigure() {
    @Override
    public void configureBuilder(@NonNull JLatexMathPlugin.Builder builder) {
        // enable inlines (require `MarkwonInlineParserPlugin`), by default `false`
        builder.inlinesEnabled(true);

        // inline formulas between single dollar signs too, as `$x$`, by default `false`
        builder.inlinesWithSingleDollar(true);

        // formulas between `\(` and `\)`, and `\[` and `\]`, too, by default `false`
        builder.backslashDelimiters(true);
        
        // use pre-4.3.0 LaTeX block parsing (by default `false`)
        builder.blocksLegacy(true);
        
        // by default true
        builder.blocksEnabled(true);
        
        // @since 4.3.0
        builder.errorHandler(new JLatexMathPlugin.ErrorHandler() {
            @Nullable
            @Override
            public Drawable handleError(@NonNull String latex, @NonNull Throwable error) {
                // Receive error and optionally return drawable to be displayed instead
                return null;
            }
        });
        
        // executor on which parsing of LaTeX is done (by default `Executors.newCachedThreadPool()`)
        builder.executorService(Executors.newCachedThreadPool());
    }
});
```

## Theme

```java
JLatexMathPlugin.create(textView.getTextSize(), new JLatexMathPlugin.BuilderConfigure() {
    @Override
    public void configureBuilder(@NonNull JLatexMathPlugin.Builder builder) {

        // background provider for both inlines and blocks
        //  or more specific: `inlineBackgroundProvider` & `blockBackgroundProvider`
        builder.theme().backgroundProvider(new JLatexMathTheme.BackgroundProvider() {
            @NonNull
            @Override
            public Drawable provide() {
                return new ColorDrawable(0xFFff0000);
            }
        });

        // should block fit the whole canvas width, by default true
        builder.theme().blockFitCanvas(true);

        // horizontal alignment for block, by default ALIGN_CENTER 
        builder.theme().blockHorizontalAlignment(JLatexMathDrawable.ALIGN_CENTER);

        // padding for both inlines and blocks
        builder.theme().padding(JLatexMathTheme.Padding.all(8));
        
        // padding for inlines
        builder.theme().inlinePadding(JLatexMathTheme.Padding.symmetric(16, 8));
        
        // padding for blocks
        builder.theme().blockPadding(new JLatexMathTheme.Padding(0, 1, 2, 3));
        
        // text color of LaTeX content for both inlines and blocks
        //  or more specific: `inlineTextColor` & `blockTextColor`
        builder.theme().textColor(Color.RED);
    }
});
```

## Minified apps

The LaTeX library finds its commands and environments by name, by reflection. Starting with
<Badge text="5.0.0" /> this module brings the rules that keep them in a minified app, so formulas
that use them, as matrices, render without rules of your own.

:::tip
Sometimes it is enough to use rendered to an image LaTeX formula and 
inline it directly in your markdown document. For this markdown references can be useful. For example:
```markdown
<!-- your mardown -->
![markdown-reference] of a solution...

<!-- then reference prerendered and converted to base64 SVG/PNG/GIF/etc -->
[markdown-reference]: data:image/svg+xml;base64,base64encodeddata==
```
For this to work an image loader that supports data uri and base64 must be used. Default `Markwon` [image-loader](../image/) supports it out of box (including SVG support)
:::