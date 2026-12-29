pluginManagement {
    repositories { google(); mavenCentral(); gradlePluginPortal() }
}
dependencyResolutionManagement {
    repositories { google(); mavenCentral() }
}
rootProject.name = "treino"
include(":shared")
// -PsoNucleo compila só a lógica (sem o SDK do Android).
if (!providers.gradleProperty("soNucleo").isPresent) include(":comum", ":mobile", ":wear")
