# XaeroSrc

The goal of this project is to create a Git repository tracking the changes across a set of Minecraft ("MC") mods, for the fabric loader.

The mods are:
1. Xaero's Minimap ("minimap")
2. Xaero's Worldmap ("worldmap")
3. XaeroLib ("xaerolib")

These mods have versions across multiple MC versions and mod loaders.

In this case we are only concerned with the Fabric mod loader, across a predetermined set of MC versions.

## Problem

These mods are not distributed with source code.

But we are able to download and decompile the jar files.

The jars are not obfuscated, but they are "remapped" into "intermediary". 

"intermediary" is a defined and provided by Fabric.

But our goal is to remap the jars back to "mojmap" (Mojang Mappings)

Remapping can be performed with tools provided by Fabric.

## Input Data Model

The output of this program is a git repository, which can be modeled as a DAG.

The inputs to this program will define how the DAG should be shaped.

A node in this DAG is specified from the following user inputs:
1. minecraft version
2. minimap version
3. worldmap version
4. xaerolib version (can be none in certain cases)
5. Parent node(s)

The user input should be provided as Java code in this repository's entrypoint, as a sort of DSL 

## Data Sources

### Minecraft Client Jar

MC is distributed as an obfuscated jar (this may change for future MC versions)

It will need to be downloaded and remapped to mojmap.

### Minecraft Dependencies

MC depends on various external libraries, which also need to be downloaded.

Mojang provides an API to query for the list of dependencies and their download links

### Xaero Mod Jars

The Xaero mod jars will need to be downloaded from a website, Modrinth.

Modrinth has a maven compatible API:

`https://api.modrinth.com/maven/maven/modrinth/xaeros-minimap/fabric-${minecraft_version}-${minimap_version}/xaeros-minimap-fabric-${minecraft_version}-${minimap_version}.jar`
`https://api.modrinth.com/maven/maven/modrinth/xaeros-world-map/fabric-${minecraft_version}-${worldmap_version}/xaeros-world-map-fabric-${minecraft_version}-${worldmap_version}.jar`

XaeroLib must be downloaded from a separate Maven repository:

`https://maven.2b2t.vc/xaero/xaero/lib/xaerolib-fabric-${minecraft_version}/${xaerolib_version}/xaerolib-fabric-${minecraft_version}-${xaerolib_version}.jar`

## Jar Remapping

Fabric provides tools for remapping jars, these are already provided in this project's build script.

Remapping requires all dependencies to be on the classpath.

So, remapping sometimes needs to be performed in a sequence of steps down a dependency graph.

More info can be seen in the `reference/GitCraft` repository.

## Java Decompilation

Use the vineflower decompiler. It is already provided in thie project's build script.

Decompilation takes a Jar as input, and outputs a directory of the source files.

Our goal is to combine the outputs of each Xaero mod input jar's decompilation.

## References

These are examples that can be referenced for guidance.

Do NOT edit any files contained within, only read.

### GitCraft (`reference/GitCraft`)

This project is very similar to this project.

Its output is the remapped and decompiled MC client.

This project can copy much from GitCraft, but must extend it for the Xaero mod dependencies.

### XaeroManualDecomp (`reference/XaeroManualDecomp`)

This is a manually version of this project.

I have been manually decompiling the mods and building the git repository.

The outputs of the XaeroSrc project should essentially match the outputs of XaeroManualDecomp

### fabric-loom (`reference/fabric-loom`)

This is the source code of the Gradle plugin provided by Fabric.

We cannot use the Gradle plugin for XaeroSrc, but it can provide examples for how to use the remapping and decompiling tools.
