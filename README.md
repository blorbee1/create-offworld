# Create Offworld

Open this directory in IntelliJ IDEA as a Gradle project. Select JDK 21 for
the project and Gradle JVM, select the Gradle wrapper, then reload all Gradle
projects. Choose Offworld Bundled Client, Server or Data Gen to run all three
source mods together. The three Pneumatics configurations use Create alone
with its required libraries.

Run from PowerShell at the repository root. Each client runs until closed.

```powershell
.\gradlew.bat --version
.\gradlew.bat projects tasks --all
.\gradlew.bat clean build
.\gradlew.bat runOffworldClient
.\gradlew.bat runPneumaticsClient
.\gradlew.bat runPneumaticsServer
.\gradlew.bat runOffworldServer
.\gradlew.bat runOffworldData
.\gradlew.bat runPneumaticsData
# Optional packaged JAR test outside the six IDE runs
.\gradlew.bat -PtestBundle runBundledClient
```

Gradle resolves the versions in gradle.properties. Offworld's extractAeronautics
task downloads the Modrinth bundle and exposes its three nested JARs for
compilation and IDE sync. Only the outer Aeronautics bundle goes on the runtime
classpath. Sable supplies Veil and Companion. No manual libs folder is needed.

Each NeoForge project compiles its sibling common/src/main/java directly and
includes common/src/main/resources and generated/<modid> at the repository root.
Registrate merges additional translations from each mod's
common/src/main/resources/assets/<modid>/lang/default/default.json.
Run data generation before building after changing translations.
Edit offworld_version for Offworld, Cosmos and the wrapper, and
pneumatics_version for Pneumatics. Runtime dependency ranges are independent
properties in gradle.properties.
Keep loader-specific code and metadata under neoforge/src/main. The Cosmos
project hosts the complete development runs because it depends on Offworld,
which depends on Pneumatics. Run directories are isolated under runs/.

The distribution is offworld-bundled/build/libs/offworld-bundled-<version>.jar.
Install it alongside Create, Sable and Create Aeronautics. Avoid installing
loose copies of its three nested mods. Aeronautics 1.3.3 requires Create 6.0.10
even though the project metadata allows Create 6.0.9.
