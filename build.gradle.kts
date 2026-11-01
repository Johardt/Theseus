plugins {
    `java-library`
    `maven-publish`
    id("net.neoforged.moddev") version "2.0.148"
    idea
}

version = property("modVersion") as String
group = property("modGroup") as String

base {
    archivesName.set("theseus-neoforge-${property("minecraftVersion")}")
}

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
    withSourcesJar()
}

sourceSets.main {
    java.setSrcDirs(listOf("common/src/main/java", "neoforge/main/java"))
    resources.setSrcDirs(listOf("common/src/main/resources", "neoforge/main/resources", "examples/theseus-demo"))
}

sourceSets.test {
    java.setSrcDirs(listOf("common/src/test/java", "neoforge/test/java"))
    resources.setSrcDirs(listOf("common/src/test/resources"))
}

repositories {
    mavenCentral()
    maven("https://maven.teamresourceful.com/repository/maven-public/")
    maven("https://maven.blamejared.com")
    maven("https://maven.shedaniel.me")
    maven("https://maven.architectury.dev")
    maven("https://chocolateminecraft.com/maven") {
        content { includeGroup("xaero.pac") }
    }
}

dependencies {
    compileOnly("xaero.pac:open-parties-and-claims-neoforge-${property("minecraftVersion")}:${property("openPartiesAndClaimsVersion")}")
    if (providers.gradleProperty("opac").isPresent) {
        runtimeOnly("xaero.pac:open-parties-and-claims-neoforge-${property("minecraftVersion")}:${property("openPartiesAndClaimsVersion")}")
    }
    implementation("com.teamresourceful.resourcefullib:resourcefullib-neoforge-${property("minecraftVersion")}:${property("resourcefulLibVersion")}")
    compileOnly("com.teamresourceful.resourcefulconfig:resourcefulconfig-neoforge-${property("minecraftVersion")}:${property("resourcefulConfigVersion")}")
    runtimeOnly("com.teamresourceful.resourcefulconfig:resourcefulconfig-neoforge-${property("minecraftVersion")}:${property("resourcefulConfigVersion")}")
    implementation("earth.terrarium.olympus:olympus-neoforge-${property("minecraftVersion")}:${property("olympusVersion")}")
    jarJar("earth.terrarium.olympus:olympus-neoforge-${property("minecraftVersion")}:${property("olympusVersion")}")
    compileOnly("mezz.jei:jei-${property("minecraftVersion")}-common-api:${property("jeiVersion")}")
    compileOnly("mezz.jei:jei-${property("minecraftVersion")}-neoforge-api:${property("jeiVersion")}")
    compileOnly("me.shedaniel:RoughlyEnoughItems-neoforge:${property("reiVersion")}")
    compileOnly("dev.architectury:architectury-neoforge:${property("architecturyVersion")}")

    when (providers.gradleProperty("recipeViewer").orNull?.lowercase()) {
        "rei" -> {
            runtimeOnly("me.shedaniel:RoughlyEnoughItems-neoforge:${property("reiVersion")}")
            runtimeOnly("dev.architectury:architectury-neoforge:${property("architecturyVersion")}")
        }
        "jei" -> runtimeOnly("mezz.jei:jei-${property("minecraftVersion")}-neoforge:${property("jeiVersion")}")
    }

    testImplementation(platform("org.junit:junit-bom:6.0.1"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("com.google.code.gson:gson:2.13.2")
    testRuntimeOnly("xaero.pac:open-parties-and-claims-neoforge-${property("minecraftVersion")}:${property("openPartiesAndClaimsVersion")}")
    testCompileOnly(files(sourceSets.main.get().compileClasspath))
    testRuntimeOnly(files(sourceSets.main.get().runtimeClasspath))
    testRuntimeOnly(files(layout.buildDirectory.file(
        "moddev/artifacts/minecraft-patched-${property("neoForgeVersion")}-merged.jar"
    )))
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testRuntimeOnly("mezz.jei:jei-${property("minecraftVersion")}-common-api:${property("jeiVersion")}")
}

neoForge {
    version = property("neoForgeVersion") as String

    runs {
        create("client") {
            client()
            systemProperty("neoforge.enabledGameTestNamespaces", "theseus")
            providers.gradleProperty("quickPlayWorld").orNull?.let { world ->
                programArguments.addAll("--quickPlaySingleplayer", world)
            }
            providers.gradleProperty("dockAnimationMillis").orNull?.let { duration ->
                systemProperty("theseus.dockAnimationMillis", duration)
            }
            if (providers.gradleProperty("openQuestScreen").isPresent) {
                systemProperty("theseus.openQuestScreen", "true")
            }
        }

        create("server") {
            server()
            programArgument("--nogui")
            systemProperty("neoforge.enabledGameTestNamespaces", "theseus")
        }

        configureEach {
            logLevel = org.slf4j.event.Level.INFO
        }
    }

    mods {
        create("theseus") {
            sourceSet(sourceSets.main.get())
        }
    }
}

val minecraftVersion = property("minecraftVersion") as String
val neoForgeVersion = property("neoForgeVersion") as String

tasks.processResources {
    val replacements = mapOf(
        "version" to project.version,
        "minecraftVersion" to minecraftVersion,
        "neoForgeVersion" to neoForgeVersion,
        "resourcefulLibVersion" to project.property("resourcefulLibVersion"),
        "resourcefulConfigVersion" to project.property("resourcefulConfigVersion"),
        "olympusVersion" to project.property("olympusVersion"),
        "openPartiesAndClaimsVersion" to project.property("openPartiesAndClaimsVersion"),
        "reiVersion" to project.property("reiVersion"),
        "jeiVersion" to project.property("jeiVersion"),
    )
    inputs.properties(replacements)
    filesMatching("META-INF/neoforge.mods.toml") {
        expand(replacements)
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
}

tasks.test {
    useJUnitPlatform()
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            from(components["java"])
        }
    }
}

// Both loader distributions are produced by the usual root build.
tasks.build { dependsOn(":fabric:build") }
