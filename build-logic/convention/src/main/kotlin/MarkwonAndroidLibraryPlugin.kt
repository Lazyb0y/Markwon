import com.android.build.api.dsl.LibraryExtension
import org.gradle.api.JavaVersion
import org.gradle.api.Plugin
import org.gradle.api.Project
import org.gradle.api.artifacts.VersionCatalogsExtension
import org.gradle.api.tasks.testing.Test
import org.gradle.api.tasks.testing.logging.TestExceptionFormat
import org.gradle.api.tasks.testing.logging.TestLogEvent
import org.gradle.kotlin.dsl.configure
import org.gradle.kotlin.dsl.getByType
import org.gradle.kotlin.dsl.withType

/**
 * The setup every Markwon library shares. Each library sets its own namespace and dependencies.
 */
class MarkwonAndroidLibraryPlugin : Plugin<Project> {

    override fun apply(target: Project) = with(target) {
        pluginManager.apply("com.android.library")

        val libs = extensions.getByType<VersionCatalogsExtension>().named("libs")
        fun version(name: String) = libs.findVersion(name).get().requiredVersion.toInt()

        extensions.configure<LibraryExtension> {
            compileSdk = version("compileSdk")

            defaultConfig {
                minSdk = version("minSdk")

                // written into the AAR, and checked by the build of each app that uses it
                aarMetadata {
                    minCompileSdk = version("minCompileSdk")
                }
            }

            // libraries have no targetSdk of their own, so lint checks them against the sample's
            lint {
                targetSdk = version("targetSdk")
            }

            // Java 11 bytecode, AGP's default; apps' D8 desugars it for older Android versions
            compileOptions {
                sourceCompatibility = JavaVersion.VERSION_11
                targetCompatibility = JavaVersion.VERSION_11
            }
        }

        // the public API in api/<module>.api, checked by apiCheck
        configureApiCheck(libs.findLibrary("kotlin-abiTools").get())

        // maven-publish for the modules that have a POM_ARTIFACT_ID
        configurePublishing()

        // every test's result in the build output, for CI logs
        tasks.withType<Test>().configureEach {
            testLogging {
                events(TestLogEvent.PASSED, TestLogEvent.SKIPPED, TestLogEvent.FAILED)
                exceptionFormat = TestExceptionFormat.SHORT
                showStandardStreams = true
            }
        }
    }
}
