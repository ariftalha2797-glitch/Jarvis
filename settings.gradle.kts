pluginManagement {
    repositories {
        google()
        // Maven Central yedek aynasi: GitHub Actions'ta 429 sinirina takilmalari azaltir.
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositories {
        google()
        // Maven Central yedek aynasi.
        maven { url = uri("https://maven.aliyun.com/repository/central") }
        mavenCentral()
    }
}

rootProject.name = "Jarvis"
include(":app")
