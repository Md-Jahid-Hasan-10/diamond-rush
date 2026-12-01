# How to play Diamond Rush

A tile-based puzzle-adventure game about exploring sunken temples. You walk
around rooms, solve small puzzles, pick up diamonds and fight a very old
guardian at the bottom of each vault.

---

## The short version

- **Arrow keys** or **WASD** to walk. You move one tile at a time.
- **Space** to swing the hammer.
- **Esc** or **P** to go back to the menu.
- Walk over a **diamond** to pick it up.
- Walk over an **exit** to finish a room.

That's the whole game. Everything else is one of those things with a twist.

---

## Running the game

### The easy way — the built game

If you have a copy of the built game, unzip it and run the start script:

| Platform | What to run |
|---|---|
| Linux | `./bin/diamond-rush` |
| Windows | `bin\diamond-rush.bat` |
| macOS | `./bin/diamond-rush` |

The game opens in a 1280×720 window.

The unzip has three folders, and all three matter:

```
diamond-rush-0.0.1/
├── assets/     <- the levels and the fonts. Do not move these.
├── bin/        <- the start scripts
└── lib/        <- the code
```

**Keep the folders together.** The game looks for its level files and fonts
next to its code, so moving `bin/` or `lib/` away from `assets/` will stop it
finding them. It does not matter which folder you run it *from* — you can
double-click the start script from anywhere and it will still find its files.

### From source

You need **Java 17 or newer** and nothing else. Gradle comes with the
project.

```bash
./gradlew :game:run
```

That compiles the game and starts it. The first build takes a minute while
Gradle downloads libGDX; after that it is quick.

### Building a game you can hand to someone

```bash
./gradlew :game:distZip
```

The result is `game/build/distributions/diamond-rush-0.0.1.zip`. Unzip it and
send it. It has no dependencies beyond the Java that is already on the
machine, and it works on Linux, Windows and macOS from the same zip.

To make a `.tar` instead of a `.zip`, run `./gradlew :game:distTar`.

### Running the tests

```bash
./gradlew test
```

The rules live in the `core` module and are tested without a graphics
context, so **the tests never open a window**. They also never touch your
real save file.

Some tests check the built game, so build it first:

```bash
./gradlew :game:distZip && ./gradlew test
```

---

## Your first five minutes

1. Press **PLAY** on the menu. You start in *The First Seal*.
2. Walk right. There are diamonds on the floor. Walk over one and it is
   yours.
3. Keep going until you reach a glowing **exit**. Walk onto it and the room
   ends.
4. The next room starts. Some of them have a puzzle in them.

The counter in the top-left shows your diamonds. The HUD also shows how many
diamonds the level has in total, so you always know whether you have missed
any.

---

## The rules

### Walking

You move one tile per key press. The game is turn-based on a grid, so there
is no running and no diagonal movement. Holding a key does not repeat the
movement — press again for the next step.

### Diamonds

Walk over a diamond to pick it up. They are the main thing you are collecting,
and the counter in the corner is trying to help you get all of them.

### The two-counter rule

This is the one rule worth knowing properly.

The counter keeps **two** numbers: the diamonds you have picked up since your
last checkpoint, and the diamonds you had banked before it.

- **Dying** loses the diamonds from since the last checkpoint. They go back
  on the floor where they were.
- The **banked** diamonds are safe. They stay in the counter forever.

So you never lose a diamond you had already banked, and you can never count
one twice. The HUD tells you which situation you are in — look at the small
text under the counter.

### Checkpoints

A **checkpoint** is a brazier. Walk onto one and it lights up. From then on,
that is where you start again if you die. The diamonds you picked up after
that brazier are gone, but the ones you had banked are still yours.

Every stage has at least one checkpoint, so you never lose a whole level to
one mistake.

### Exits

A room with an **exit** is finished by walking onto it. The exit glows, so
you can see it from across the room. You do *not* have to collect every
diamond to leave — but the level tells you at the end how many you found.

---

## The things that can kill you

### Pits

A **pit** is a hole in the floor. Step into one and you die. They are hard
to miss — they are just gaps in the ground.

### Spikes

Two kinds:

- **Always-out spikes** are simply part of the floor. Stand on them and you
  die.
- **Timed spikes** flash a moment before they fire. Watch the flash, then
  cross quickly. Every timed spike in a room shares one clock, so a row of
  them goes up and down together and becomes a rhythm to learn.

### Snakes

A **snake** walks a fixed path, over and over. Touch one and you die. It is
armoured, so walking into it does not kill it.

### The Guardian

The **Guardian of the Deep** is the boss. It is a big armoured thing that
walks a fixed route across the room.

- While it is **walking**, its stone plates are shut and the hammer bounces
  off them with a clang.
- When it **stops at a waypoint**, it opens up — its core glows — and for a
  short window the hammer can hurt it.

