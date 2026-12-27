plugins {
    id("dev.kikugie.loom-back-compat")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val fabricLoader = property("deps.fabric_loader") as String
val clothConfig: String = sc.properties["deps.cloth_config"]
val modmenu: String = sc.properties["deps.modmenu"]
val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val mcVer = sc.current.version
val unobfuscated = mcVer.substringBefore(".").toInt() >= 26
val hasCloth = clothConfig.isNotBlank()

stonecutter {
    constants["fabric"] = true
    constants["forge"] = false
    constants["neoforge"] = false
    constants["cloth_config"] = hasCloth
}

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

repositories {
    mavenCentral()
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    maven("https://maven.terraformersmc.com/releases/") { name = "Mod Menu" }
}

dependencies {
    minecraft("com.mojang:minecraft:$mcVer")
    if (!unobfuscated) {
        mappings(loom.officialMojangMappings())
    }
    modImplementation("net.fabricmc:fabric-loader:$fabricLoader")
    compileOnly("org.jspecify:jspecify:1.0.0")

    // Cloth Config & Mod Menu are strictly optional at runtime (zero hard dependencies).
    if (hasCloth) {
        modCompileOnly("maven.modrinth:cloth-config:$clothConfig") {
            exclude(group = "net.fabricmc.fabric-api")
        }
    }
    if (modmenu.isNotBlank()) {
        modCompileOnly("com.terraformersmc:modmenu:$modmenu") {
            isTransitive = false
        }
    }

    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

loom {
    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
        }
    }
}

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaRelease)
    targetCompatibility = JavaVersion.toVersion(javaRelease)
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaRelease))
    }
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaRelease)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.withType<ProcessResources>().configureEach {
    val minLoader = if (unobfuscated) "0.18.0" else "0.15.0"
    val compatLevel = when {
        javaRelease >= 25 -> "JAVA_25"
        javaRelease >= 21 -> "JAVA_21"
        else -> "JAVA_17"
    }
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "java" to ">=$javaRelease",
        "loader" to minLoader,
        "compat_level" to compatLevel,
        "refmap_entry" to ""
    )
    inputs.properties(props)
    exclude("META-INF/mods.toml", "META-INF/neoforge.mods.toml")
    filesMatching("fabric.mod.json") { expand(props) }
    filesMatching("*.mixins.json") { expand(props) }
}

tasks.jar {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

val finalJar = tasks.named(if (unobfuscated) "jar" else "remapJar")
tasks.register<Copy>("dist") {
    dependsOn(finalJar)
    from(finalJar)
    into(rootProject.file("dist"))
}
