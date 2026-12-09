# Release checklist
- [ ] CHANGELOG.md has proper version for released changes
- [ ] Code occurrences of `@since $SNAPSHOT;` are replaced with proper version (`@deprecated` also)
- [ ] `gradle.properties` has proper version (NOT SNAPSHOT)
- [ ] documentation web site is published (if has changes)


# Release management

Development happens on `main`. CI builds and tests every push and pull request; releases are
made by hand. Tests must pass before releasing (locally or in CI).

## Libraries

Each library is published from its release build as `GROUP:POM_ARTIFACT_ID:VERSION_NAME`, with
its sources, javadoc and the POM details from `gradle.properties`. A `-SNAPSHOT` version publishes
a snapshot.

```
# to the local Maven repository, to try a build in an app
./gradlew publishToMavenLocal

# to a Maven repository
./gradlew publish
```

`publish` uploads to the repository at `MARKWON_MAVEN_URL`, with `MARKWON_MAVEN_USERNAME` and
`MARKWON_MAVEN_PASSWORD`; without `MARKWON_MAVEN_URL` it publishes nowhere. Gradle refuses a
plain `http://` repository unless `MARKWON_MAVEN_ALLOW_INSECURE_PROTOCOL` is `true`. With
`MARKWON_SIGNING_KEY` (an ASCII-armored PGP private key) and `MARKWON_SIGNING_PASSWORD`, the
publications are signed, as Maven Central requires. Set these as Gradle properties in
`~/.gradle/gradle.properties` or as `ORG_GRADLE_PROJECT_<name>` environment variables, never in
the repository.

## Sample app

The **Sample release** workflow, started by hand from the Actions tab, builds the sample app,
signs it and attaches it as `markwon-sample.apk` to a pre-release tagged `sample-<commit>`. The
app's update check looks for the newest such release. Running it again for the same commit
replaces the APK.

It signs with a key from four repository secrets (Settings > Secrets and variables > Actions):

| Secret | Value |
|---|---|
| `SAMPLE_KEYSTORE_BASE64` | the keystore file, base64-encoded |
| `SAMPLE_KEYSTORE_PASSWORD` | the keystore's password |
| `SAMPLE_KEY_ALIAS` | the key's alias |
| `SAMPLE_KEY_PASSWORD` | the key's password; for a PKCS12 keystore, the keystore's password |

To create a key and encode it:

```
keytool -genkeypair -keystore sample.jks -alias sample -keyalg RSA -keysize 4096 -validity 10000
base64 -w0 sample.jks > sample.jks.base64
```

Keep the keystore and its password outside the repository, and keep a backup: a release signed
with another key can't update an installed sample. Locally, the same Gradle properties sign the
sample, with
`MARKWON_KEYSTORE_FILE` pointing at the keystore (`app-sample/keystore.jks` when it isn't set).

## `@since` annotation

All code changes should have a documentation comment with version of the library specified.
For changes before _stable_ release (snapshots) a special `$SNAPSHOT;` version can be used
(useful when the next version name of the library is still not known).

```java
/**
 * @since $SNAPSHOT;
 */

// @since $SNAPSHOT;
```

These changes must also be placed in according section of the `CHANGELOG.md` file:
* `Added`
* `Changed`
* `Fixed`
* `Deprecated`
* `Removed`

Stable release must replace all `$SNAPSHOT;` occurrences with proper library version name.

## Documentation

The documentation site in `docs/` is built for pull requests and published to GitHub Pages from
`main` by the Docs workflow, once Pages uses GitHub Actions as its source.