// Versions of the plugins and the libraries are in gradle/libs.versions.toml
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false
    alias(libs.plugins.android.legacyKapt) apply false
    alias(libs.plugins.kotlin.android) apply false
    alias(libs.plugins.kotlin.parcelize) apply false
    alias(libs.plugins.gradleVersions)
}

allprojects {
    repositories {
        google()
        mavenCentral()
    }
    version = property("VERSION_NAME")!!
    group = property("GROUP")!!

    // do we actually need javadoc any more?
    tasks.withType<Javadoc>().configureEach {
        enabled = false
    }
}

tasks.register<Delete>("clean") {
    delete(rootProject.layout.buildDirectory)
}

tasks.wrapper {
    gradleVersion = "9.9.3"
    distributionType = Wrapper.DistributionType.ALL
}

tasks.register("checkUpdates") {
    dependsOn("dependencyUpdates")
}
