plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.android.legacyKapt)
    alias(libs.plugins.kotlin.parcelize)
}

val gitSha = providers.exec {
    commandLine("git", "rev-parse", "--short", "HEAD")
}.standardOutput.asText.map { it.trim() }

// The GitHub repository whose releases the app's update check reads, as owner/name: the one a
// GitHub workflow runs in, else the one the checkout was cloned from.
val releaseRepository = providers.environmentVariable("GITHUB_REPOSITORY").orElse(
    providers.exec {
        commandLine("git", "remote", "get-url", "origin")
        isIgnoreExitValue = true
    }.standardOutput.asText.map { url ->
        Regex("""github\.com[:/]([^/]+/[^/]+?)(\.git)?/?$""").find(url.trim())?.groupValues?.get(1) ?: "Lazyb0y/Markwon"
    }
)

android {
    namespace = "io.noties.markwon.app"
    compileSdk = libs.versions.compileSdk.get().toInt()

    buildFeatures {
        buildConfig = true
    }

    androidResources {
        localeFilters += listOf("en")
    }

    defaultConfig {
        applicationId = "io.noties.markwon.app"
        minSdk = libs.versions.minSdk.get().toInt()
        targetSdk = libs.versions.targetSdk.get().toInt()
        versionCode = 1
        versionName = version.toString()

        buildConfigField("String", "GIT_SHA", "\"${gitSha.get()}\"")
        buildConfigField("String", "GIT_REPOSITORY", "\"https://github.com/Lazyb0y/Markwon\"")
        buildConfigField("String", "RELEASE_REPOSITORY", "\"${releaseRepository.get()}\"")

        val scheme = "markwon"
        buildConfigField("String", "DEEPLINK_SCHEME", "\"$scheme\"")
        manifestPlaceholders += mapOf(
            "deeplink_scheme" to scheme
        )
    }

    // Kotlin is compiled by AGP's built-in Kotlin support, whose jvmTarget follows these
    compileOptions {
        targetCompatibility = JavaVersion.VERSION_11
        sourceCompatibility = JavaVersion.VERSION_11
    }

    sourceSets {
        getByName("main") {
            java.directories.add("../sample-utils/annotations")
        }
    }

    // AllSamples runs every sample under Robolectric, and samples use app resources and assets
    testOptions {
        unitTests {
            isIncludeAndroidResources = true
        }
    }

    // Sign with the sample's own key only when its passwords are set. Without them, debug builds
    // use the default debug key and release builds stay unsigned, so the project still syncs and
    // builds in an IDE and in CI. MARKWON_KEYSTORE_FILE can point at another keystore, as the
    // Sample release workflow does with the one from the repository's secrets.
    val keystoreFile = providers.gradleProperty("MARKWON_KEYSTORE_FILE")
        .map { file(it) }
        .getOrElse(file("keystore.jks"))
    val keystoreFilePassword = "MARKWON_KEYSTORE_FILE_PASSWORD"
    val keystoreAlias = "MARKWON_KEY_ALIAS"
    val keystoreAliasPassword = "MARKWON_KEY_ALIAS_PASSWORD"

    val signingProperties = listOf(
        keystoreFilePassword,
        keystoreAlias,
        keystoreAliasPassword
    )

    if (keystoreFile.exists() && signingProperties.all { project.hasProperty(it) }) {
        signingConfigs {
            create("config") {
                storeFile = keystoreFile
                storePassword = project.property(keystoreFilePassword).toString()

                keyAlias = project.property(keystoreAlias).toString()
                keyPassword = project.property(keystoreAliasPassword).toString()
            }
        }

        buildTypes {
            getByName("debug") {
                signingConfig = signingConfigs.getByName("config")
            }
            getByName("release") {
                signingConfig = signingConfigs.getByName("config")
            }
        }
    }
}

kapt {
    arguments {
        arg("markwon.samples.file", "$projectDir/samples.json")
    }
}

base {
    archivesName = "markwon"
}

configurations.all {
    exclude(group = "org.jetbrains", module = "annotations-java5")
}

dependencies {
    kapt(project(":sample-utils:processor"))
    kapt(libs.prism4jBundler)

    // the sample is written in Kotlin; gradle.properties turns off the automatic kotlin-stdlib dependency
    implementation(libs.kotlin.stdlib)

    implementation(project(":markwon-core"))
    implementation(project(":markwon-editor"))
    implementation(project(":markwon-ext-latex"))
    implementation(project(":markwon-ext-strikethrough"))
    implementation(project(":markwon-ext-tables"))
    implementation(project(":markwon-ext-tasklist"))
    implementation(project(":markwon-html"))
    implementation(project(":markwon-image"))
    implementation(project(":markwon-inline-parser"))
    implementation(project(":markwon-linkify"))
    implementation(project(":markwon-recycler"))
    implementation(project(":markwon-recycler-table"))
    implementation(project(":markwon-simple-ext"))
    implementation(project(":markwon-syntax-highlight"))

    implementation(project(":markwon-image-picasso"))
    implementation(project(":markwon-image-glide"))
    implementation(project(":markwon-image-coil"))

//    implementation(libs.androidx.appcompat)
    implementation(libs.androidx.recyclerview)
    implementation(libs.androidx.cardview)
    implementation(libs.androidx.fragment)
    implementation(libs.okhttp)
    implementation(libs.prism4j)
    implementation(libs.gson)
    implementation(libs.noties.adapt)
    implementation(libs.noties.debug)
    implementation(libs.androidsvg)
    implementation(libs.androidGifDrawable)
    implementation(libs.coil)
    implementation(libs.coilNetworkOkhttp)

    testImplementation(libs.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.mockito.core)
}
