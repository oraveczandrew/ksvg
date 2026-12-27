plugins {
    `kotlin-dsl`
}

repositories {
    // Google's official Maven Central mirror avoids rate limiting (HTTP 429)
    // from repo.maven.apache.org on shared CI runners.
    maven {
        name = "MavenCentralMirror"
        url = uri("https://maven-central.storage-download.googleapis.com/maven2/")
    }
    mavenCentral()
    gradlePluginPortal()
}

dependencies {
    testImplementation("junit:junit:4.13.2")
}

tasks.test {
    useJUnit()
}