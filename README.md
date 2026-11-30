# Diamond Rush

A tile-based puzzle-adventure game about exploring sunken temples. Original
game, original art, original levels. Built with Java 17+ and libGDX.

<!-- Replace this paragraph once the game actually has levels. -->

## Status

**Milestone 2 complete** - the grid, the player, the camera and the first
playable screen.

Press **PLAY** on the menu and you can walk around a stone room. The
character slides smoothly from tile to tile, the camera follows and stops at
the edges of the stage, and the walls cast shadows onto the floor.

## Requirements

- **JDK 17 or newer** (the build targets Java 17; JDK 21 works fine)
- Nothing else. The Gradle wrapper downloads Gradle for you.

You do **not** need Gradle installed system-wide - always use `./gradlew`.

## Running the game

```bash
./gradlew :game:run
```

The window opens at 1280x720 showing the main menu. Press **PLAY** to start
playing.

### Controls

| Key | Action |
|---|---|
| Arrow keys or WASD | Move one tile |
| Space | Swing the hammer |
| Esc or P | Pause / back to the menu |

## Building

```bash
./gradlew build
```

This compiles all three modules and runs the unit tests.

### The three modules

| Module  | What it holds | Can it be tested without graphics? |
|---------|---------------|------------------------------------|
| `core`  | All the game rules: grid, tiles, player, boulders, snakes, keys, doors, switches, checkpoints, the boss, level loading, save data | **Yes** - it has no libGDX dependency at all |
| `game`  | The libGDX client: rendering, input, menus, sound | No - it needs a graphics context |
| `tools` | Developer-only tools (TexturePacker, Hiero). Never shipped to players. | No |

The `core` module is deliberately kept free of libGDX. That is what makes it
possible to write fast unit tests for the rules without opening a window.

```bash
./gradlew :core:test        # just the rules
./gradlew :game:test        # just the procedural art tests
./gradlew test              # everything
```

The tests never open a window. The `game` module tests paint textures on the
CPU through `Pixmap` and read the pixels back, so they run in a normal
terminal with no display attached.

## How the graphics work

This is the part of the project that is designed to be cheap to change, so it
is worth understanding before you add anything.

### One rule

> **No file other than `Assets.java` may refer to a texture file by name.**

Every renderer asks the `Assets` class for art by a *semantic* name:

```java
assets.diamond();     // not  assets.load("diamond.png")
assets.stoneWall();
assets.player();
```

`Assets` decides what that name looks like. Right now it paints the art in
code with `Pixmap`, so the project ships with almost no image files and still
looks like a game rather than a wireframe.

Later, when you draw real sprites, you drop PNGs into `assets/tiles/`, pack
them into an atlas, and change **only `Assets.java`** to prefer the atlas over
the procedural fallback. Nothing else in the codebase changes.

### Where everything lives

| Path | Purpose |
|---|---|
| `game/src/main/java/.../render/Assets.java` | The art seam. The only file that loads art. |
| `game/src/main/java/.../render/Palette.java` | Every colour in the game, in one place. |
| `game/src/main/java/.../render/Fonts.java` | Loads the two fonts. |
| `game/src/main/java/.../render/TileRenderer.java` | Draws the tile grid. |
| `game/src/main/java/.../render/CameraRig.java` | Follows the player, clamps to the stage, shakes. |
| `game/src/main/java/.../ui/SkinFactory.java` | Builds the UI skin in code. |
| `game/src/main/java/.../input/InputRouter.java` | Turns key presses into game actions. |
| `game/src/main/java/.../screen/` | One class per screen (menu, game, pause, results). |
| `core/src/main/java/.../model/StageGeometry.java` | Converts grid rows to world coordinates. |
| `core/src/main/java/.../GameConfig.java` | Every tunable number in one place. |

### How the game loop works

The rules and the rendering run on two different clocks, and that split is
what makes the game feel right.

**The rules run on a fixed tick.** Every `GameConfig.TICK_SECONDS` (a
sixtieth of a second) the world advances by one tick, no matter how fast the
computer is. A snake moves on the same tick on a slow laptop as on a fast
one, so the game is deterministic.

**The renderer draws between ticks.** After each tick, the renderer knows how
far through the next tick it is - that number is called `alpha`, from 0 to 1.
It then draws the player part way between the tile they were on and the tile
they are on:

```java
float tileX = Interpolation.linear.apply(previous.x(), current.x(), alpha);
```

That single line is the difference between a character that hops from tile
to tile and one that glides. `Player` keeps both positions for exactly this
reason.

**The camera has its own viewport.** The world is drawn through its own
camera, so the camera can shake, scroll and zoom without ever moving the
menu or the HUD.

### Two coordinate systems, one converter

The grid counts rows from the top; the world counts upwards from the bottom.
Mixing them up mirrors the whole stage, which is hard to spot by eye. So the
conversion lives in `core`'s `StageGeometry` class, where it is unit tested,
rather than being spread through the renderers.

### Why the UI skin is built in code

The usual libGDX way to style a UI is a `skin.json` file plus a font atlas.
Every key in the JSON has to match a name exactly, and when one does not, the
widget renders as an invisible black box with no error message.

`SkinFactory` builds the same skin in Java instead. There is nothing to
mismatch, and no extra files to keep in sync. When you later want a richer
look, you can swap the `NinePatch` drawables for atlas regions and the widget
code will not change.

### Adding your own art later

1. Draw your sprites as PNGs and put them in `assets/tiles/`.
2. Run `./gradlew :tools:packAtlas` to build `assets/atlases/tiles.atlas`.
3. Open `game/src/main/java/.../render/Assets.java` and make the `art(...)`
   method prefer the atlas region when one exists.

The accessor names (`diamond()`, `stoneWall()`, ...) stay the same, so no
renderer needs to change.

## Adding a new level

Levels will be plain text files in `assets/levels/`, one per level. The format
will be documented here once Milestone 3 introduces the loader. The short
version of the plan:

- A grid of characters, one character per tile
- A set of `key=value` lines listing objects and their positions
- A set of rules linking objects (which switch opens which gate)

The format is designed to be edited by hand in a plain text editor, and it is
readable by `core` without any external library.

## Roadmap

| Milestone | Contents |
|---|---|
| 1 | **Done** - project setup, procedural art pipeline, code-built UI skin, main menu |
| 2 | **Done** - grid, tiles, player movement, camera, first playable screen |
| 3 | Level loading and diamonds |
| 4 | Boulders and pits |
| 5 | Keys, doors, switches and gates |
| 6 | Checkpoints and respawn |
| 7 | Snakes and the hammer |
| 8 | Spikes and traps |
| 9 | Stages, levels, level select, saving progress |
| 10 | Boss |
| 11 | Three real levels |
| 12 | Menus, HUD and the polish pass |
| 13 | Packaging a runnable jar |

## Credits and licences

See [CREDITS.md](CREDITS.md). All art and audio in this project is either
generated by our own code or free to use with no restrictions. Nothing is
copied from any existing game.

## Notes for contributors

- Keep `core` free of libGDX imports. If you need a graphics type in the
  rules, put it in `game` instead.
- Put new tunables in `core/.../GameConfig.java` rather than inline.
- Comment *why* something is done, not *what* the code does.
- Rules are tested in `core/src/test/`. The `core` module has no libGDX
  dependency, so those tests run fast and never open a window.
