# Contributing

Markwon is open source under the [Apache License 2.0](LICENSE), and contributions are welcome. By contributing, you agree that your contribution is licensed under the same license, as its section 5 describes.

## Before you start

- Report bugs and suggest features with the issue forms, under **Issues** > **New issue**. Search the existing issues first.
- Report security problems privately, as [SECURITY.md](SECURITY.md) describes, never in issues.
- For anything bigger than a small fix, open or comment on an issue and agree on the approach before you start. That matters most for new public API, new modules, new dependencies and changes to how Markdown renders.

## Building

You need JDK 17 or newer and the Android SDK with platform 36. Run what CI runs before you open a pull request:

```
./gradlew assembleDebug testDebugUnitTest lintDebug apiCheck
```

`apiCheck` compares each library's public API with its `api/<module>.api` file.

## Making a change

1. Branch from an up-to-date `main`, named `<type>/<topic>`, for example `fix/table-crash`. Maintainers may collect their own work on a `dev` branch instead, with one draft pull request into `main`.
2. Keep each commit to one logical change that leaves the project building. Pull requests are merged with "Rebase and merge", so every commit lands on `main` as it is.
3. Write commit messages in the [Conventional Commits](https://www.conventionalcommits.org/) style, with the module as the scope (without `markwon-`, or `sample` for the sample app), and reference the issue, for example `fix(ext-tables): clamp the cell width (#42)`.
4. Add or update tests for what you change.
5. For public API:
   - keep existing API working, and deprecate it before removing it;
   - mark new API with `@since $SNAPSHOT;` in its documentation comment;
   - run `./gradlew apiDump` and commit the changed `api/<module>.api` files, so reviewers see the API change;
   - add an entry to `CHANGELOG.md` under Added, Changed, Fixed, Deprecated or Removed.
6. Open the pull request into `main` with the template. The Build check must pass, and the branch must be up to date with `main`.

`main` is protected: it accepts changes only through pull requests, and it can't be force-pushed or deleted.

## Guidelines

- Markwon is used by many apps, so the libraries stay generic. Rendering for existing users stays the same unless a change was agreed first; new styling goes behind theme or plugin options. Nothing specific to one app belongs in the libraries.
- Discuss new dependencies first. Each one is a cost for every app that uses Markwon, and its license must allow use in apps under any license, including proprietary ones.
- Don't copy code from other projects without checking that its license allows it and keeping its notices.
- Never commit signing keys, keystore passwords or other secrets.
- Match the formatting in `.editorconfig`.
