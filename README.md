# Ponder Harness

Render a registered Ponder storyboard at named ticks in a real Minecraft client. Use this to inspect a caption anchor, camera angle, reveal or occluded block while editing the owning mod. No production mod, pack install, graphics mock or shared save required.

## First capture

Use JDK 17, Python 3 (checksum-pinned Gradle wrapper bootstrap), network access for the initial Forge setup, and a desktop with OpenGL. On headless Linux use Xvfb, xauth and Mesa software GL:

```sh
./gradlew test
xvfb-run -a env LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null ./gradlew runClient -Pout=build/baseline
```

On a desktop omit `xvfb-run -a env LIBGL_ALWAYS_SOFTWARE=1 ALSOFT_DRIVERS=null`. First-time dependency setup can take several minutes; subsequent runs may use `--offline` with populated caches. Versions: Minecraft 1.20.1, Forge 47.4.13, Ponder 1.0.91, Flywheel 1.0.5 and Kotlin for Forge 4.11.0. This uses Ponder implementation APIs; other versions are not qualified.

Open `build/baseline/sheet.png`. `tick-20.png` and `tick-60.png` are full-resolution frames. `stage.txt` shows top/front projections, X/Z slices at each Y, and a block-state palette **before** storyboard instructions. `result.json` identifies the item, scene, schematic resource, duration, language keys, actual GUI scale, dimensions and captured ticks. Its presence in a **new** output directory marks a complete capture; partial PNGs alone do not.

## Edit → render → compare

1. In the editable example, [Demo.kt](src/main/kotlin/bc/ponder/Demo.kt) links `minecraft:bricks` to `ponder:debug/scene_1` and calls `title("anchor", …)`. Registration item, schematic ID and scene ID are three different things. The schematic comes from Ponder; [en_us.json](src/main/resources/assets/ponder_harness/lang/en_us.json) owns the captions.
2. Move the first `pointAt` to a different block. Rerun with `-Pout=build/revised` (a directory that does not already exist).
3. Compare the same instant, without resizing either frame:

```sh
./gradlew compareBeat -Pbefore=build/baseline -Pafter=build/revised -Ptick=20
# build/revised/compare-20.png
```

For motion, request consecutive ticks (up to 64 per run). For example in Bash, `-Pticks="$(seq -s, 15 34)" -Pout=build/motion`. With GraphicsMagick, `gm convert -delay 5 -loop 0 build/motion/tick-{15..34}.png build/motion/clip.gif` gives a 20 fps scene-tick flipbook. Sparse beat sheets are not real-time video.

## Preview another mod

Rebuild the mod in **its own repository**. Put its trusted, reobfuscated Forge JAR and any required dependency JARs into a dedicated local directory. Do not add Minecraft, Forge, KFF, Flywheel or Ponder again. `previewMods` indexes local jars by SHA-256 for ForgeGradle remapping, so a rebuilt jar with the same filename is a new input. JARs execute in the client; **this is not a security sandbox**. Do not point it at an unreviewed pack or publish other people's jars.

Example with Kaleidoscope Cookery 1.6.0 for Forge 1.20.1:

```sh
./gradlew runClient -PpreviewMods=/path/to/preview-jars \
  -Pitem=kaleidoscope_cookery:pot -Pscene=kaleidoscope_cookery:pot \
  -Pticks=35,70 -Pout=build/wok
```

Find the item in the owner's `addStoryBoard` registration, follow its callback to `scene.title`, and check the language file under `assets/<mod>/lang`. The harness selects by **both** item and scene; an unknown scene on a valid item reports the available IDs. Use 1–64 strictly increasing ticks in `1..scene duration`, up to 72000. Captions are visible in the frames; the manifest's numbered localization entries are a reference, not a per-tick OCR transcript.

## Isolation and limits

- Runs in `build/client`, creates a new randomly named flat single-player save, and stops after the last capture. Never pass a world path. `./gradlew clean` removes local saves **and captures** under `build`; copy evidence elsewhere before cleaning. Use separate checkouts for simultaneous previews.
- The UI runs its real timeline and holds each requested tick until a rendered frame is read. Same tick does not mean identical pixels across GPUs, animation partial ticks or mod configurations. Compare only matching scene, item, GUI scale and dimensions.
- `runClient` fails on reused output, missing completion or a six-minute client timeout. Inspect `build/client/logs/latest.log` if a dependency fails, a mod opens its own startup screen, or compilation of a storyboard fails. The standard Gradle `test` task is separate from this graphical check.
- Direct-opening the scene verifies rendering, **not** a player's item/key path, gameplay mechanics, accessibility or multiplayer. This is an authoring tool, not pack qualification.

Harness source: AGPL-3.0-or-later (see [LICENSE](LICENSE)); Gradle startup scripts are Apache-2.0. Minecraft, mods, upstream schematics and generated screenshots are not distributed here.
