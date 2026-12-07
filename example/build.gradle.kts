import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar

plugins {
    id("com.gradleup.shadow")
}

val modern: Configuration = configurations.create("modern") {
    isCanBeConsumed = false
    attributes {
        attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_RUNTIME))
        attribute(Category.CATEGORY_ATTRIBUTE, objects.named(Category.LIBRARY))
        attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
        attribute(Bundling.BUNDLING_ATTRIBUTE, objects.named(Bundling.EXTERNAL))
        attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 25)
    }
}

val legacy: Configuration = configurations.create("legacy") {
    isCanBeConsumed = false
    extendsFrom(configurations.runtimeClasspath.get())
}

dependencies {
    implementation(project(":craftreel-all"))
    compileOnly("org.spigotmc:spigot-api:1.8.8-R0.1-SNAPSHOT")
    compileOnly("com.github.retrooper:packetevents-spigot:2.14.0")
    "legacy"(project(":craftreel-platform-v1_8"))
    "modern"(project(":craftreel-all"))
    "modern"(project(mapOf("path" to ":craftreel-platform-v26_3", "configuration" to "runtimeElements")))
}

tasks.named<ShadowJar>("shadowJar") {
    archiveFileName.set("craftreel-example-1.8.jar")
    configurations.set(listOf(legacy))
    mergeServiceFiles()
    exclude("META-INF/versions/**")
    relocate("io.netty", "dev.tommyjs.craftreelexample.lib.netty")
    relocate("net.bytebuddy", "dev.tommyjs.craftreelexample.lib.bytebuddy")
    relocate("fr.mrmicky.fastboard", "dev.tommyjs.craftreelexample.lib.fastboard")
}

val modernShadowJar = tasks.register<ShadowJar>("modernShadowJar") {
    archiveFileName.set("craftreel-example-26.3.jar")
    from(sourceSets.main.get().output)
    configurations.set(listOf(modern))
    filesMatching("META-INF/services/**") {
        duplicatesStrategy = DuplicatesStrategy.INCLUDE
    }
    mergeServiceFiles()
    exclude("META-INF/versions/**")
    dependencies {
        exclude(dependency("io.netty:.*"))
    }
    relocate("fr.mrmicky.fastboard", "dev.tommyjs.craftreelexample.lib.fastboard")
}

tasks.named("build") {
    dependsOn("shadowJar", modernShadowJar)
}

tasks.withType<PublishToMavenRepository>().configureEach {
    enabled = false
}
