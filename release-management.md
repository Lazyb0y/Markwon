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
`MARKWON_MAVEN_PASSWORD`; without `MARKWON_MAVEN_URL` it publishes nowhere. With
`MARKWON_SIGNING_KEY` (an ASCII-armored PGP private key) and `MARKWON_SIGNING_PASSWORD`, the
publications are signed, as Maven Central requires. Set these as Gradle properties in
`~/.gradle/gradle.properties` or as `ORG_GRADLE_PROJECT_<name>` environment variables, never in
the repository.

## Sample app

```
./app-sample/deploy.sh
```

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

If there are updates to documentation web site these should be published