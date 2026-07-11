# XaeroSrc

Generates a git repository of decompiled Xaero mod sources across Minecraft versions: Forge 1.12.2 and Fabric releases.

Forge 1.12.2 output uses ForgeGradle, Forge `14.23.5.2864`, Java 8, and MCP stable mappings. Its first generated release is the base commit for generated Fabric branches.

## Quick Start
- Configure nodes in `src/main/java/xaero/src/Main.java`
- Run: `./gradlew run`

## Tests
Local/offline integration tests (default):
- `./gradlew test`

Enable real-download integration tests:
- `XAEROSRC_RUN_NETWORK_TESTS=true ./gradlew test`
- or `./gradlew test -Dxaerosrc.runNetworkTests=true`

## Cache
Artifacts are cached in `artifact-store/`
