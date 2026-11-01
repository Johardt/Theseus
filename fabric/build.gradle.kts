plugins {
    `java-library`
    id("net.fabricmc.fabric-loom") version "1.19.3"
}

version = rootProject.property("modVersion") as String
group = rootProject.property("modGroup") as String
base { archivesName.set("theseus-fabric-${property("minecraftVersion")}") }
java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
}
sourceSets.main {
    java.srcDir(rootProject.file("common/src/main/java"))
    resources.srcDirs(rootProject.file("common/src/main/resources"), rootProject.file("examples/theseus-demo"))
}
repositories {
    mavenCentral()
    maven("https://raw.githubusercontent.com/Fuzss/modresources/main/maven/") {
        content { includeGroup("fuzs.forgeconfigapiport") }
    }
    maven("https://maven.teamresourceful.com/repository/maven-public/")
    maven("https://maven.blamejared.com")
    maven("https://maven.shedaniel.me")
    maven("https://maven.architectury.dev")
    maven("https://chocolateminecraft.com/maven") { content { includeGroup("xaero.pac") } }
}
dependencies {
    constraints {
        implementation("fuzs.forgeconfigapiport:forgeconfigapiport-fabric:${property("forgeConfigApiPortVersion")}") {
            because("OPAC 0.33.0 still declares the Minecraft 26.2 Forge Config API Port")
        }
    }
    minecraft("com.mojang:minecraft:${property("minecraftVersion")}")
    implementation("net.fabricmc:fabric-loader:${property("fabricLoaderVersion")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabricApiVersion")}")
    implementation("com.teamresourceful.resourcefullib:resourcefullib-fabric-${property("minecraftVersion")}:${property("resourcefulLibVersion")}")
    compileOnly("com.teamresourceful.resourcefulconfig:resourcefulconfig-fabric-${property("minecraftVersion")}:${property("resourcefulConfigVersion")}")
    runtimeOnly("com.teamresourceful.resourcefulconfig:resourcefulconfig-fabric-${property("minecraftVersion")}:${property("resourcefulConfigVersion")}")
    implementation("earth.terrarium.olympus:olympus-fabric-${property("minecraftVersion")}:${property("olympusVersion")}")
    include("earth.terrarium.olympus:olympus-fabric-${property("minecraftVersion")}:${property("olympusVersion")}")
    compileOnly("xaero.pac:open-parties-and-claims-fabric-${property("minecraftVersion")}:${property("openPartiesAndClaimsVersion")}")
    compileOnly("mezz.jei:jei-${property("minecraftVersion")}-common-api:${property("jeiVersion")}")
    compileOnly("me.shedaniel.cloth:basic-math:0.6.1")
    compileOnly("me.shedaniel:RoughlyEnoughItems-fabric:${property("reiVersion")}")
    compileOnly("dev.architectury:architectury-fabric:${property("architecturyVersion")}")
    if (providers.gradleProperty("opac").isPresent) {
        runtimeOnly("xaero.pac:open-parties-and-claims-fabric-${property("minecraftVersion")}:${property("openPartiesAndClaimsVersion")}")
    }
    when (providers.gradleProperty("recipeViewer").orNull?.lowercase()) {
        "rei" -> {
            runtimeOnly("me.shedaniel:RoughlyEnoughItems-fabric:${property("reiVersion")}")
            runtimeOnly("dev.architectury:architectury-fabric:${property("architecturyVersion")}")
        }
        "jei" -> runtimeOnly("mezz.jei:jei-${property("minecraftVersion")}-fabric:${property("jeiVersion")}")
    }
}
tasks.processResources {
    val replacements = mapOf(
        "version" to project.version,
        "minecraftVersion" to project.property("minecraftVersion"),
        "fabricLoaderVersion" to project.property("fabricLoaderVersion"),
        "fabricApiVersion" to project.property("fabricApiVersion"),
        "resourcefulLibVersion" to project.property("resourcefulLibVersion"),
        "resourcefulConfigVersion" to project.property("resourcefulConfigVersion"),
        "openPartiesAndClaimsVersion" to project.property("openPartiesAndClaimsVersion"),
        "reiVersion" to project.property("reiVersion"),
        "jeiVersion" to project.property("jeiVersion"),
    )
    inputs.properties(replacements)
    filesMatching("fabric.mod.json") { expand(replacements) }
    // Retained legacy mixin definitions have no implementation in the current port.
    exclude("theseus-common.mixins.json")
}
tasks.withType<JavaCompile>().configureEach { options.encoding = "UTF-8" }
