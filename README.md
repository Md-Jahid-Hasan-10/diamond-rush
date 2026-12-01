# Diamond Rush

A tile-based puzzle-adventure game about exploring sunken temples. Original
game, original art, original levels. Built with Java 17+ and libGDX.

## Status

**Milestone 11 complete** - three real levels, each with three stages and a
boss at the end.

Press **PLAY** on the menu and you can walk around a real level, pick the
diamonds up off the floor, and watch the counter in the corner. The level
select screen lists the levels found in `assets/levels/`.

The first three levels are the ones the game is actually built around. Each of
them has three stages, and each stage teaches one thing in a room simple
enough to learn it in.

The first level, *The First Seal*, teaches the boss. Stage one is a plain
corridor with two diamonds and a checkpoint. Stage two is an antechamber where
the hammer lies on the floor next to a snake, so the player learns that the
hammer is what makes a snake killable. Stage three is the arena, and the
Guardian walks straight back and forth along one row. It takes three hits, so
it is the gentlest of the three fights.

The second level, *The Weeping Vault*, teaches the boulder as a plug. A pit is
a hole in the floor; a boulder pushed into one fills it with rubble, and the
rubble stays there even if the boulder is pushed on. So a boulder is a plug:
push it into the hole, push it on into the room beyond, and the floor you
left behind is a floor you can walk on. The arena this time has a route that
**turns a corner**, so the player has to work out which side of the Guardian
they are on and walk round to reach the other. Four hits.

The third level, *The Vault of the Last Light*, brings the mechanics together
rather than teaching one new thing. Stage one is keys and doors, stage two is
timed spikes with a snake patrolling the row above them, and stage three is a
wide arena whose route runs round **three** sides, so the player has to cross
the middle of the room to reach the open side of the Guardian. Five hits, and
it is the longest fight in the game.

The nine levels after them each introduce one mechanic on its own, so they
work as teaching levels. The fourth level, *The Vault of Locks*, introduces
keys and doors. Walk over a key and you pick it up - it appears in the HUD so
you can see what you are carrying. Walk into a door of the same colour and it
opens, using the key up. A door of the wrong colour stays shut. Levers open
gates, and a boulder can be pushed onto a lever the player cannot reach, which
is the one puzzle in the level that has to be solved with a rock.

The fifth level, *The Sunken Reliquary*, introduces checkpoints. A checkpoint
is a brazier. Walk onto one and it lights up, and from then on that is where
you start again if you die. Walk into a pit and the screen darkens, and a
moment later you are back at the last brazier you lit. The diamonds you
picked up after that brazier are gone, and they are back on the floor where
they were. The ones you had already banked are still in the counter.

The sixth level, *The Coil Sanctum*, introduces snakes and the hammer. A
snake walks a fixed path, back and forth or round a loop, and it kills you on
touch. The hammer is picked up by walking over it, and **Space** swings it at
the tile you are facing, which kills the snake in that tile. The hammer has to
recharge after a swing, so you cannot swing on every step - by the time it is
ready the snake has moved on. The hammer also breaks cracked walls, and a
boulder crushes a snake without any timing at all.

The seventh level, *The Tickstone Vault*, introduces spikes. Some are always
out and are simply part of the floor - walk on them and you die. The others
come out on a timer, and they **flash before they fire**, so the puzzle is
about timing rather than reflexes. Every timed spike in a stage shares one
clock, so a row of them goes up and down together and becomes a rhythm to
learn.

The eighth level, *The Tidewrought Halls*, introduces **exits**. A stage with
an exit is finished by walking onto it rather than by collecting every
diamond, which means the level author decides exactly where each room ends.
The exit glows, so you can find it from the far side of the room.

The ninth level, *The Guardian's Hall*, introduces the **Guardian of the
Deep**. It is a big armoured thing that walks a fixed route across the room.
While it is walking its stone plates are shut and the hammer bounces off
them. When it stops at a waypoint it opens up - its core glows - and only
then can you hurt it. The fight is not about swinging at the right moment, it
is about being standing in the right place, facing the right way, when the
Guardian stops. Its health bar sits at the top of the screen, and the exit is
barred with stone until it is dead.

Levels are now played in order. Finishing one unlocks the next, the level
select screen shows which levels are locked and your best score in the ones
you have played, and the game remembers all of it between sessions.

