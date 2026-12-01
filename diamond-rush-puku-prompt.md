# Prompt for puku-cli: Temple puzzle-adventure game (Diamond Rush style)

Copy everything below the line into puku-cli.

---

## Role and working style

You are helping me build a single-player, tile-based puzzle-adventure game in Java. I am a beginner-level Java developer (I know Java, OOP and basic GitHub), so:

- Work in small milestones. After each milestone, stop, tell me what you built, how to run it, and wait for my approval before continuing.
- Before writing any code, first propose a short plan (project structure, libraries, milestone list) and wait for my approval.
- Keep the code simple and readable. Add short comments that explain *why*, not just *what*. Prefer plain OOP classes over clever tricks.
- After each milestone, give me one small exercise I can do myself to extend it.
- Make a git commit after each milestone with a clear message.
- Explain any command you run and any library you add.
- When a design decision is marked "ask me" below, stop and ask me before implementing it.

## The game

The game is an adventure through ancient temples. It is inspired by the genre of the old Java phone game Diamond Rush, but it must be an **original game**: your own code, your own name, story, characters, levels, and placeholder or self-drawn graphics and sounds. Do not copy any code, art, music, sound or level layout from any existing game.

> **Note (later addition):** the game is now released publicly under the MIT
> Licence. The originality requirement above still holds — everything in this
> project is our own work, and the only third-party assets are two
> SIL Open Font Licence fonts, recorded in `CREDITS.md`.

### Structure
- The game has several **levels** (temples).
- Each level is divided into several **stages** (sections of the temple).
- Between stages there are **checkpoints**.
- The **last stage of every level is a boss arena**. Defeating the boss finishes the level and unlocks the next one.
- If the player dies, they do **not** restart from the beginning of the level. They respawn at the **last checkpoint they reached**.

### Core mechanics

All movement is tile to tile on a grid, with smooth animation between tiles.

1. **Diamonds:** collectible. Show a counter. Each level records how many diamonds were collected out of the total. Diamonds collected after a checkpoint are restored if the player dies and respawns, so they cannot be counted twice. Diamonds collected before the checkpoint stay collected.
2. **Boulders:** the player can push a boulder one tile at a time into an empty tile. A boulder cannot be pushed into a wall, another boulder or an enemy (ask me whether boulders should crush enemies). A boulder pushed into a pit fills it and makes a safe floor tile.
3. **Pits and spikes:** falling into a pit or stepping on active spikes kills the player. Spikes can be always-on, or switch on and off on a timer.
4. **Keys and doors:** a key opens a matching locked door and is used up. Support different key colors.
5. **Switches and gates:** stepping on a switch (or pushing a boulder onto it) opens or closes gates, for puzzles.
6. **Hammer:** a pickup the player finds in the temple. With it, the player can swing at the tile they are facing. A hammer hit **kills a snake**. (Ask me whether the hammer should also break cracked walls.)
7. **Snakes:** enemies that patrol a fixed path or walk back and forth. They kill the player on touch. Without the hammer the player must avoid them. With the hammer, the player can kill them.
8. **Checkpoints:** a tile or object that the player walks onto. Reaching it saves the current state of the stage (position, diamonds, keys, items, which doors are open). Show a clear visual change when it is activated.
9. **Boss:** a larger enemy in the last stage of each level. Ask me for the design of the first boss before building it. Propose 2 or 3 simple options, for example a boss that follows a movement pattern and can only be hurt in a certain moment, or one that is hurt by boulders or hammer hits. A boss has a health bar. Before the boss arena there is always a checkpoint, so dying to the boss does not send the player back far.
10. **Level complete:** after the boss dies, an exit opens. Walking onto it ends the level and shows a result screen (diamonds collected out of total, and time).

### Later features (only after the core is solid and I approve)
- More enemy types (for example a spider that moves on a timer, a fire trap, a rolling boulder trap).
- Special items that give abilities (for example a tool to cross water or break certain blocks).
- Ice tiles (sliding), teleporters, or water.
- Sound effects and music (self-made or free-license, with the license noted).
- Simple in-game story text between levels.

