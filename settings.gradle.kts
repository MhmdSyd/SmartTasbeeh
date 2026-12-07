pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositories {
        google(); mavenCentral()
    }
}
rootProject.name = "SmartTasbeeh"
include(":app", ":core")
