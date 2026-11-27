dependencyResolutionManagement {
    repositories { mavenCentral() }
}
rootProject.name = "multi-jvm"
include(":lib-a", ":services:api", ":plain")
