# Inline Parser <Badge text="4.2.0" />

**Experimental** commonmark-java inline parser that allows customizing 
core features and/or extend with own. 

:::tip
Since <Badge text="4.3.0" /> there is also `MarkwonInlineParserPlugin` which can be used 
to allow other plugins to customize inline parser
```java
final Markwon markwon = Markwon.builder(this)
        .usePlugin(MarkwonInlineParserPlugin.create())
        .build();
```
:::

Since <Badge text="5.0.0" /> the parser is based on the inline parser of commonmark-java 0.33 and
follows CommonMark spec 0.31.2. It also uses what is registered with commonmark-java's
`Parser.Builder`: custom inline content parsers, which are tried before the inline processors
below, delimiter processors, link processors and link markers, and the `maxInlineNesting` limit.
To move a 4.x inline processor to 5.0.0, see [Changes in 5.0.0](#changes-in-5-0-0).

Usage of _internal_ classes:
```java
import org.commonmark.internal.inline.AsteriskDelimiterProcessor;
import org.commonmark.internal.inline.AutolinkInlineParser;
import org.commonmark.internal.inline.BackslashInlineParser;
import org.commonmark.internal.inline.BackticksInlineParser;
import org.commonmark.internal.inline.EntityInlineParser;
import org.commonmark.internal.inline.HtmlInlineParser;
import org.commonmark.internal.inline.LinkResultImpl;
import org.commonmark.internal.inline.ParsedInlineImpl;
import org.commonmark.internal.inline.UnderscoreDelimiterProcessor;
import org.commonmark.internal.util.Escaping;
import org.commonmark.internal.util.LinkScanner;
```

These classes can change in any commonmark-java release, so use this module with the
commonmark-java version that Markwon depends on.

---

```java
// all default (like current commonmark-java InlineParserImpl) 
final InlineParserFactory factory = MarkwonInlineParser.factoryBuilder()
        .build();
```

```java
// disable images (current markdown images will be considered as links):
final InlineParserFactory factory = MarkwonInlineParser.factoryBuilder()
        .excludeInlineProcessor(BangInlineProcessor.class)
        .build();
```

```java
// disable core delimiter processors for `*`|`_` and `**`|`__`
final InlineParserFactory factory = MarkwonInlineParser.factoryBuilder()
        .excludeDelimiterProcessor(AsteriskDelimiterProcessor.class)
        .excludeDelimiterProcessor(UnderscoreDelimiterProcessor.class)
        .build();
```

```java
// disable _all_ markdown inlines except for links (open and close bracket handling `[` & `]`)
final InlineParserFactory inlineParserFactory = MarkwonInlineParser.factoryBuilderNoDefaults()
        // note that there is no `includeDefaults` method call
        .referencesEnabled(true)
        .addInlineProcessor(new OpenBracketInlineProcessor())
        .addInlineProcessor(new CloseBracketInlineProcessor())
        .build();
```

To use custom InlineParser:
```java
final Markwon markwon = Markwon.builder(this)
        .usePlugin(new AbstractMarkwonPlugin() {
            @Override
            public void configureParser(@NonNull Parser.Builder builder) {
                builder.inlineParserFactory(inlineParserFactory);
            }
        })
        .build();
```

---

The list of available inline processors:

* `AutolinkInlineProcessor` (`<` =&gt; `<me@mydoma.in>`)
* `BackslashInlineProcessor` (`\\`)
* `BackticksInlineProcessor` (<code>&#96;</code> =&gt; <code>&#96;code&#96;</code>)
* `BangInlineProcessor` (`!` =&gt; `![alt](#src)`)
* `CloseBracketInlineProcessor` (`]` =&gt; `[link](#href)`, `![alt](#src)`)
* `EntityInlineProcessor` (`&` =&gt; `&amp;`)
* `HtmlInlineProcessor` (`<` =&gt; `<html></html>`)
* `NewLineInlineProcessor` (`\n`)
* `OpenBracketInlineProcessor` (`[` =&gt; `[link](#href)`)

Since <Badge text="5.0.0" /> the parser itself handles links, images and line breaks:
`BangInlineProcessor`, `CloseBracketInlineProcessor`, `NewLineInlineProcessor` and
`OpenBracketInlineProcessor` only turn that syntax on, and their `parse` methods are not called.
To change how links are created, register a `LinkProcessor` with `Parser.Builder`.

## Custom inline processor

An inline processor is tried when the parser reaches its `specialCharacter()`. It returns a node,
or `null` to leave the text as it is. Override `parse()` to work with the `input` as a `String`
and the `index` into it, which starts at the special character:

```java
class IssueInlineProcessor extends InlineProcessor {

    // `match` finds the pattern anywhere after the index, `^` keeps it at the index
    private static final Pattern RE = Pattern.compile("^#\\d+");

    @Override
    public char specialCharacter() {
        return '#';
    }

    @Override
    protected Node parse() {
        // moves the index past the match
        final String issue = match(RE);
        if (issue == null) {
            return null;
        }
        final Link link = new Link("https://github.com/noties/Markwon/issues/" + issue.substring(1), null);
        link.appendChild(text(issue));
        return link;
    }
}
```

Since <Badge text="5.0.0" /> a processor can override `parse(MarkwonInlineParserContext)` instead,
and use the parser's `Scanner` from `context.scanner()`. It starts at the special character, and
the parser continues from where the processor leaves it:

```java
class UserInlineProcessor extends InlineProcessor {

    @Override
    public char specialCharacter() {
        return '@';
    }

    @Nullable
    @Override
    public Node parse(@NonNull MarkwonInlineParserContext context) {
        final Scanner scanner = context.scanner();
        // skip `@`
        scanner.next();
        final Position start = scanner.position();
        if (scanner.match(c -> Character.isLetterOrDigit(c) || c == '-') == 0) {
            return null;
        }
        final String user = scanner.getSource(start, scanner.position()).getContent();
        final Link link = new Link("https://github.com/" + user, null);
        link.appendChild(context.text("@" + user));
        return link;
    }
}
```

```java
final InlineParserFactory inlineParserFactory = MarkwonInlineParser.factoryBuilder()
        .addInlineProcessor(new IssueInlineProcessor())
        .addInlineProcessor(new UserInlineProcessor())
        .build();
```

A custom delimiter processor, added with `addDelimiterProcessor`, implements commonmark-java's
`DelimiterProcessor`. Its `process(DelimiterRun openingRun, DelimiterRun closingRun)` gets the
opening and closing `Text` nodes from `openingRun.getOpener()` and `closingRun.getCloser()`, and
returns how many delimiters it used, or `0` to leave them as text. The text between them can be
several `Text` nodes, since the parser merges adjacent text only at the end.

## Changes in 5.0.0

Inline processors written for 4.x keep working unless they use one of these methods, which
exposed commonmark-java's internal `Bracket` and `Delimiter` classes and are removed from
`InlineProcessor` and `MarkwonInlineParserContext`:

* `lastBracket()`, `addBracket(Bracket)` and `removeLastBracket()`
* `lastDelimiter()` and `processDelimiters(Delimiter)`
* `parseLinkDestination()`, `parseLinkTitle()` and `parseLinkLabel()`

Also:

* `InlineProcessor.parse()` is no longer abstract: override either `parse()` or
  `parse(MarkwonInlineParserContext)`
* `MarkwonInlineParserContext` extends commonmark-java's `InlineParserState`, which gives its
  `scanner()`
* custom delimiter processors implement `process(DelimiterRun, DelimiterRun)` instead of
  `getDelimiterUse` and `process(Text, Text, int)`
