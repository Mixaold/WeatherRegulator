plugins {
    id("java")
    id("net.minecraftforge.gradle")
}

val modId = property("mod.id") as String
val modName = property("mod.name") as String
val modVersion = property("mod.version") as String

val mcCompat: String = sc.properties["mod.mc_compat"]
val jarSuffix: String = sc.properties["mod.jar_suffix"]
val javaRelease = (sc.properties["mod.java_version"] as String).toInt()
val forgeDep: String = sc.properties["deps.forge"]
val forgeRange: String = sc.properties["deps.forge_range"]
val loaderRange: String = sc.properties["deps.loader_range"]
val clothConfig: String = sc.properties["deps.cloth_config"]
val mcVer = sc.current.version
val unobfuscated = mcVer.substringBefore(".").toInt() >= 26
val hasCloth = clothConfig.isNotBlank()

stonecutter {
    constants["fabric"] = false
    constants["forge"] = true
    constants["neoforge"] = false
    constants["cloth_config"] = hasCloth
}

version = "$modVersion+$jarSuffix"
group = property("mod.group") as String
base.archivesName.set(modId)

java {
    withSourcesJar()
    sourceCompatibility = JavaVersion.toVersion(javaRelease)
    targetCompatibility = JavaVersion.toVersion(javaRelease)
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(javaRelease))
    }
}

minecraft {
    if (!unobfuscated) {
        mappings("official", mcVer)
    }
}

repositories {
    minecraft.mavenizer(this)
    maven(fg.forgeMaven)
    maven(fg.minecraftLibsMaven)
    exclusiveContent {
        forRepository {
            maven("https://api.modrinth.com/maven") { name = "Modrinth" }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    mavenCentral()
}

val mcDep = minecraft.dependency("net.minecraftforge:forge:$forgeDep")

dependencies {
    implementation(mcDep)
    compileOnly("org.jspecify:jspecify:1.0.0")
    if (hasCloth) {
        compileOnly("maven.modrinth:cloth-config:$clothConfig")
    }
    testImplementation("org.junit.jupiter:junit-jupiter:5.11.4")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.withType<JavaCompile>().configureEach {
    options.encoding = "UTF-8"
    options.release.set(javaRelease)
}

tasks.withType<Test>().configureEach {
    useJUnitPlatform()
}

tasks.withType<ProcessResources>().configureEach {
    // Upstream SpongePowered Mixin 0.8.7 (shipped by Forge through 26.4.x) maxes out at JAVA_21.
    val compatLevel = when {
        javaRelease >= 21 -> "JAVA_21"
        else -> "JAVA_17"
    }
    val props = mapOf(
        "id" to modId,
        "name" to modName,
        "version" to modVersion,
        "minecraft" to mcCompat,
        "loader_id" to "forge",
        "loader_dep_range" to forgeRange,
        "loader_range" to loaderRange,
        "compat_level" to compatLevel,
        "refmap_entry" to ""
    )
    inputs.properties(props)
    exclude("fabric.mod.json", "META-INF/neoforge.mods.toml")
    filesMatching("META-INF/mods.toml") { expand(props) }
    filesMatching("*.mixins.json") { expand(props) }
}

tasks.named<Jar>("jar") {
    from(rootProject.file("LICENSE")) {
        rename { "${it}_$modId" }
    }
    manifest {
        attributes["MixinConfigs"] = "$modId.mixins.json"
    }
}

tasks.register<Copy>("dist") {
    dependsOn(tasks.named("jar"))
    from(tasks.named("jar"))
    into(rootProject.file("dist"))
}