The save is keyed by the **name** of the level rather than its place in the
list, so renumbering the level files never moves a score onto the wrong
level. The one-time cost of that change is that a save from before it is
discarded rather than read, so a player who has already played has to start
from the first level again.


## Requirements

- **JDK 17 or newer** (the build targets Java 17; JDK 21 works fine)
- Nothing else. The Gradle wrapper downloads Gradle for you.

You do **not** need Gradle installed system-wide - always use `./gradlew`.

## Running the game

> **New here?** [HOWTO.md](HOWTO.md) is the guide for players - how to run the
> game, what every mechanic does, and where your save file lives.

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

### Making a game you can hand to someone

```bash
./gradlew :game:distZip
```

The result is `game/build/distributions/diamond-rush-0.0.1.zip`. Unzip it and
send it. It has no dependencies beyond the Java already on the machine, and it
runs on Linux, Windows and macOS from the same zip.

The zip has three folders and all three matter:

```
diamond-rush-0.0.1/
├── assets/     <- the levels and the fonts. Do not move these.
├── bin/        <- the start scripts
└── lib/        <- the code
```

Keep the folders together. The game looks for its level files and fonts in the
`assets` folder beside the `lib` folder that holds its code, so moving `lib/`
away from `assets/` stops it finding them. It does not matter which folder
you run it *from*.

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
| `game/src/main/java/.../render/KeyColours.java` | The colours a key or a door can be. |
| `game/src/main/java/.../render/Fonts.java` | Loads the two fonts. |
| `game/src/main/java/.../render/TileRenderer.java` | Draws the tile grid. |
| `game/src/main/java/.../render/CameraRig.java` | Follows the player, clamps to the stage, shakes. |
| `game/src/main/java/.../render/EntityRenderer.java` | Draws the boulders, and anything else that moves. |
| `game/src/main/java/.../render/Particles.java` | The dust and sparkles thrown up when something happens. |
| `game/src/main/java/.../ui/SkinFactory.java` | Builds the UI skin in code. |
| `game/src/main/java/.../input/InputRouter.java` | Turns key presses into game actions. |
| `game/src/main/java/.../screen/` | One class per screen (menu, game, pause, results). |
| `game/src/main/java/.../ui/Hud.java` | The diamond counter, the key inventory and the stage name. |
| `game/src/main/java/.../level/LevelCatalogue.java` | Finds and loads the level files. |
| `game/src/main/java/.../GameAssets.java` | Works out where the level files and fonts are. |
| `game/src/main/java/.../save/SaveStore.java` | Reads and writes the save file. |
| `game/src/main/java/.../save/SaveLocation.java` | Works out where the save file lives. |
| `core/src/main/java/.../level/LevelLoader.java` | Reads a level file into a `Level`. |
| `core/src/main/java/.../level/LevelFormat.java` | The vocabulary: tile characters and setting names. |
| `core/src/main/java/.../state/StageState.java` | Everything that changes while a stage is played. |
| `core/src/main/java/.../state/LevelRun.java` | The run through a whole level: which stage, and when each one ends. |
| `core/src/main/java/.../state/LevelResult.java` | How the level went: diamonds, time and deaths. |
| `core/src/main/java/.../state/CheckpointSnapshot.java` | The frozen picture of a stage taken at a checkpoint. |
| `core/src/main/java/.../entities/Boulder.java` | A boulder, and where it is right now. |
| `core/src/main/java/.../entities/Snake.java` | A snake, and where it is on its patrol path. |
| `core/src/main/java/.../entities/Hammer.java` | The hammer, and how long it has left to recharge. |
| `core/src/main/java/.../entities/SpikeTrap.java` | A timed spike, and which phase of its cycle it is in. |
| `core/src/main/java/.../entities/Boss.java` | The Guardian: where it is on its route, and whether its plates are open. |
| `core/src/main/java/.../level/BossSpec.java` | Where a boss starts and the waypoints it walks between. |
| `game/src/main/java/.../ui/BossBar.java` | The boss's health bar, at the top of the screen. |
| `core/src/main/java/.../state/DiamondCounter.java` | The two-counter diamond rule. |
| `core/src/main/java/.../save/SaveData.java` | What the game remembers: unlocked levels and best runs. |
| `core/src/main/java/.../model/StageGeometry.java` | Converts grid rows to world coordinates. |
| `core/src/main/java/.../GameConfig.java` | Every tunable number in one place. |
| `assets/levels/` | The level files, one `.txt` per level. |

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

