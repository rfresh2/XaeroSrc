# XaeroSrc Implementation Plan

## Goal
Build a pipeline that downloads, remaps (intermediary -> mojmap), decompiles, and versions Xaero’s Fabric mods (minimap, worldmap, xaerolib) across a user-defined version DAG, producing a git repo that mirrors the manual outputs in `reference/XaeroManualDecomp`.

## References Mapped
- `reference/GitCraft`: end-to-end pipeline for MC remap + decompile; reuse remap/decompile patterns and artifact layout.
- `reference/XaeroManualDecomp`: expected output structure and resource layout; use as golden reference for file organization.
- `reference/fabric-loom`: source for remapper/decompiler integration details (tiny-remapper + vineflower options).

## Proposed Architecture

1. **Domain Model & DSL**
   - Define `NodeSpec` (mcVersion, minimapVersion, worldmapVersion, xaerolibVersion?, parent?).
   - Enforce exactly one parent per node (root nodes have no parent), and allow multiple children.
   - Build a simple DSL in `Main` that collects a list of `NodeSpec`s and validates:
     - all parents exist
     - acyclic DAG (topological order)
     - required versions provided
   - Convert the DAG into an ordered execution plan per MC version branch.
   - For development/testing, seed with two nodes:
     - Node 1: MC `1.20.1`, Worldmap `1.40.8`, Minimap `25.3.7`, XaeroLib `1.1.0`
     - Node 2: MC `1.20.1`, Worldmap `1.40.10`, Minimap `25.3.9`, XaeroLib `1.1.0` (parent = Node 1)

2. **Artifact Store & Caching**
   - Create `artifacts/` with subfolders:
     - `artifacts/mc/` (client jars, metadata)
     - `artifacts/libs/` (MC libraries)
     - `artifacts/mappings/` (tiny mappings intermediary->mojmap)
     - `artifacts/mods/` (downloaded mod jars)
     - `artifacts/remapped/` (remapped jars)
     - `artifacts/decompiled/` (decompiled jars or exploded dirs)
   - Implement a `Downloader` with checksum support where available.

3. **Minecraft Metadata + Dependencies**
   - Fetch MC version manifest and version JSON.
   - Download client jar and all library artifacts.
   - Record dependency metadata for classpaths.

4. **Mappings (Intermediary -> Mojmap)**
   - Build or download tiny-v2 mappings for intermediary -> mojmap.
   - Use `mapping-io` to read Mojang mappings and intermediary mappings, then compose into a tiny-v2 file.
   - Follow GitCraft’s mapping handling patterns for caching and version-specific paths.

5. **Remap Pipeline (TinyRemapper)**
   - Implement a remap step modeled after GitCraft’s `RemapStep`:
     - Configure tiny-remapper with invalid LV handling and source filename rebuild.
     - Inputs:
       - MC client jar (for MC remap)
       - Xaero mod jars (for mod remap)
     - Classpath:
       - MC remap: MC libraries
       - XaeroLib remap: MC remapped jar + MC libraries
       - Minimap/Worldmap remap: MC remapped jar + MC libraries + XaeroLib remapped jar (if present)
   - Cache remapped outputs per version node.

6. **Decompile Pipeline (Vineflower)**
   - Implement decompile step modeled after GitCraft’s `DecompileStep`:
     - Use vineflower + loom’s `TinyJavadocProvider` (if desired).
     - Provide MC libraries on classpath.
     - Output to a jar or exploded dir for easy merge.

7. **Combine Outputs into Repo Working Tree**
   - For each node, create a staging directory that merges:
     - XaeroLib decompiled output (if any)
     - Minimap decompiled output
     - Worldmap decompiled output
   - Resolve collisions deterministically (e.g., prefer xaerolib last if it owns shared packages).
   - Inject Gradle template from `src/main/resources/gradle-template` with version substitutions.
     - Include Fabric API version per MC version (user-defined mapping).
   - Ensure final layout matches `reference/XaeroManualDecomp` (resources, mixins, `fabric.mod.json`, etc.).

8. **Git Repo Writer**
   - Initialize or open a target git repo.
   - Produce a branch per MC version.
     - Each branch is a linear history of Xaero mod versions for that MC version.
     - Branch base is a user-defined commit (via the DAG parent relation to a node in a prior MC version).
   - For each node in topological order:
     - Checkout the branch (create if first for that MC version, based on parent commit).
     - Write merged sources
     - Commit with message containing versions

9. **Validation & Parity Checks**
   - Provide an optional comparison step vs `reference/XaeroManualDecomp` for known versions:
     - File count, resource paths, and key entrypoints
   - Surface diffs in a report for quick inspection.

## Milestones
1. **Skeleton + DSL + DAG validation**
2. **Download + caching (MC + mods + mappings)**
3. **Remap pipeline**
4. **Decompile pipeline**
5. **Merge outputs + gradle template injection**
6. **Git repo writer with DAG commits**
7. **Validation tooling**
8. **Modrinth graph generation + pairing**

## Open Questions (Need Clarification)
1. Should the pairing window (currently 1 day) be configurable per MC version, or is a single global window acceptable?
2. For Modrinth filtering: should we consider only `release` version types, or allow `beta`/`alpha` for certain MC versions?

## Modrinth Graph Generation (New Feature)
1. **Fetch + Cache Modrinth Data**
   - Call Modrinth API for `xaeros-world-map` and `xaeros-minimap` versions.
   - Cache JSON under `artifact-store/modrinth/<project>/versions.json`.
   - Rate limit to 1 request/sec (soft limit), with an option to force refresh or require cache.
2. **Normalize + Filter Releases**
   - Filter by `game_versions` containing target MC version.
   - Filter by loader = `fabric`.
   - Filter by version type (default `release`).
3. **Pair Releases**
   - Combine worldmap + minimap releases that are within a 1-day window.
   - Walk in chronological order and create a “latest available pair” at each release event.
4. **Build Node Chains**
   - For each MC version, create a linear chain of nodes from paired releases.
   - Xaerolib is resolved later from bundled jars when present (not via Modrinth metadata).
5. **Cross-MC Branching**
   - For each MC version after the first, branch from the most recent node in the previous MC version that is at or before the new MC version’s first pair time.
6. **Pipeline Integration**
   - Convert generated nodes to `NodeSpec` list and feed into the existing pipeline.

## Resolved Inputs
- Fabric API version mapping (make this easy to extend):
  - MC `1.19.2` -> Fabric API `0.77.0`
  - MC `1.20.1` -> Fabric API `0.92.7`
  - MC `1.20.4` -> Fabric API `0.97.3`
  - MC `1.21.1` -> Fabric API `0.116.8`
- Output repo path:
  - Default `build/output`
  - Allow user to override inline in code (DSL in `Main`)
- Configuration storage:
  - Keep Fabric API mapping and output repo path inline in code for now (future JSON optional)
