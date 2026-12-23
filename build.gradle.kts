import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.polyfrost.mod")
    kotlin("jvm")
    kotlin("plugin.compose")
}

polyfrost {
    oneconfig()
    api()
    fabricApi = false
}

// The plugin finds the API's classes in the build folder, which is still empty when a clean build is configured.
kotlin {
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation {
        filters.include.byNames.set(setOf("dev.deftu.bettercloaks.api.**"))
        filters.exclude.byNames.set(emptySet())
    }
}

// The plugin's API jars can't go into the configuration cache, so only publishing builds them.
tasks.named("assemble") {
    setDependsOn(dependsOn.filterNot { it is TaskProvider<*> && it.name.contains("api", ignoreCase = true) })
}
for (name in listOf("apiJar", "apiSourcesJar")) {
    tasks.named(name) { notCompatibleWithConfigurationCache("it holds on to the project") }
}
