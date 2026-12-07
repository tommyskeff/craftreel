plugins {
    id("com.gradleup.shadow") version "9.3.0" apply false
    id("io.papermc.paperweight.userdev") version "2.0.0-beta.24" apply false
}

subprojects {
    apply(plugin = "java-library")
    apply(plugin = "maven-publish")

    group = "dev.tommyjs"
    version = providers.gradleProperty("version").get()

    repositories {
        mavenCentral()
        maven("https://repo.tommyjs.dev/repository/maven-releases/")
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://hub.spigotmc.org/nexus/content/groups/public/")
        maven("https://repo.codemc.io/repository/maven-releases/")
        maven("https://repo.codemc.io/repository/maven-snapshots/")
        maven("https://libraries.minecraft.net")
        maven("https://repo.viaversion.com")
    }

    extensions.configure<JavaPluginExtension> {
        toolchain.languageVersion.set(JavaLanguageVersion.of(25))
        withSourcesJar()
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = Charsets.UTF_8.name()
        options.release.set(17)
    }

    dependencies {
        "compileOnly"("org.jetbrains:annotations:26.1.0")
        "testImplementation"("org.junit.jupiter:junit-jupiter-api:5.10.2")
        "testRuntimeOnly"("org.junit.jupiter:junit-jupiter-engine:5.10.2")
        "testRuntimeOnly"("org.junit.platform:junit-platform-launcher:1.10.2")
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }

    extensions.configure<PublishingExtension> {
        publications {
            create<MavenPublication>("maven") {
                from(components["java"])
            }
        }
        repositories {
            maven("https://repo.tommyjs.dev/repository/maven-releases/") {
                name = "tommyjs"
                credentials(PasswordCredentials::class)
            }
        }
    }
}
