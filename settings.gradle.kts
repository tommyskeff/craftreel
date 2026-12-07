plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "craftreel-parent"

val modules = mapOf(
    "craftreel-common" to "common",
    "craftreel-platform" to "platform",
    "craftreel-platform-v1_8" to "platform-v1_8",
    "craftreel-platform-v26_3" to "platform-v26_3",
    "craftreel-record" to "record",
    "craftreel-replay" to "replay",
    "craftreel-all" to "all",
    "craftreel-converter" to "converter",
    "craftreel-example" to "example",
)

modules.forEach { (name, directory) ->
    include(name)
    project(":$name").projectDir = file(directory)
}

if (file("../mcv/settings.gradle.kts").exists() && providers.gradleProperty("published").orNull == null) {
    includeBuild("../mcv")
}
