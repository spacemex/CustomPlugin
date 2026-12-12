plugins {
    java
    id("com.gradleup.shadow") version "9.3.2" apply true
}

val pluginVersion = providers.gradleProperty("plugin_version").get()
val minecraftVersion = providers.gradleProperty("minecraft_version").get()

group = "com.github.spacemex"
version = pluginVersion

repositories {
    mavenCentral()
    maven(url = uri("https://hub.spigotmc.org/nexus/content/repositories/snapshots/"))
    maven(url = uri("https://jitpack.io/"))
    maven(url = uri("https://repo.extendedclip.com/releases/"))
}

val shade by configurations.creating

configurations.implementation {
    extendsFrom(shade)
}

dependencies {
    compileOnly("org.spigotmc:spigot-api:$minecraftVersion-R0.1-SNAPSHOT")
    compileOnly("com.github.MilkBowl:VaultAPI:1.7.1")
    compileOnly("me.clip:placeholderapi:2.12.3")

    compileOnly("com.zaxxer:HikariCP:7.1.0")
    compileOnly("org.xerial:sqlite-jdbc:3.54.1.0")
    compileOnly("org.mariadb.jdbc:mariadb-java-client:4.0.0")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(25))
    }
}

tasks.processResources {
    val props = mapOf(
        "plugin_version" to pluginVersion,
        "minecraft_version" to minecraftVersion,
    )

    inputs.properties(props)

    filesMatching("plugin.yml") {
        expand(props)
    }
}

extensions.configure<BasePluginExtension> {
    archivesName.set("CustomPlugin-$pluginVersion+$minecraftVersion")
}

extensions.configure<JavaPluginExtension> {
    withSourcesJar()
    withJavadocJar()

    sourceCompatibility = JavaVersion.VERSION_25
    targetCompatibility = JavaVersion.VERSION_25
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
    options.release.set(25)
}

tasks.withType<AbstractArchiveTask> {
    archiveVersion.set("")
}

tasks.jar {
    enabled = false
}

tasks.shadowJar {
    archiveBaseName.set("CustomPlugin-$pluginVersion+$minecraftVersion")
    archiveClassifier.set("")
    configurations = listOf(shade)
}
