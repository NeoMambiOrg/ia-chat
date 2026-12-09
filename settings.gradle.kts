rootProject.name = "NeoMambiIAChat"
enableFeaturePreview("TYPESAFE_PROJECT_ACCESSORS")

pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "0.10.0"
}

dependencyResolutionManagement {
    repositories {
        // Freedom Offline AI SDK releases (https://github.com/NeoMambiOrg/freedom-offline-ai).
        // `-PfreedomOfflineAi.repoUrl=file:///…` points to another Maven repository
        // with the same layout, e.g. one built with `publishAllPublicationsToPagesRepository`.
        maven(
            providers.gradleProperty("freedomOfflineAi.repoUrl")
                .orElse("https://neomambiorg.github.io/freedom-offline-ai/maven").get(),
        ) {
            name = "freedomOfflineAi"
            mavenContent { includeGroup("com.neomambi.freedom") }
        }
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

include(":composeApp")

// Develop the app against a local checkout of the SDK instead of the released
// artifact: clone https://github.com/NeoMambiOrg/freedom-offline-ai next to
// this repository and build with `-PfreedomOfflineAi.local=true` (or set it in
// ~/.gradle/gradle.properties). Gradle then substitutes
// com.neomambi.freedom:offline-ai with the sources in ../freedom-offline-ai.
if (providers.gradleProperty("freedomOfflineAi.local").orNull == "true") {
    includeBuild("../freedom-offline-ai")
}