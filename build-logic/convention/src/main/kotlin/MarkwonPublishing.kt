import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.Project
import org.gradle.api.publish.PublishingExtension
import org.gradle.api.publish.maven.MavenPublication
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.create
import org.gradle.kotlin.dsl.getByType
import org.gradle.plugins.signing.SigningExtension

/**
 * Publishes a library's release build, with its sources and javadoc, as
 * `GROUP:POM_ARTIFACT_ID:VERSION_NAME`, with the POM details from gradle.properties. Modules
 * without a `POM_ARTIFACT_ID` are not published.
 *
 * - `./gradlew publishToMavenLocal` publishes to the local Maven repository.
 * - `./gradlew publish` also publishes to the repository at `MARKWON_MAVEN_URL`, with
 *   `MARKWON_MAVEN_USERNAME` and `MARKWON_MAVEN_PASSWORD`, when that URL is set. A plain
 *   `http://` URL also needs `MARKWON_MAVEN_ALLOW_INSECURE_PROTOCOL=true`.
 * - With `MARKWON_SIGNING_KEY` (an ASCII-armored PGP key) and `MARKWON_SIGNING_PASSWORD`, the
 *   publications are signed, as Maven Central requires.
 *
 * Each value is a Gradle property, so it can come from `~/.gradle/gradle.properties` or from an
 * `ORG_GRADLE_PROJECT_<name>` environment variable, never from the repository.
 */
internal fun Project.configurePublishing() {
    val artifactId = findProperty("POM_ARTIFACT_ID")?.toString() ?: return

    pluginManager.apply("maven-publish")
    pluginManager.apply("signing")

    extensions.configure<LibraryExtension> {
        publishing {
            singleVariant("release") {
                withSourcesJar()
                withJavadocJar()
            }
        }
    }

    fun property(name: String): String = findProperty(name)?.toString()
        ?: error("$path needs the $name property in gradle.properties")

    extensions.configure<PublishingExtension> {
        repositories {
            val url = providers.gradleProperty("MARKWON_MAVEN_URL").orNull
            if (url != null) {
                maven {
                    name = "markwon"
                    setUrl(url)
                    // Gradle refuses http:// unless the repository opts in
                    isAllowInsecureProtocol = providers
                        .gradleProperty("MARKWON_MAVEN_ALLOW_INSECURE_PROTOCOL").orNull.toBoolean()
                    // a repository without credentials, such as a folder, needs none
                    val username = providers.gradleProperty("MARKWON_MAVEN_USERNAME").orNull
                    if (username != null) {
                        credentials {
                            this.username = username
                            password = providers.gradleProperty("MARKWON_MAVEN_PASSWORD").orNull
                        }
                    }
                }
            }
        }
    }

    // AGP creates the release component once the project is evaluated
    afterEvaluate {
        extensions.configure<PublishingExtension> {
            publications {
                create<MavenPublication>("release") {
                    from(components.getByName("release"))
                    groupId = property("GROUP")
                    this.artifactId = artifactId
                    version = property("VERSION_NAME")

                    pom {
                        name.set(property("POM_NAME"))
                        description.set(property("POM_DESCRIPTION"))
                        url.set(property("POM_URL"))
                        licenses {
                            license {
                                name.set(property("POM_LICENCE_NAME"))
                                url.set(property("POM_LICENCE_URL"))
                                distribution.set(property("POM_LICENCE_DIST"))
                            }
                        }
                        developers {
                            developer {
                                id.set(property("POM_DEVELOPER_ID"))
                                name.set(property("POM_DEVELOPER_NAME"))
                            }
                        }
                        scm {
                            url.set(property("POM_SCM_URL"))
                            connection.set(property("POM_SCM_CONNECTION"))
                            developerConnection.set(property("POM_SCM_DEV_CONNECTION"))
                        }
                    }
                }
            }
        }

        val signingKey = providers.gradleProperty("MARKWON_SIGNING_KEY").orNull
        if (signingKey != null) {
            extensions.configure<SigningExtension> {
                useInMemoryPgpKeys(signingKey, providers.gradleProperty("MARKWON_SIGNING_PASSWORD").orNull)
                sign(extensions.getByType<PublishingExtension>().publications)
            }
        }
    }
}
