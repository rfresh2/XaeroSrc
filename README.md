# XaeroSrc

Generates a git repository of decompiled Xaero mod sources across Minecraft versions: Forge 1.12.2 and Fabric releases.

## Quick Start
- `./gradlew run --args="--repo-config=repo-config.json"`

## Tests
Local/offline integration tests (default):
- `./gradlew test`

Enable real-download integration tests:
- `XAEROSRC_RUN_NETWORK_TESTS=true ./gradlew test`
- or `./gradlew test -Dxaerosrc.runNetworkTests=true`

## Cache
Artifacts are cached in `artifact-store/`
