pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
        includeGroupByRegex("androidx.*")
      }
    }
    // Maven Central mirror provides a fallback when the primary endpoint is unavailable.
    maven { url = uri("https://repo1.maven.org/maven2") }
    mavenCentral()
    gradlePluginPortal()
  }
}

plugins { id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0" }

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google()
    // Maven Central mirror provides a fallback when the primary endpoint is unavailable.
    maven { url = uri("https://repo1.maven.org/maven2") }
    mavenCentral()
  }
}

rootProject.name = "VENTA ESPORTS"

include(":app")
