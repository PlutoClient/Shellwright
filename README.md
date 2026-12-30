# Shellwright · Fabric

**[Download Shellwright-1.0.0+mc1.21.1.jar](https://github.com/PlutoClient/Shellwright/raw/refs/heads/main/downloads/Shellwright-1.0.0+mc1.21.1.jar)** · [Report a bug](https://github.com/PlutoClient/Shellwright/issues) · [Original browser edition](BROWSER.md)

Client-side mod for **Minecraft Java Edition 1.21.1**, Java 21. Install [Fabric Loader](https://fabricmc.net/use/installer/) 0.16.14 or newer, then place this JAR and [Fabric API 0.116.5 for 1.21.1](https://maven.fabricmc.net/net/fabricmc/fabric-api/fabric-api/0.116.5+1.21.1/fabric-api-0.116.5+1.21.1.jar) in your instance's `mods` directory. Launch the Fabric profile. No installation on the server is needed.

In a world, type **`/shellwright`** in chat or assign **Open Shellwright** in Options → Controls → Key Binds → Miscellaneous. The shortcut starts unbound. The slash command is registered on the client. Use the wheel or arrow buttons to scroll. **Folder** opens the local `shellwright/` directory under the instance root, where exports are written with unique filenames.

![Shellwright screen in Minecraft Java 1.21.1](preview.png)

## Using the mod

Design a shell, inspect the layer plan, then export a compressed Sponge v2 schematic or CSV. This tool does not place or replace world blocks.

Type a shape, width, height, depth, wall thickness, material and optional torus hole percentage. Press **Build**. Examples:

```text
dome 47 21 47 1 stone_bricks
ellipsoid 39 21 33 2 glass
torus 55 13 55 solid oxidized_copper 45
```

Switch between the approximate column preview and exact layer view with **3D / 2D**. Change Y with the two step buttons. The northwest corner is X 0, Z 0. Row endpoints are inclusive. **.schem** and **Rows CSV** export the entire last generated shape.

Dimensions 3–129. Wall 1–64, or solid/0. Hole 10–80 percent. Materials: stone_bricks, smooth_quartz, glass, deepslate_tiles, prismarine, yellow_concrete, oxidized_copper, sea_lantern. Thickness uses six-direction voxel distance. Extreme settings can leave disconnected blocks. Uses a two-block palette with data version 3700 for compatibility with the original exporter. **The schematic includes air.** Test in an empty area of a spare world before pasting.

## Verification and development

SHA-256 of the prebuilt mod:

```text
5d54892a5fa75f56c983008d15ebe30e7bb445eb8ce4039f462d7cfc3ff00f3e
```

The published JAR was compiled with Java 21 and remapped from Yarn names to Fabric intermediary with Tiny Remapper. The repository also includes a Loom build for development. With JDK 21 and Gradle 8.12, run `gradle build` for the remapped JAR under `build/libs` and `gradle runClient` for a development client. Use the regular JAR, not the sources archive.

Run the Java checks independently from the repository root with a JDK:
```sh
javac -encoding UTF-8 -d build/checks src/main/java/dev/plutoclient/shellwright/Core.java src/test/java/dev/plutoclient/shellwright/Checks.java
java -ea -cp build/checks dev.plutoclient.shellwright.Checks
```

This independent community mod is MIT licensed. It is not affiliated with Mojang or Microsoft. Keep private world data and third-party assets out of bug reports.
