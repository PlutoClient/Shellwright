# Shellwright

Generate Minecraft domes, ellipsoids and toroids with adjustable wall thickness. Inspect layers and export compressed Sponge v2 schematics locally.

**[Download the ZIP](https://github.com/PlutoClient/Shellwright/archive/refs/heads/main.zip)** · [Report a problem](https://github.com/PlutoClient/Shellwright/issues)

Extract the entire folder, then open **index.html** in a current desktop Chrome, Edge or Firefox. Keep **engine.js** beside it. The demo loads automatically. No server, game installation, sign-in or network connection is required. This is a companion tool, so it stays outside your mods folder.

## Generate a blueprint

1. Pick an open dome, ellipsoid or torus. Enter the bounding box dimensions in blocks. For a torus, the hole is a percentage of the outer horizontal diameter.
2. Choose wall thickness and a material. Generate to update the estimates and both exports. Stacks and 27-slot boxes round up. Preview colors show lighting and cuts, independently of material.
3. Use the layer slider or +/- buttons. **Cut at layer** hides everything above that level in the 3D preview only. The top-down view starts at X 0, Z 0 in the northwest. CSV gives every contiguous X run by Y and Z with inclusive endpoints.
4. **Save .schem** writes the entire model including air as a gzip-compressed [Sponge v2 schematic](https://github.com/SpongePowered/Schematic-Specification/blob/master/versions/schematic-2.md) with a two-entry local palette, offset zero and [Java 1.20.4](https://minecraft.wiki/w/Java_Edition_1.20.4) data version 3700. Use an editor that reads this format. Test in an empty area of a disposable copy. Pasting air can erase existing blocks.

## Geometry

Occupancy is sampled at voxel centers. Two distance sweeps count face-adjacent steps from air to create a shell. An open dome ignores the space beneath its base. Thin walls, extreme aspect ratios and small rings can leave gaps, disconnected blocks or empty layers. The dimensions specify a sampling grid, so the occupied span can be smaller. The tool does not check structural support or watertightness.

Maximum of 129 blocks per axis. Export contains no entities, block entities, biomes or modded blocks. Automated tests decode the compressed NBT independently. In-game import and third-party editor compatibility should be checked for your version.

## Development

The calculations live in `engine.js`. The page contains the interface and local export logic. Run the tests with Node.js 22 or newer from the extracted folder.

```sh
node --test test.cjs
```

When reporting a bug, include your browser, the steps and a small synthetic example. Keep private world data and third-party assets out of issues. Pull requests with a regression test are welcome.

MIT licensed. Independent project, unaffiliated with Mojang or Microsoft.
