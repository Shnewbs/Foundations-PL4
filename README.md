# Foundations PL4 - Minecraft 26.4.1 - 0.2a-port.2

Standalone NeoForge alpha port. Requires NeoForge 26.4.1.5-beta or newer for 26.4.1, and Java 25.

Build and test with `bash gradlew build runGameTestServer`. The release workflow runs
the offline regressions and all 213 registered native tests before publishing the
target-specific JAR, source JAR, source ZIP and checksums from the exact tag.

Use only the JAR for this exact Minecraft version, on both client and server. Back up
worlds before upgrading. No Sonar Core or MCMultiPart runtime dependency is required.
See the [release notes](docs/releases/0.2a-port.2.md) for what has and has not been
tested, and the [field guide](docs/FIELD_GUIDE.md).
