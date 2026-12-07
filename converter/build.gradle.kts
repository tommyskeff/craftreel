plugins {
    application
}

dependencies {
    implementation(project(":craftreel-common"))
    implementation("dev.tommyjs.arcade:mcv-mappings:0.1.1")
    implementation("com.github.retrooper:packetevents-api:2.14.0")
    implementation("com.github.retrooper:packetevents-netty-common:2.14.0")
    implementation("net.kyori:adventure-api:4.26.1")
    implementation("net.kyori:adventure-nbt:4.26.1")
    implementation("net.kyori:adventure-text-serializer-gson:4.26.1")
    implementation("net.kyori:adventure-text-serializer-legacy:4.26.1")
    runtimeOnly("org.slf4j:slf4j-simple:2.0.16")
}

tasks.withType<JavaCompile>().configureEach {
    options.release.set(21)
}

application {
    mainClass.set("dev.tommyjs.craftreel.converter.ReelConverterCommand")
    applicationName = "reel-convert"
    applicationDefaultJvmArgs = listOf("--enable-native-access=ALL-UNNAMED")
}
