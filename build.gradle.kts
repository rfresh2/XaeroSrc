plugins {
    java
    application
}

group = "xaero.src"
version = "1.0.0"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(25)
    }
}

repositories {
    maven("https://maven.fabricmc.net/")
    maven("https://libraries.minecraft.net/")
    maven("https://maven.2b2t.vc/remote")
}

dependencies {
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("net.fabricmc:fabric-loader:0.18+")
    val asmVersion = "9.9"
    implementation("org.ow2.asm:asm:$asmVersion")
    implementation("org.ow2.asm:asm-analysis:$asmVersion")
    implementation("org.ow2.asm:asm-commons:$asmVersion")
    implementation("org.ow2.asm:asm-tree:$asmVersion")
    implementation("org.ow2.asm:asm-util:$asmVersion")
    implementation("net.fabricmc:stitch:0.6+")
    implementation("net.fabricmc:tiny-remapper:0.12+")
    implementation("net.fabricmc:class-tweaker:0.1+")
    implementation("net.fabricmc:mapping-io:0.8+")
    implementation("net.fabricmc:lorenz-tiny:4.0.2")
    implementation("net.fabricmc:fabric-loom:1.15.3")
    implementation("net.fabricmc.unpick:unpick:3.0.0-beta.13")
    implementation("net.fabricmc.unpick:unpick-format-utils:3.0.0-beta.13")
    implementation("org.vineflower:vineflower:1.11.2")
    implementation("org.eclipse.jgit:org.eclipse.jgit:6.9.0.202403050737-r")
    implementation("org.slf4j:slf4j-simple:2.0.17")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

application {
    mainClass.set("xaero.src.Main")
}

tasks {
    test {
        useJUnitPlatform()
        maxHeapSize = "4G"
    }
}