## How the game works

The rules all live in `core`, and they are all covered by unit tests that run
without a graphics context. Here is what the game does so far.

### Boulders and pits

A **boulder** is a rock you can push. Walk into it and it rolls one tile in
the direction you were walking. Boulders roll slower than you do, so a boulder
reads as heavy.

A **pit** is a hole in the floor. Walking into one kills you.

The two fit together like this:

- A boulder pushed into a pit **fills it**. The hole becomes rubble, and
  rubble is ordinary ground you can walk on.
- The boulder keeps rolling if you keep pushing it, and **the rubble stays
  behind**. That is the trick: push the boulder into a hole to plug it, then
  push it on into the room beyond, and you have a floor where there was a hole.
- A boulder cannot be pushed into a **wall**, off the **edge of the stage**, or
  into **another boulder**. If it cannot move, you cannot move either - the
  boulder is in your way.
- A boulder pushed into an **enemy** crushes it. The enemy is gone and the
  boulder carries on.

A pit is written as a **space** in the grid, so a level with pits looks like
this, with the walls lining the rows up for you:

```text
@#############
#............#
#...... .....#   <- the hole
#......#.....#
#............#
#############
```

### Keys, doors, switches and gates

A **key** is picked up by standing on it. The player can carry several at
once, and the HUD shows what they are holding, in the colour of each key.

A **door** is opened by walking into it while holding a key of the same
colour. The key is **used up** when the door opens, so one key opens one
door. A door of a colour the player does not have stays shut, and the player
cannot walk through it.

A **switch** (a lever) is flipped by standing on it. A switch **latches**:
once it is on it stays on. That matters because a switch that toggled back and
forth could be turned *off* by a boulder the player could not push any
further, which would lock the level for good.

A **gate** is opened by the switch with the same name. A gate blocks the
player until it is open.

A **boulder** pushed onto a switch flips it too. That gives a level a puzzle
the player cannot solve on foot: put a lever somewhere the player cannot
reach, and the boulder becomes the key.

### Snakes and the hammer

A **snake** patrols a fixed path. It walks the path one tile at a time, and
there are two kinds of path:

- A **looping** path, where the last tile connects back to the first. The
  snake walks the same way round forever.
- An **open** path. The snake walks to the end, turns around and walks back.

A snake **kills the player on touch**. There is no way to walk past one, so
the player has to kill it first or wait for it to move on.

The **hammer** is the answer to a snake. It is picked up by walking over it,
and it kills a snake in the tile the player is facing. Press **Space** to
swing.

The hammer has a **cooldown**. After a swing it needs a while to recharge,
and the HUD says how long is left. That is what keeps a snake dangerous: by
the time the hammer is ready again, the snake has moved. The player has to
pick their moment rather than swinging on every step.

The hammer also **breaks a cracked wall**. A cracked wall is a wall that gives
way to a swing and leaves ordinary floor behind, so the hammer opens up routes
as well as killing snakes.

A **boulder** crushes a snake too, which gives a level a way past a snake
that the player does not have to time at all.

### Spikes and traps

A **spike** is a trap. There are two kinds, and they are written differently
in a level file:

- **Always on** (`^`). The spikes are part of the floor. The player steps onto
  them, and that kills them. There is no timing to it.
- **On a timer** (`%`). The spikes come out of the floor on a cycle. The tile
  is walkable, and it is only deadly while the spikes are actually out.

A timed spike has three phases, and the cycle repeats forever:

| Phase | What is happening | Is it deadly? |
|---|---|---|
| **Down** | The spikes are in the floor. | No |
| **Warning** | The spikes are about to come out. The tile flashes, faster and faster. | No |
| **Out** | The spikes are up. | Yes |

**The warning is the whole point.** A spike that appeared with no warning
would not be a puzzle, it would be an ambush. The warning turns it into a
timing problem: when do you walk through, and when do you wait?

The whole cycle is `SPIKE_PERIOD_TICKS` long, and the warning takes the last
`SPIKE_WARNING_TICKS` of it. Both numbers live in
`core/.../GameConfig.java`, like every other tunable in the game.

Every timed spike in a stage **shares the same clock**, so a row of them goes
up and down together. That makes a row of them a rhythm the player learns,
rather than a set of independent timers that have to be solved one at a time.

