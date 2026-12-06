@file:Suppress("UnstableApiUsage")

plugins {
	id("net.fabricmc.fabric-loom")
}

val minecraft: String = stonecutter.current.version

version = "${prop("mod.version")}+$minecraft-playtesting"
base {
	archivesName.set("${prop("mod.id")}-fabric")
}

loom {
	accessWidenerPath = rootProject.file("src/main/resources/${prop("mod.id")}.accesswidener")
}

repositories {
	maven("https://maven.terraformersmc.com/")
	maven("https://maven.isxander.dev/releases")
	maven("https://api.modrinth.com/maven")
}

dependencies {
	minecraft("com.mojang:minecraft:$minecraft")
	implementation("net.fabricmc:fabric-loader:${versionProp("fabric_loader")}")
	implementation("net.fabricmc.fabric-api:fabric-api:${versionProp("fabric_api_version")}")
	implementation("dev.isxander:yet-another-config-lib:${versionProp("yacl_version")}-fabric")
	compileOnly("com.terraformersmc:modmenu:${versionProp("modmenu_version")}")
}

tasks.processResources {
	applyProperties(project, listOf("fabric.mod.json"))
}

java {
	withSourcesJar()
	sourceCompatibility = JavaVersion.VERSION_25
	targetCompatibility = JavaVersion.VERSION_25
}