pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        maven { url = uri("https://jitpack.io") }
    }
}

rootProject.name = "singularity"
include(":app")
includeBuild("C:/Users/Kishore/Downloads/runanywhere-sdks-main/runanywhere-sdks-main/sdk/runanywhere-kotlin") {
    dependencySubstitution {
        substitute(module("io.github.sanchitmonga22:runanywhere-sdk-android")).using(project(":"))
        substitute(module("io.github.sanchitmonga22:runanywhere-llamacpp-android")).using(project(":modules:runanywhere-core-llamacpp"))
        substitute(module("io.github.sanchitmonga22:runanywhere-onnx-android")).using(project(":modules:runanywhere-core-onnx"))
    }
}
 