The spikes are part of the checkpoint snapshot too. A spike that was halfway
through its warning when the player died starts its warning again after the
respawn, rather than suddenly being out.

### Stages, exits and the save

A **level** is a list of **stages**, played one after the other. The player
walks out of one stage and straight into the next, with a fade to black
between them so the room does not appear to change shape.

There are two ways a stage can be finished:

- **Collect every diamond in it.** This is how the first seven levels work.
- **Walk onto the exit.** An exit is written as an `X` in the grid, and it
  glows so you can see it from across the room.

Having an exit means the level author decides where a room ends. That matters
when the last diamond is not where you want the player to stop - the eighth
level puts an exit in the middle of a room, so the player has to walk past it,
collect the last diamond and come back.

A stage with an exit is **not** finished until the player reaches it. The
diamonds in it still have to be collected, but collecting them all on their
own does not open the way out.

The diamonds of a stage are **banked** when the stage ends, so the last
diamond of a room is not lost on the way out. The HUD shows the running total
across the whole level, and the results screen shows the banked total, which
is what the player actually keeps.

When a level is finished, the results screen says how many diamonds were
found, how long it took and how many times the player died. It also says
whether the run was the player's best.

**The save file** remembers which levels are unlocked and the best run in
each one. It lives in the game's own folder in the operating system's per-user
application data area - `~/.local/share/diamond-rush` on Linux,
`%APPDATA%\diamond-rush` on Windows, and
`~/Library/Application Support/diamond-rush` on macOS - so it stays put even
if the player moves the game itself somewhere else. It is written to a
temporary name first and then moved into place - so a game that is killed
halfway through writing the save still has the old one rather than a
half-written one.

Reading the save is forgiving too. A save that cannot be read is treated as a
new game rather than a crash, and a save that cannot be written is dropped
without stopping the game. Neither should ever stop the player playing.

### The boss

The first boss is the **Guardian of the Deep**. It is written in a level file
with three settings:

```
boss=8,3
bossroute=8,3>14,3
bosshealth=3
```

`boss=` is where it starts. `bossroute=` is the list of waypoints it walks
between, with `>` between them - the same way a snake's path is written. The
route does not have to start at the boss; if it does not, the starting tile is
put at the front for you.

`bosshealth=` is how many hits it takes to kill the Guardian. It is optional
and defaults to four. The three real levels use three, four and five, so the
fights get harder as the game goes on without needing a second kind of boss.

The Guardian **walks its route back and forth**, so the same openings come
round again and again. Learn the rhythm and the fight stops being a scramble.

The whole fight is one rule: **the Guardian is armoured while it walks.**

- While it is moving, its stone plates are shut and the hammer bounces off
  them with a clang.
- When it arrives at a waypoint it stops and **opens up**. Its core glows,
  and for a short window the hammer can hurt it.
- Then it closes up again and sets off along the route.

So the player cannot hurt the boss at any moment they choose. The puzzle is
not "hit it four times", it is **"be standing in front of it, facing it, at
the moment it stops"**. And because the open window is shorter than the
hammer's cooldown, there is only one hit in each opening - the fight takes
one round per hit of health, and each one starts with the Guardian walking
back round to the waypoint you want.

A route can turn corners and can be as long as you like. The three real levels
use a straight route, an L-shaped one and a U-shaped one, and that is all the
difference between them: the same rules, a bigger fight.


The Guardian always **faces the way it is about to walk next**, including
while it is standing still with its plates open. That is what tells the
player which side to stand on: the boss opens up looking one way, and the
player has to be on that side to swing at it. If the boss turned around when
it stopped, the player would have to work out which side to be on every
single time.

The Guardian is **solid**. The player cannot walk through it, so it is a wall
that moves.

The exit of a boss stage is **barred with stone** while the Guardian lives,
and it is drawn differently - darker, with bars across it - so the player can
see that there is a way out and that it is not open yet. When the Guardian
dies, the exit opens and the player can walk out.

The boss's **health bar** sits at the top of the screen in the middle. It only
appears when there is a boss, so the other levels are not cluttered by it, and
it disappears once the boss is dead.

The boss is part of the **checkpoint snapshot** too: its health, its position
on its route, and how much of its open window was left are all recorded. A
Guardian that was already half dead when the player last touched a brazier is
still half dead after they come back from it.

### Diamonds

