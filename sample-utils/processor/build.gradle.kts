plugins {
    `java-library`
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

sourceSets {
    main {
        java.srcDir("../annotations")
    }
}

dependencies {
    implementation(libs.androidx.annotation)
    implementation(libs.gson)
    implementation(libs.commons.io)
}
