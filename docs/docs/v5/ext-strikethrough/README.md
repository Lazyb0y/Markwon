# Strikethrough extension

<MavenBadge4 :artifact="'ext-strikethrough'" />

This module adds `strikethrough` functionality to `Markwon` via `StrikethroughPlugin`. Text
between two tildes (`~~text~~`) is struck through; since <Badge text="5.0.0" />, with
commonmark-java 0.33, one tilde on each side (`~text~`) works too.

```java
final Markwon markwon = Markwon.builder(context)
    .usePlugin(StrikethroughPlugin.create())
    .build();
```

`StrikethroughPlugin.create(true)` <Badge text="5.0.0" /> takes two tildes only, as 4.x did, so a
single tilde in text, as in `5~10 minutes`, stays as it is:

```java
final Markwon markwon = Markwon.builder(context)
    .usePlugin(StrikethroughPlugin.create(true))
    .build();
```

This plugin registers `SpanFactory` for `Strikethrough` node, so it's possible to customize Strikethrough Span that is used in rendering:

```java
final Markwon markwon = Markwon.builder(context)
        .usePlugin(StrikethroughPlugin.create())
        .usePlugin(new AbstractMarkwonPlugin() {
            @Override
            public void configureSpansFactory(@NonNull MarkwonSpansFactory.Builder builder) {
                builder.setFactory(Strikethrough.class, new SpanFactory() {
                    @Override
                    public Object getSpans(@NonNull MarkwonConfiguration configuration, @NonNull RenderProps props) {
                        // will use Underline span instead of Strikethrough
                        return new UnderlineSpan();
                    }
                });
            }
        })
        .build();
```
