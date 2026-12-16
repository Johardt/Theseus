plugins {
    `java-library`
    id("net.fabricmc.fabric-loom") version "1.20.2"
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
    maven("https://maven.teamresourceful.com/repository/maven-public/")
    maven("https://maven.blamejared.com")
    maven("https://maven.shedaniel.me")
    maven("https://maven.architectury.dev")
    maven("https://chocolateminecraft.com/maven") { content { includeGroup("xaero.pac") } }
}
dependencies {
    minecraft("com.mojang:minecraft:${property("minecraftVersion")}")
    implementation("net.fabricmc:fabric-loader:${property("fabricLoaderVersion")}")
    implementation("net.fabricmc.fabric-api:fabric-api:${property("fabricApiVersion")}")
    implementation("com.teamresourceful.resourcefullib:resourcefullib-fabric-${property("minecraftVersion")}:${property("resourcefulLibVersion")}")
    compileOnly("com.teamresourceful.resourcefulconfig:resourcefulconfig-fabric-${property("minecraftVersion")}:${property("resourcefulConfigVersion")}")
    runtimeOnly("com.teamresourceful.resourcefulconfig:resourcefulconfig-fabric-${property("minecraftVersion")}:${property("resourcefulConfigVersion")}")
    implementation("earth.terrarium.olympus:olympus-fabric-${property("minecraftVersion")}:${property("olympusVersion")}")
    include("earth.terrarium.olympus:olympus-fabric-${property("minecraftVersion")}:${property("olympusVersion")}")
    // OPAC and REI compile against the 26.3 APIs until 26.4 builds are available.
    compileOnly("xaero.pac:open-parties-and-claims-fabric-26.3:${property("openPartiesAndClaimsVersion")}") {
        exclude(group = "fuzs.forgeconfigapiport")
    }
    compileOnly("mezz.jei:jei-${property("minecraftVersion")}-common-api:${property("jeiVersion")}")
    compileOnly("me.shedaniel.cloth:basic-math:0.6.1")
    compileOnly("me.shedaniel:RoughlyEnoughItems-fabric:${property("reiVersion")}")
    compileOnly("dev.architectury:architectury-fabric:${property("architecturyVersion")}")
    if (providers.gradleProperty("recipeViewer").orNull.equals("jei", ignoreCase = true)) {
        runtimeOnly("mezz.jei:jei-${property("minecraftVersion")}-fabric:${property("jeiVersion")}")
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