## Technical requirements

- **Language and build:** Java 17 or newer, Gradle, with a multi-module layout:
  - `core`: all game rules and data (grid, tiles, player, boulders, snakes, keys, doors, switches, checkpoints, boss, level loading, save data). No libGDX code in here, so it can be unit tested.
  - `game`: the libGDX desktop client (rendering, input, menus, sound).
  - Keep the code ready for an Android version later, but do not build it until I ask.
- **Game loop:** the `core` update runs on a fixed tick. Rendering interpolates between ticks so movement looks smooth.
- **Levels as data:** store levels in files, not code, so I can design levels without changing Java. Propose a simple format first (for example JSON or plain text with a character per tile), and consider the free Tiled map editor for later. A level file must define:
  - the stages and their grids (wall, floor, pit, spikes, and so on)
  - object positions (player start, diamonds, boulders, snakes and their paths, keys, doors, switches, gates, hammer, checkpoints, boss, exit)
  - the rules that link objects (which switch opens which gate, which key opens which door)
- **Save system:** save progress (unlocked levels, best diamond count per level) to a local file. Do not save mid-stage except through checkpoints.
- **Respawn:** implement checkpoint saving as a snapshot of the stage state, so respawning is an exact restore. Write unit tests for this.
- **Testing:** unit tests for the `core` rules, especially:
  - boulder pushing (blocked by walls, boulders and enemies; fills pits)
  - key and door logic
  - switch and gate logic
  - checkpoint save and restore (diamonds, doors, positions)
  - hammer versus snake
  - spike timing
  - level completion
- **Graphics:** start with colored rectangles and simple shapes for everything. Do not spend time on art until the gameplay works. Make it easy to swap in my own sprites later (one place that loads textures). Add a camera that follows the player and scrolls over larger stages.
- **Controls:** arrow keys or WASD to move, Space to swing the hammer, Esc for the pause menu. Keep input handling separate so touch controls can be added later.
- **Configuration:** put game constants (tile size, step time, spike timing, snake speed) in one config class.
- **Level editor help:** include at least a README section that explains how to add a new level.

## Milestones (stop and wait for my approval after each)

1. **Plan and setup:** propose the plan, then create the Gradle multi-module project, a README, and a working "hello window" in the game module.
2. **Grid and player movement:** the grid, tiles (floor, wall), the player moving tile to tile, with unit tests. Render it with colored rectangles and a following camera.
3. **Level loading and diamonds:** load a level from a file, collect diamonds, show the counter.
4. **Boulders and pits:** pushing rules, pits filled by boulders, with tests. Include two small sample puzzles.
5. **Keys, doors, switches and gates:** with tests and a sample puzzle that uses them all.
6. **Checkpoints and respawn:** snapshot and restore, death handling, with tests.
7. **Snakes and the hammer:** patrol movement, killing the player on touch, the hammer pickup and swing, with tests.
8. **Spikes and other traps:** timed spikes and any extra trap I approve.
9. **Stages and levels:** multiple stages in one level, checkpoints between them, the level result screen, a level select screen, and saving progress.
10. **Boss:** ask me for the design first, then build the boss, its health bar, and the level exit.
11. **Make three real levels:** design Level 1 to 3 with a gentle difficulty curve (each new mechanic first appears in a very simple room), each with 3 stages and a boss.
12. **Menus, HUD and polish:** main menu, pause menu, HUD, simple sound effects.
13. **Packaging:** a runnable jar with clear instructions for my friends. Ask me whether I also want an Android version, and if so, plan it as a separate milestone.

## Definition of done for every milestone

- The project builds and runs from a clean checkout with the documented commands.
- Unit tests pass.
- The README explains how to run what exists so far.
- You list any shortcuts or known problems honestly, so I can decide what to fix.

Start now with milestone 1: show me the plan only. Do not write code yet.