So you cannot hurt it whenever you like. The puzzle is not "hit it four
times", it is **"be standing in front of it, facing it, at the moment it
stops"**.

It always faces the way it is about to walk next, even while it is standing
still with its plates open. That is how you know which side to stand on.

You need the **hammer** before you can hurt it at all, and the exit stays
barred with stone until the Guardian is dead.

---

## The things you can use

### The hammer

Picked up by walking over it. **Space** swings it at the tile you are
facing.

It will:

- kill a **snake** in the tile you are facing
- break a **cracked wall**, leaving ordinary floor behind
- hurt the **Guardian**, but only while it is open

It has a **cooldown**. After a swing it needs a while to recharge, and the
HUD counts it down. By the time it is ready, the snake has usually moved on.
That is the whole puzzle — you cannot swing on every step.

### Boulders

A boulder is a rock you can push by walking into it. It is how you fill a
pit.

A boulder pushed into a pit fills it with rubble, and **the rubble stays
there** even if the boulder is pushed on. So a boulder is a plug: push it
into the hole, push it on into the room beyond, and the floor you left behind
is a floor you can walk on.

A boulder also crushes a snake, with no timing at all, and it can be pushed
onto a lever you cannot reach.

### Keys and doors

A **key** is picked up by walking over it and appears in the HUD so you can
see what you are carrying. Walk into a door of the same colour and it opens,
**using the key up**. A door of the wrong colour stays shut.

### Switches and gates

A **switch** is a lever. Flipping it opens the **gate** with the same name.
A switch **latches**: once it is on, it stays on.

### Cracked walls

A cracked wall gives way to a hammer swing and leaves ordinary floor behind.

---

## The twelve levels

Finishing a level unlocks the next one. The level select screen shows which
levels you have unlocked and your best score in each.

| # | Level | What it teaches |
|---|---|---|
| 1 | **The First Seal** | The Guardian. A corridor, an antechamber, then a straight-patrolling boss. |
| 2 | **The Weeping Vault** | The boulder as a plug. The boss turns a corner. |
| 3 | **The Vault of the Last Light** | Everything at once. The boss walks a U. |
| 4 | **The Vault of Locks** | Keys, doors, switches and gates. |
| 5 | **The Sunken Reliquary** | Checkpoints and respawning. |
| 6 | **The Coil Sanctum** | Snakes and the hammer. |
| 7 | **The Tickstone Vault** | Spikes and traps. |
| 8 | **The Tidewrought Halls** | Exits — where a room ends. |
| 9 | **The Guardian's Hall** | The Guardian on its own. |
| 10 | **Ashen Gate** | A plain room, to start from. |
| 11 | **Hollow Vault** | Boulders and pits. |
| 12 | **The Sunken Cistern** | The boulder puzzle again, the other way round. |

Levels one to three are the ones the game is built around: each has three
stages, and each stage teaches one thing in a room simple enough to learn it
in. The nine after them each teach one mechanic on its own, so they work as
practice.

---

## Your save file

The game remembers which levels you have unlocked and your best run in each
one. It is written when you finish a level and read when the game starts.

It lives in the game's own folder in your machine's per-user application
data area. That folder is created the first time the game writes a save:

| Platform | Where |
|---|---|
| Linux | `~/.local/share/diamond-rush/diamondrush.save` |
| Windows | `%APPDATA%\diamond-rush\diamondrush.save` |
| macOS | `~/Library/Application Support/diamond-rush/diamondrush.save` |

The save is **not** written next to the game itself, so moving or deleting
the game folder does not throw your progress away.

The save is keyed by the **name** of the level, not by its number, so
renumbering the level files never moves your score onto the wrong level.

To wipe your progress, delete that file. The game treats a missing or
unreadable save as a new game rather than as a crash, so deleting it is
always safe.

---

## If something goes wrong

**"Font not found at fonts/..."**
The `assets` folder is missing or has been moved. It has to sit next to the
`bin` and `lib` folders.

**"No levels folder at 'levels'"**
Same problem — the `assets` folder is not where the game expects it. It has
to sit beside the `lib` folder that holds the game's own code.

**The game says it cannot find its files**
It looks for the `assets` folder in this order: the folder you are running
the game from, the `assets` folder beside that, and the `assets` folder
beside the `lib` folder the code is in. If none of those have it, the folder
has been moved out of the game.

**The window is the wrong size or has black bars**
The game is designed for 16:9. Resize the window to match, or leave it.

**Nothing happens when I press a key**
Click on the game window first to give it focus.

**The game will not start and says Java is not found**
The game needs **Java 17 or newer**. Check with `java -version`.

---

## For people who want to make levels

Levels are plain text files in `assets/levels/`, one file per level. Drop in
a new `.txt` file and the game finds it by itself — there is no list to edit
and no code to change. The full format is documented in the
[README](README.md#adding-a-new-level).