A diamond is picked up by standing on it, and it is counted once and once
only. The counter keeps **two** numbers: the diamonds collected since the last
checkpoint, and the diamonds banked before it. Dying loses the first number
and keeps the second, so a diamond can never be counted twice and a death can
never take away a diamond you had already banked.

### Checkpoints and dying

A **checkpoint** is a brazier. Walking onto one lights it - the brazier is
drawn cold before and lit after, so you can see at a glance whether a death
would cost you the whole stage or just the last few steps.

The first time the player stands on a checkpoint, the game takes a **snapshot**
of the whole stage: the player's position, the diamonds still on the floor,
the boulders, the snakes, the spikes, the hammer, the keys, which doors are
open, which switches are on. When the player dies, that snapshot is put back,
and the player wakes up at the checkpoint with the stage exactly as it was.

A snake is recorded by **where** it was, **how far along its path** it was,
and **which** snake it was. The path index matters because it decides which
way the snake walks next, and the identity matters because a snake killed
*after* the checkpoint must stay dead.

A timed spike is recorded by **which phase** it was in and **how many ticks**
were left in it, so a spike that was halfway through its warning starts its
warning again rather than suddenly being out.

A **boss** is recorded by **how much health it had left**, **which waypoint of
its route it was on**, and **how much of its open window was left**. A
Guardian that was already half dead when the player last touched a brazier is
still half dead after they come back from it, and the fight does not restart
from the beginning.

The snapshot is **immutable**. The live state carries on changing after the
checkpoint was reached, so if the snapshot shared those objects it would
change too, and there would be nothing left to restore. Everything mutable is
copied when the snapshot is taken.

Dying is not a punishment. It costs the player:

- the diamonds collected **after** the last checkpoint, which go back on the
  floor where they were,
- the keys they were carrying, which go back on the floor where they were,
- anything they had done to the stage since, such as opening a door or
  pushing a boulder.

It does **not** cost the player the diamonds they had already banked, so a
death can never take away something they had already earned.

If the player dies before reaching any checkpoint, they go back to the start
of the stage.

### How the rules talk to the screen

The rules never draw anything. When something happens during a tick they
record an **event** - `DIAMOND_COLLECTED`, `BOULDER_FILLED_PIT`,
`BOULDER_CRUSHED_ENEMY`, `KEY_PICKED_UP`, `DOOR_OPENED`, `SWITCH_FLIPPED`,
`GATE_OPENED`, `CHECKPOINT_REACHED`, `PLAYER_DIED`, `RESPAWNED` - and the
renderer decides what that should look like. A boulder landing shakes the
camera and throws up dust; picking up a diamond throws up sparkles. The rules
do not know that cameras or dust exist.

The events belong to the tick they happened in. The list is cleared at the
start of the next tick, so the renderer sees everything that happened during
the tick it is about to draw and nothing else.

## Adding a new level

Levels are plain text files in `assets/levels/`, one file per level. **To add
a level, drop a new `.txt` file into that folder.** The game finds the files
itself, sorts them by name, and the new level appears on the level select
screen. There is no list to edit and no code to change.

The sort is by the **number** in the file name, not by the name as text, so
`level2.txt` comes before `level10.txt`. Name your file with the number of
the place it should go in.

The levels are played in order, and finishing one unlocks the next. A level
that comes after an unfinished one is shown greyed out and cannot be played
until the one before it has been finished. That unlocking is remembered in the
save file, so a new level added to the folder is locked until the player
reaches it.

The save is keyed by the **name** of the level rather than its place in the
list. That means renumbering the level files never moves a saved score onto
the wrong level, and it is safe to rename a level file - but it does mean
that changing a level's `name=` does lose its score, because the save no
longer recognises it.


A level file has two parts: a grid of tiles, and a set of `key=value` settings.

```text
// The First Seal
name=The First Seal

@################
#..............#
#..............#
################

player=1,2
diamonds=6,4;8,4
```

### The grid

The grid is one line per row, one character per tile. The first row of each
grid starts with `@`, which marks where the grid begins - everything after it
on that line is the first row of tiles.

A second `@` starts a second stage, so one file can hold a whole level made
of several stages. Each stage has its own settings, and the settings belong to
the stage whose grid they follow. Settings may also be written *before* the
grid; the loader reads the whole file first and works out which settings
belong to which stage.

The characters are:

