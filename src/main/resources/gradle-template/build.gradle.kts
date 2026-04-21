plugins {
	id("net.fabricmc.fabric-loom-remap") version "1.16-SNAPSHOT"
}

repositories {
	maven("https://maven.fabricmc.net/")
	mavenCentral()
}

dependencies {
	minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")
	mappings(loom.officialMojangMappings())
	modImplementation("net.fabricmc:fabric-loader:0.19.2")
	modImplementation("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}+${project.property("minecraft_version")}")
}

java {
	toolchain { languageVersion = JavaLanguageVersion.of(project.property("java_version") as String) }
}
