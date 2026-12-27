import groovy.json.JsonSlurper
import net.neoforged.nfrtgradle.NeoFormRuntimeTask
import java.util.zip.ZipFile

plugins {
    id("java")
    id("net.neoforged.moddev")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val neoForgeVer: String = sc.properties["deps.neoforge"]
val neoForgeRange: String = sc.properties["deps.neoforge_range"]
val loaderRange: String = sc.properties["deps.loader_range"]
val clothConfig: String = sc.properties["deps.cloth_config"]
val hasCloth = clothConfig.isNotBlank()

stonecutter {
    constants["fabric"] = false
    constants["forge"] = false
    constants["neoforge"] = true
    constants["cloth_config"] = hasCloth
}

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

// Rewrite maven.neoforged.net URLs added by ModDevGradle to reachable local mojang-meta + CreeperHost mirror
val localMojangMetaDir = file("E:/Prochee/Coding/MINECRAFT - TestRig/cache/mojang-meta")
repositories.withType<MavenArtifactRepository>().configureEach {
    val u = url.toString()
    if (u.contains("maven.neoforged.net/mojang-meta") && localMojangMetaDir.isDirectory) {
        setUrl(localMojangMetaDir.toURI())
    } else if (u.contains("maven.neoforged.net")) {
        setUrl(uri("https://maven.creeperhost.net/"))
    }
}
repositories {
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    maven("https://maven.creeperhost.net/") { name = "NeoForge CreeperHost Mirror" }
    maven("https://libraries.minecraft.net/") { name = "Mojang Libraries" }
    maven("https://bmclapi2.bangbang93.com/maven") { name = "BMCLAPI Fallback" }
    mavenCentral()
}

neoForge {
    version = neoForgeVer
    mods {
        register(modId) {
            sourceSet(sourceSets["main"])
        }
    }
}

dependencies {
    compileOnly("org.jspecify:jspecify:1.0.0")
    if (hasCloth) {
        compileOnly("maven.modrinth:cloth-config:$clothConfig")
    }
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

// Pre-populate NeoFormRuntime artifact manifest with exact non-transitive coords from userdev config.json
tasks.withType<NeoFormRuntimeTask>().configureEach {
    val userdevCfg = configurations.detachedConfiguration(
        dependencies.create("net.neoforged:neoforge:$neoForgeVer:userdev")
    ).apply { isTransitive = false }
    val exactCoords = linkedSetOf<String>()
    try {
        val userdevJar = userdevCfg.resolve().singleOrNull()
        if (userdevJar != null && userdevJar.isFile) {
            ZipFile(userdevJar).use { zf ->
                val entry = zf.getEntry("config.json")
                if (entry != null) {
                    @Suppress("UNCHECKED_CAST")
                    val cfg = JsonSlurper().parse(zf.getInputStream(entry)) as Map<String, Any?>
                    (cfg["libraries"] as? List<*>)?.forEach { if (it is String) exactCoords.add(it) }
                    (cfg["modules"] as? List<*>)?.forEach { if (it is String) exactCoords.add(it) }
                }
            }
        }
    } catch (_: Exception) {
    }
    if (exactCoords.isNotEmpty()) {
        val exactCfg = configurations.detachedConfiguration(
            *exactCoords.map { dependencies.create(it) }.toTypedArray()
        ).apply { isTransitive = false }
        addArtifactsToManifest(exactCfg)
    }
    val toolExtras = configurations.detachedConfiguration(
        dependencies.create("org.ow2.asm:asm:9.6"),
        dependencies.create("org.slf4j:slf4j-api:2.0.7")
    ).apply { isTransitive = false }
    addArtifactsToManifest(toolExtras)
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
        "loader_id" to "neoforge",
        "loader_dep_range" to neoForgeRange,
        "loader_range" to loaderRange,
        "compat_level" to compatLevel,
        "refmap_entry" to ""
    )
    inputs.properties(props)
    exclude("fabric.mod.json", "META-INF/mods.toml")
    filesMatching("META-INF/neoforge.mods.toml") { expand(props) }
    filesMatching("*.mixins.json") { expand(props) }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
}

tasks.register<Copy>("dist") {
    dependsOn(tasks.named("jar"))
    from(tasks.named("jar"))
    into(rootProject.file("dist"))
}
