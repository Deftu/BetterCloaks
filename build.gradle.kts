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
