plugins {
    id("dev.kikugie.stonecutter")
}

stonecutter active "26.3-fabric"

tasks.register("chiseledDist") {
    group = "build"
    description = "Builds and collects all multi-version, multi-loader jars into dist/."
    dependsOn(subprojects.map { "${it.path}:dist" })
}
