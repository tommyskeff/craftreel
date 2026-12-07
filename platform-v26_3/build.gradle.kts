plugins {
    id("io.papermc.paperweight.userdev")
}

dependencies {
    paperweight.paperDevBundle("26.3.build.273-stable")
    api(project(":craftreel-platform"))
    implementation("dev.tommyjs.arcade:mcv-paper:0.1.1")
    compileOnly("com.github.retrooper:packetevents-spigot:2.14.0")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(25)
}

configurations.configureEach {
    resolutionStrategy.capabilitiesResolution.withCapability("org.lz4:lz4-java") {
        selectHighestVersion()
    }
}
