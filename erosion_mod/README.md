# RuneVision Erosion Mod

A Minecraft Fabric mod implementing advanced terrain erosion based on Rune Skovbo Johansen's Phacelle Noise-based erosion shader.

## About

This mod creates natural-looking valleys and ridges using the erosion technique from:
- https://blog.runevision.com/2026/03/fast-and-gorgeous-erosion-filter.html
- https://www.youtube.com/watch?v=gsJHzBTPG0Y

Unlike other terrain generation mods that focus on realism, this mod specifically implements the **RuneVision erosion filter** - a fast, GPU-inspired algorithm that creates beautiful, natural-looking gully systems and ridge patterns that look especially stunning at long render distances with mods like Distant Horizons.

Think of this as an alternative to JJThunderToTheMax, but with more natural valley formations derived from the stacked faded gullies approach.

## Features

- **Phacelle Noise-based erosion**: Creates organic gully patterns aligned with terrain slopes
- **Stacked octaves**: Multiple layers of gullies at different scales for rich detail
- **Ridge map generation**: Identifies creases and ridges for natural water drainage patterns
- **Configurable parameters**: Adjust erosion strength, detail, rounding, and more
- **Vanilla-compatible**: Works with vanilla biome generation and structure placement

## Requirements

- Minecraft 1.21.4
- Fabric Loader 0.16.0+
- Fabric API
- Java 21+

## Installation

1. Install [Fabric Loader](https://fabricmc.net/use/)
2. Download Fabric API and place it in your `mods` folder
3. Download `runevision-erosion-{version}.jar` and place it in your `mods` folder
4. Launch Minecraft with the Fabric profile

## Configuration

Configuration options are available in the source code. Future versions will include a config file for runtime adjustment of:

- `erosionScale`: Overall scale of the erosion effect
- `erosionStrength`: Magnitude of erosion
- `erosionGullyWeight`: Weight of gully features (0 = sharp peaks, 1 = full gullies)
- `erosionDetail`: Detail level (lower = restricts high-frequency gullies to steep slopes)
- `ridgeRounding` / `creaseRounding`: Rounding of ridges and creases
- `erosionOctaves`: Number of gully layers
- `erosionLacunarity`: Frequency multiplier between octaves
- `erosionGain`: Magnitude multiplier between octaves

## Building from Source

```bash
./gradlew build
```

The built JAR will be in `build/libs/`.

## License

This project is licensed under the Mozilla Public License 2.0 (MPL-2.0).

## Credits

- Original erosion technique by **Rune Skovbo Johansen**
- Derived from earlier versions by Clay John and Fewes
- Implementation for Minecraft by this mod

## Links

- [Original Shader Blog Post](https://blog.runevision.com/2026/03/fast-and-gorgeous-erosion-filter.html)
- [YouTube Explanation](https://www.youtube.com/watch?v=gsJHzBTPG0Y)
- [Shadertoy Demo](https://www.shadertoy.com/view/sf23W1)
