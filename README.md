# Primal Pottery

Shape clay on a wheel.

NeoForge covers 1.20.6, 1.21.1, and 26.3. Fabric covers 26.3. Stonecutter keeps their Minecraft integration in `src/`, written for 26.3. The Java 8 library in `core/` owns the pottery profile, classification, dimensions and paint.

`./gradlew collectJars` collects the Stonecutter loader jars in `build/libs/<version>/`.

## Forge painted-pot preview

The Forge previews for 1.12.2 and 1.20.1 support one fired vessel per block. Use `/give @p primalpottery:pottery` for a flower-painted jug. Place it, reload the world and harvest it in survival to recover the profile and paint. Both versions use the same disc list and 16 × 16 face pattern. The template editor, wheel and firing recipes are later milestones.

| Target | Build | Output |
|---|---|---|
| Forge 1.20.1 · Java 17 game | From the root, run `./gradlew :forge:build` with the modern Gradle JDK. | `forge/build/libs/` |
| Forge 1.12.2 · Java 8 game | From `legacy/forge-1.12.2/`, set `JAVA_HOME` to a JDK 8 and run `./gradlew build`. | `legacy/forge-1.12.2/build/libs/` |

Use `gradlew.bat` on Windows. The Forge directories each contain their own block, saved-data and baked-model adapters. Both compile against the same checkout of `core/` and include it in their production jar.
