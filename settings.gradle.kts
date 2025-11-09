pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

// ملف settings.gradle
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // لا تضف أي شيء آخر هنا إلا إذا كنت بحاجة إليه
    }
}


rootProject.name = "MyApplicationtaxi"
include(":app")