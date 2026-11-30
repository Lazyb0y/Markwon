plugins {
    id("markwon.android.library")
}

android {
    namespace = "io.noties.markwon.syntax"
}

dependencies {
    api(project(":markwon-core"))

    // Prism4j brings org.jetbrains:annotations-java5 as a compile dependency. Its classes clash with
    // org.jetbrains:annotations, which Kotlin apps have, and fail their builds with duplicate classes.
    api(libs.prism4j) {
        exclude(group = "org.jetbrains", module = "annotations-java5")
    }
}