| Character | Tile |
|---|---|
| `#` | Wall |
| `.` | Floor (walkable) |
| *(space)* | Pit |
| `^` | Spikes, always out |
| `%` | Spikes, on a timer |
| `C` | Cracked wall (the hammer breaks it) |
| `/` | Gate, closed |
| `\|` | Gate, open |
| `D` | Door, closed |
| `E` | Door, open |
| `X` | Exit - the way out of the stage |

All the rows of a grid must be the same length.

**A word of warning about spaces.** A space is a pit, not padding, so the
spaces in a grid row are meaningful and the rows have to line up exactly. Two
things catch people out:

- A pit at the *start* of a row is a real pit, so leading spaces are kept.
- A pit at the *end* of a row is trimmed away, because a well formed grid
  always ends with a wall. Put a pit at the end of a row and it will vanish
  rather than appear.

The easiest way to keep the rows lined up is to let the walls at each end do
it: if every row starts with `#` and ends with `#`, and you count the tiles
between them, the rows will be the right length.

If the loader complains that the rows are not all the same length, it is
telling you the truth - one of the rows has one character too many or too
few.

### Positions

Positions are written `x,y` and always count from the **top left** of the
grid, the same way the grid is written. So the top-left tile is `0,0` and the
tile to its right is `1,0`.

Several objects at once are separated with `;`:

```text
diamonds=6,4;8,4;11,2
```

### The settings

| Setting | Meaning |
|---|---|
| `name=` | The name of the level, shown on the level select screen |
| `player=` | Where the player starts. Required. |
| `diamonds=` | Where the diamonds are |
| `boulders=` | Where the boulders start |
| `snakes=` | Where the snakes start, with their patrol paths |
| `keys=` | Keys, written `colour:x,y` |
| `doors=` | Doors, written `colour:x,y` |
| `switches=` | Switches, written `name:x,y` |
| `gates=` | Gates, written `name:x,y` - the name links a switch to its gate |
| `checkpoints=` | Where the checkpoints are |
| `hammer=` | Where the hammer is |
| `boss=` | Where the boss is |
| `bossroute=` | The waypoints the boss walks between, with `>` between them |
| `bosshealth=` | How many hits the boss takes. Defaults to 4. |
| `exit=` | Where the exit is |

The exit is usually written as an `X` in the grid, which is easier to see
than a setting. If you write it as a setting instead, the setting wins. A
stage with no exit is finished by collecting every diamond in it.

A snake's path is written after its start position, with `>` between the
tiles. If the path returns to its starting tile the snake walks in a loop; if
it does not, the snake walks back and forth along the path.

```text
snakes=6,3:6,3>7,3>8,3>7,3
```

The **boss's route** is written the same way, with `>` between the waypoints.
It does not have to start at the boss's starting tile - if it does not, the
starting tile is put at the front of the route for you.

```text
boss=8,3
bossroute=8,3>14,3
```

### Colours and names

A key and a door are named after their colour, and the game knows these
names: `red`, `blue`, `green`, `yellow`, `purple`, `orange`, `white` and
`black`. The key on the floor, the door it opens and the icon in the HUD all
use the same colour.

A name the game does not recognise still works - it falls back to gold - so a
level can use a colour the game has never heard of without breaking. A
**switch** and its **gate** are linked by sharing a name, and that name can be
anything at all:

```text
keys=red:4,1
doors=red:12,1
switches=lever1:3,3
gates=lever1:10,3
```

The doors and gates in the settings are the ones that count. The grid tile
underneath is corrected to match, so you do not have to draw the door in the
grid as well.

### Comments

Anything after `//` is a comment and is ignored. Note that it is **two**
slashes, not one: a single `#` is the wall character, and cutting comments at
a single character would cut every wall row in half.

### Checking your work

The level files that ship with the game are covered by
`core/src/test/.../SampleLevelsTest.java`, which loads every one of them and
fails the build if a file is broken. That catches typos such as a ragged grid
or a diamond placed off the edge of the map, before a player ever reaches the
level.

