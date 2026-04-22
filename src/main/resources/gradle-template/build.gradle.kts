plugins {
	id("${loom_plugin_id}") version "1.16-SNAPSHOT"
}

repositories {
	maven("https://maven.fabricmc.net/")
	mavenCentral()
}

dependencies {
	minecraft("com.mojang:minecraft:${project.property("minecraft_version")}")
	${mappings_dependency}
	${mod_impl}("net.fabricmc:fabric-loader:0.19.2")
	${mod_impl}("net.fabricmc.fabric-api:fabric-api:${project.property("fabric_api_version")}+${project.property("minecraft_version")}")
}

java {
	toolchain { languageVersion = JavaLanguageVersion.of(project.property("java_version") as String) }
}
