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
    }
}

rootProject.name = "ScalaRun"
include(":app")
include(":backend")

// Avoid including :app on CI/Cloud platforms to prevent Android SDK errors
val isCloudBuild = System.getenv("RAILWAY_ENVIRONMENT") != null || 
                   System.getenv("CI") != null || 
                   System.getenv("GITHUB_ACTIONS") != null

if (!isCloudBuild) {
    include(":app")
}