A broken file is easy to spot. An **unsolvable** file is not, so the puzzles
have their own tests. `core/src/test/.../BoulderPuzzleTest.java` plays the
boulder stages, `core/src/test/.../LockPuzzleTest.java` plays the key, door,
switch and gate stages, `core/src/test/.../CheckpointPuzzleTest.java` plays
the checkpoint stages and checks that dying puts the player back where they
should be, `core/src/test/.../SnakePuzzleTest.java` plays the snake and hammer
stages, `core/src/test/.../SpikePuzzleTest.java` plays the spike stages, and
`core/src/test/.../ExitPuzzleTest.java` plays the stages that have exits.
Each one drives the real rules with a scripted list of moves and checks that
every diamond ends up collected. If you change a puzzle and break it, the build
fails and tells you which stage stopped working.

The spike and snake puzzles have to wait as well as move, because their hazards
are on a clock. Their helpers wait for the right moment before walking, rather
than assuming the player can go whenever it likes.

The **boss** has the same problem, and the same answer.
`core/src/test/.../level/BossLevelTest.java` plays the whole of the Guardian's
Hall - all three stages - and fights the boss to the end, checking that the
exit stays barred until it is dead and opens afterwards.
`core/src/test/.../state/BossFightTest.java` covers the rules around the
fight, and `core/src/test/.../entities/BossTest.java` covers the boss on its
own. The boss puzzle waits for the Guardian to **open at a particular
waypoint**, not merely to open, because the player has to be standing on the
right tile when it does.

The **three real levels** are checked by their own tests as well.
`core/src/test/.../level/CampaignLevelsTest.java` checks that each of them
has three stages, a boss in the last one, a checkpoint in every stage and a
hammer in the arena, and that the bosses get harder and their routes get
longer as the levels go on.
`core/src/test/.../level/BossCampaignTest.java` fights all three of them, one
hit at a time, waiting for each opening the way a player has to.
`game/src/test/.../level/LevelOrderTest.java` checks that the level files come
out in the order a player meets them, which is the thing that goes wrong if
the files are sorted as plain text.

**When you edit a puzzle, update the scripted moves in the same commit.** The
scripted moves are the only proof the puzzle is still solvable.

The rules that hold a level together have their own tests as well.
`core/src/test/.../LevelRunTest.java` checks that a run moves on to the next
stage at the right moment and that the diamonds add up across the whole
level, and `core/src/test/.../SaveDataTest.java` checks that the save
survives a trip through text and that a damaged line does not break it.

The **built game** is checked too, so a packaging mistake cannot slip
through. `game/src/test/.../GameAssetsTest.java` checks that the game can
find its levels and fonts from the folder it is run from,
`game/src/test/.../BuiltGameTest.java` opens the finished zip and checks that
it really does contain every level, both fonts and both start scripts, and
`game/src/test/.../UnpackedGameTest.java` unpacks that same zip into the
layout a player gets and checks the game finds its files in it, from the
`lib` folder and with the working directory set somewhere else entirely.
`game/src/test/.../SaveLocationTest.java` pins down where the save file
lives, so the guide cannot start telling players the wrong place.

## Roadmap

| Milestone | Contents |
|---|---|
| 1 | **Done** - project setup, procedural art pipeline, code-built UI skin, main menu |
| 2 | **Done** - grid, tiles, player movement, camera, first playable screen |
| 3 | **Done** - level loading from data files, diamonds, the diamond counter |
| 4 | **Done** - boulders, pits, and the puzzles they make |
| 5 | **Done** - keys, doors, switches and gates |
| 6 | **Done** - checkpoints and respawn |
| 7 | **Done** - snakes and the hammer |
| 8 | **Done** - spikes and traps |
| 9 | **Done** - stages, exits, the results screen, level select and saving progress |
| 10 | **Done** - the Guardian of the Deep: the boss, its health bar, and a barred exit |
| 11 | **Done** - three real levels, each with three stages and a boss, and a save keyed by level name |
| 12 | Menus, HUD and the polish pass |
| 13 | Packaging a runnable jar |

## Credits and licences

The game itself is released under the [MIT Licence](LICENSE).

See [CREDITS.md](CREDITS.md) for the licence of every third-party asset. All
art and audio in this project is either generated by our own code or free to
use with no restrictions. Nothing is copied from any existing game.

## Notes for contributors

- Keep `core` free of libGDX imports. If you need a graphics type in the
  rules, put it in `game` instead.
- Put new tunables in `core/.../GameConfig.java` rather than inline.
- Comment *why* something is done, not *what* the code does.
- Rules are tested in `core/src/test/`. The `core` module has no libGDX
  dependency, so those tests run fast and never open a window.
