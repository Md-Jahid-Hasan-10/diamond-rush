package com.diamondrush.core.state;

import com.diamondrush.core.entities.Boulder;
import com.diamondrush.core.entities.Boss;
import com.diamondrush.core.entities.Hammer;
import com.diamondrush.core.entities.Player;
import com.diamondrush.core.entities.Snake;
import com.diamondrush.core.entities.SpikeTrap;
import com.diamondrush.core.level.SnakeSpec;
import com.diamondrush.core.level.Stage;
import com.diamondrush.core.model.Direction;
import com.diamondrush.core.model.Grid;
import com.diamondrush.core.model.Pos;
import com.diamondrush.core.model.Tile;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Everything that changes while a stage is being played.
 *
 * <p>The stage data from the level file says where things <i>start</i>. This
 * class says where they <i>are</i>. Keeping the two apart means a stage can
 * be replayed from the beginning without reloading the file, and it means
 * the snapshot for a checkpoint only has to record the things that moved.
 */
public final class StageState {

    private final Stage stage;
    private Grid grid;

    private final Player player;

    /** Diamonds that are still lying on the floor. */
    private final Set<Pos> remainingDiamonds = new LinkedHashSet<>();

    /** The boulders, and where they are right now. */
    private final List<Boulder> boulders = new ArrayList<>();

    /** Where the snakes are right now. */
    private final List<Snake> snakes = new ArrayList<>();

    /**
     * The timed spikes, and what phase each one is in.
     *
     * <p>There is one trap for every {@code SPIKES_TIMED} tile in the grid.
     * They all share the same clock, so they all go out together.
     */
    private final List<SpikeTrap> spikeTraps = new ArrayList<>();

    /**
     * The hammer, and where it is lying.
     *
     * <p>The hammer starts on the floor at {@code stage.hammer()} and moves
     * into the player's hands when they walk over it.
     */
    private final Hammer hammer = new Hammer();

    /**
     * Where the hammer is on the floor, or null if it is not on the floor.
     *
     * <p>Once the player picks it up this is null, and it goes back to the
     * starting tile when the player dies.
     */
    private Pos hammerOnFloor;

    /** Which checkpoints the player has reached. */
    private final Set<Pos> activatedCheckpoints = new LinkedHashSet<>();

    /** Key colours the player is carrying. */
    private final List<String> heldKeys = new ArrayList<>();

    /**
     * The keys still lying on the floor, and where they are.
     *
     * <p>A key is removed from here when the player picks it up, and put
     * back when the player dies, so the same key can be picked up again.
     */
    private final Map<String, Pos> keysOnFloor = new LinkedHashMap<>();

    /**
     * Which switches have been flipped, and whether they are on or off.
     *
     * <p>A switch latches: once it is on it stays on. A switch that toggled
     * back and forth could be turned off by a boulder the player could not
     * push any further, which would lock the level.
     */
    private final Map<String, Boolean> switchStates = new LinkedHashMap<>();

    /** Door colours that have been opened. */
    private final Set<String> openDoors = new LinkedHashSet<>();

    /** Gate ids that have been opened. */
    private final Set<String> openGates = new LinkedHashSet<>();

    /** True once the boss has been beaten. */
    private boolean bossDefeated;

    /**
     * The boss, if the stage has one.
     *
     * <p>The boss is null in a stage with no boss. The rules for fighting it
     * live in this class, so the renderer only has to read the boss and draw
     * it.
     */
    private final Boss boss;

    /**
     * True once the player has stood on the exit.
     *
     * <p>The stage is finished at that point. The flag is separate from the
     * player's position so that the exit stays reached for the rest of the
     * stage, even if the player walks back off it.
     */
    private boolean reachedExit;

    /** The diamond counter. */
    private final DiamondCounter diamonds = new DiamondCounter();

    /**
     * The state of the stage as it was when the player last reached a
     * checkpoint.
     *
     * <p>This is what the player goes back to when they die. It is null
     * until the first checkpoint is reached, which means dying before then
     * sends the player back to the start of the stage.
     */
    private CheckpointSnapshot checkpoint;

    /**
     * True when the player has died and has not been respawned yet.
     *
     * <p>The stage stops moving while this is true, so the renderer can play
     * the death animation before the player is put back.
     */
    private boolean dead;

    /** Ticks since the stage began, used for the level timer. */
    private int ticksElapsed;

    /**
     * What happened on the last tick that the renderer wants to react to.
     *
     * <p>The rules do not draw anything, so they report events like "a
     * boulder landed in a pit" and the renderer decides what that should look
     * like. That keeps the rules free of graphics.
     */
    private final List<Event> events = new ArrayList<>();

    /** The things that can happen during a tick. */
    public enum Event {
        /** A boulder was pushed into a pit, filling it. */
        BOULDER_FILLED_PIT,
        /** A boulder rolled into an enemy and crushed it. */
        BOULDER_CRUSHED_ENEMY,
        /** The player stepped onto a diamond. */
        DIAMOND_COLLECTED,
        /** The player picked up a key. */
        KEY_PICKED_UP,
        /** The player used a key on a door. */
        DOOR_OPENED,
        /** A switch was flipped, by the player or by a boulder. */
        SWITCH_FLIPPED,
        /** A gate was opened by its switch. */
        GATE_OPENED,
        /** The player reached a checkpoint for the first time. */
        CHECKPOINT_REACHED,
        /** The player died. */
        PLAYER_DIED,
        /** The player was put back at the last checkpoint. */
        RESPAWNED,
        /** The player picked the hammer up. */
        HAMMER_PICKED_UP,
        /** The player swung the hammer. */
        HAMMER_SWUNG,
        /** The hammer killed a snake. */
        SNAKE_KILLED,
        /** The hammer broke a cracked wall. */
        WALL_BROKEN,
        /** The player tried to swing but the hammer was still recharging. */
        HAMMER_NOT_READY,
        /** The player stepped onto the exit, so the stage is finished. */
        STAGE_COMPLETE,
        /** The hammer hurt the boss. */
        BOSS_HURT,
        /** The hammer bounced off the boss's closed plates. */
        BOSS_BLOCKED,
        /** The boss opened up, so it can be hurt for a short window. */
        BOSS_OPENED,
        /** The boss ran out of health, so the exit is now open. */
        BOSS_DEFEATED
    }

    public StageState(Stage stage) {
        this.stage = stage;
        // The stage's grid is the *starting* layout. The state owns a copy
        // of it, because the rules change the grid as the game is played -
        // a door opens, a pit gets filled. If the state shared the stage's
        // grid, a second play of the same stage would start with the doors
        // already open, and a checkpoint snapshot would have nothing to
        // restore.
        this.grid = stage.grid().copy();
        this.player = new Player(stage.playerStart());
        this.remainingDiamonds.addAll(stage.diamonds());
        for (Pos pos : stage.boulders()) {
            boulders.add(new Boulder(pos));
        }
        for (int i = 0; i < stage.snakes().size(); i++) {
            this.snakes.add(new Snake(stage.snakes().get(i), i));
        }
        // One trap for every timed spike tile in the starting grid. The
        // traps are found from the grid rather than the level settings,
        // because the tile itself is what says "there is a timed spike here".
        for (int y = 0; y < this.grid.height(); y++) {
            for (int x = 0; x < this.grid.width(); x++) {
                Pos pos = new Pos(x, y);
                if (this.grid.tileAt(pos) == Tile.SPIKES_TIMED) {
                    spikeTraps.add(new SpikeTrap(pos));
                }
            }
        }
        this.hammerOnFloor = stage.hammer();
        for (String id : stage.switches().keySet()) {
            switchStates.put(id, Boolean.FALSE);
        }
        this.keysOnFloor.putAll(stage.keys());
        // The boss is built from the stage's own spec, so a stage with no
        // boss simply has none. The health comes from the spec too, so a
        // level can make its boss tougher or easier to beat.
        if (stage.hasBoss()) {
            this.boss = new Boss(stage.bossSpec(), stage.bossSpec().maxHealth());
        } else {
            this.boss = null;
        }
    }

    public Stage stage() {
        return stage;
    }

    public Grid grid() {
        return grid;
    }

    public Player player() {
        return player;
    }

    public DiamondCounter diamonds() {
        return diamonds;
    }

    /** The diamonds still lying on the floor. */
    public Set<Pos> remainingDiamonds() {
        return Collections.unmodifiableSet(remainingDiamonds);
    }

    /** The boulders, and where they are right now. */
    public List<Boulder> boulders() {
        return Collections.unmodifiableList(boulders);
    }

    /** Where the snakes are right now. */
    public List<Snake> snakes() {
        return Collections.unmodifiableList(snakes);
    }

    /** The snake on a particular tile, or null if there is none there. */
    public Snake snakeAt(Pos pos) {
        for (Snake snake : snakes) {
            if (snake.position().equals(pos)) {
                return snake;
            }
        }
        return null;
    }

    /**
     * The timed spikes, and what phase each one is in.
     *
     * <p>The renderer reads this to draw each spike in the right state: flat
     * in the floor, flashing when it is about to fire, or out.
     */
    public List<SpikeTrap> spikeTraps() {
        return Collections.unmodifiableList(spikeTraps);
    }

    /**
     * The timed spike on a particular tile, or null if there is none there.
     */
    public SpikeTrap spikeTrapAt(Pos pos) {
        for (SpikeTrap trap : spikeTraps) {
            if (trap.position().equals(pos)) {
                return trap;
            }
        }
        return null;
    }

    /**
     * True if the tile at a position is deadly right now.
     *
     * <p>A pit and an always-on spike always kill. A timed spike only kills
     * while it is out, so the trap has to be asked.
     */
    public boolean isDeadly(Pos pos) {
        if (!grid.contains(pos)) {
            return false;
        }
        Tile tile = grid.tileAt(pos);
        if (tile.isAlwaysDeadly()) {
            return true;
        }
        if (tile.isTimedSpike()) {
            SpikeTrap trap = spikeTrapAt(pos);
            return trap != null && trap.isOut();
        }
        return false;
    }

    public Set<Pos> activatedCheckpoints() {
        return Collections.unmodifiableSet(activatedCheckpoints);
    }

    public List<String> heldKeys() {
        return Collections.unmodifiableList(heldKeys);
    }

    /**
     * The keys still lying on the floor, and where they are.
     *
     * <p>The renderer draws these. A key the player is carrying is not in
     * here, because it is not on the floor any more.
     */
    public Map<String, Pos> keysOnFloor() {
        return Collections.unmodifiableMap(keysOnFloor);
    }

    /** The colour of the door at a position, or null if there is no door there. */
    public String doorColourAt(Pos pos) {
        for (Map.Entry<String, Pos> entry : stage.doors().entrySet()) {
            if (entry.getValue().equals(pos)) {
                return entry.getKey();
            }
        }
        return null;
    }

    /** The name of the switch at a position, or null if there is no switch there. */
    public String switchAt(Pos pos) {
        for (Map.Entry<String, Pos> entry : stage.switches().entrySet()) {
            if (entry.getValue().equals(pos)) {
                return entry.getKey();
            }
        }
        return null;
    }

    public Map<String, Boolean> switchStates() {
        return Collections.unmodifiableMap(switchStates);
    }

    public Set<String> openDoors() {
        return Collections.unmodifiableSet(openDoors);
    }

    public Set<String> openGates() {
        return Collections.unmodifiableSet(openGates);
    }

    public boolean hasHammer() {
        return hammer.isHeld();
    }

    /** The hammer, so the renderer can draw it and the HUD can show it. */
    public Hammer hammer() {
        return hammer;
    }

    /**
     * Where the hammer is lying on the floor, or null if the player is
     * holding it or the stage has no hammer.
     */
    public Pos hammerOnFloor() {
        return hammerOnFloor;
    }

    public boolean bossDefeated() {
        return bossDefeated;
    }

    /**
     * The boss, or null if the stage has none.
     *
     * <p>The renderer reads this to draw the boss and to fill in the health
     * bar. The rules for fighting it are in this class, so the renderer never
     * has to decide whether a swing lands.
     */
    public Boss boss() {
        return boss;
    }

    /** True when the stage has a boss. */
    public boolean hasBoss() {
        return boss != null;
    }

    /**
     * True when the exit of this stage is sealed.
     *
     * <p>A stage with a boss keeps its exit shut until the boss is dead, so
     * the player cannot walk out without fighting. A stage with no boss is
     * never sealed.
     */
    public boolean isExitSealed() {
        return boss != null && !bossDefeated;
    }

    /**
     * True once the player has stood on the exit.
     *
     * <p>A stage with no exit never reaches it, and is finished by collecting
     * every diamond instead.
     */
    public boolean hasReachedExit() {
        return reachedExit;
    }

    /** Ticks since the stage began. */
    public int ticksElapsed() {
        return ticksElapsed;
    }

    /**
     * The things that have happened since the last tick.
     *
     * <p>The list is cleared at the start of each tick, so the renderer sees
     * everything that happened during the tick it is about to draw.
     */
    public List<Event> events() {
        return Collections.unmodifiableList(events);
    }

    /**
     * Takes a diamond off the floor.
     *
     * @return true if there was a diamond there to take
     */
    public boolean collectDiamond(Pos pos) {
        if (!remainingDiamonds.remove(pos)) {
            return false;
        }
        diamonds.collect();
        events.add(Event.DIAMOND_COLLECTED);
        return true;
    }

    /** Puts a diamond back on the floor, without counting it again. */
    public void dropDiamond(Pos pos) {
        remainingDiamonds.add(pos);
    }

    public void addKey(String colour) {
        if (!heldKeys.contains(colour)) {
            heldKeys.add(colour);
        }
    }

    public boolean removeKey(String colour) {
        return heldKeys.remove(colour);
    }

    /**
     * Marks a checkpoint as reached.
     *
     * <p>Two things happen the first time the player stands on a checkpoint:
     * the diamonds collected so far are banked, so they survive a death, and
     * a snapshot of the whole stage is taken, so the player can be put back
     * here if they die.
     *
     * <p>Standing on the same checkpoint again does nothing, because
     * banking the diamonds a second time would be wrong and re-taking the
     * snapshot would throw away progress made since the last one.
     */
    public void activateCheckpoint(Pos pos) {
        if (!activatedCheckpoints.add(pos)) {
            return;
        }
        diamonds.reachCheckpoint();
        // The snapshot is taken *after* the diamonds are banked, so the
        // banked count is the one that gets restored.
        checkpoint = CheckpointSnapshot.of(this);
        events.add(Event.CHECKPOINT_REACHED);
    }

    public void setSwitch(String id, boolean on) {
        switchStates.put(id, on);
    }

    public boolean isSwitchOn(String id) {
        return Boolean.TRUE.equals(switchStates.get(id));
    }

    public void openDoor(String colour) {
        openDoors.add(colour);
    }

    public boolean isDoorOpen(String colour) {
        return openDoors.contains(colour);
    }

    public void openGate(String id) {
        openGates.add(id);
    }

    public boolean isGateOpen(String id) {
        return openGates.contains(id);
    }

    // ---------------------------------------------------------------------
    // Keys, doors, switches and gates
    // ---------------------------------------------------------------------

    /**
     * Picks up a key that is lying on the floor.
     *
     * <p>The key leaves the floor and goes into the player's hands. It can
     * only be picked up once, because it is no longer on the floor after
     * that.
     *
     * @return true if there was a key there to take
     */
    public boolean pickUpKey(Pos pos) {
        String colour = null;
        for (Map.Entry<String, Pos> entry : keysOnFloor.entrySet()) {
            if (entry.getValue().equals(pos)) {
                colour = entry.getKey();
                break;
            }
        }
        if (colour == null) {
            return false;
        }
        keysOnFloor.remove(colour);
        addKey(colour);
        events.add(Event.KEY_PICKED_UP);
        return true;
    }

    /**
     * Puts a held key back on the floor.
     *
     * <p>Used when the player dies, so a key the player was carrying goes
     * back to where it was picked up rather than vanishing.
     */
    public void dropHeldKeys() {
        for (String colour : heldKeys) {
            Pos pos = stage.keys().get(colour);
            if (pos != null) {
                keysOnFloor.put(colour, pos);
            }
        }
        heldKeys.clear();
    }

    /**
     * Tries to open the door at a position.
     *
     * <p>The rules are:
     *
     * <ul>
     *   <li>The player must be holding a key of the same colour.</li>
     *   <li>The key is <b>used up</b> when the door opens, so a door with
     *       one key can only be opened once.</li>
     *   <li>A door of a colour the player does not have stays shut, and the
     *       player cannot walk through it.</li>
     * </ul>
     *
     * @return true if the door opened
     */
    public boolean tryOpenDoor(Pos pos) {
        String colour = doorColourAt(pos);
        if (colour == null) {
            return false;
        }
        if (!heldKeys.contains(colour)) {
            // The wrong key, or no key at all. The door stays shut.
            return false;
        }
        removeKey(colour);
        openDoors.add(colour);
        // The tile changes, which is what actually lets the player through.
        grid.setTile(pos, Tile.DOOR_OPEN);
        events.add(Event.DOOR_OPENED);
        return true;
    }

    /**
     * Flips a switch on, if it is not on already.
     *
     * <p>A switch latches. Once it is on it stays on, so a boulder that is
     * pushed onto it cannot turn it back off and lock the level.
     *
     * <p>Flipping a switch opens the gate with the same name, if the stage
     * has one.
     *
     * @return true if the switch was off and is now on
     */
    public boolean flipSwitch(String id) {
        if (isSwitchOn(id)) {
            return false;
        }
        switchStates.put(id, Boolean.TRUE);
        events.add(Event.SWITCH_FLIPPED);

        // The gate with the same name opens along with it.
        if (stage.gates().containsKey(id)) {
            openGate(id);
            Pos gate = stage.gates().get(id);
            grid.setTile(gate, Tile.GATE_OPEN);
            events.add(Event.GATE_OPENED);
        }
        return true;
    }

    /**
     * Flips the switch at a position, if there is one there.
     *
     * @return true if a switch was flipped
     */
    public boolean flipSwitchAt(Pos pos) {
        String id = switchAt(pos);
        if (id == null) {
            return false;
        }
        return flipSwitch(id);
    }

    public void setBossDefeated(boolean bossDefeated) {
        this.bossDefeated = bossDefeated;
    }

    /**
     * Puts the boss back as it was when a checkpoint was reached.
     *
     * <p>The health is restored as well as the position, so a boss that was
     * half dead when the checkpoint was taken is still half dead when the
     * player comes back. Restoring the health to full would make the fight
     * longer every time the player died, which is not what a checkpoint is
     * for.
     */
    public void setBossState(Pos position, int routeIndex, int health,
                             int vulnerableTicksRemaining) {
        if (boss == null) {
            return;
        }
        boss.restoreTo(routeIndex, position, health, vulnerableTicksRemaining);
    }

    // ---------------------------------------------------------------------
    // Snakes and the hammer
    // ---------------------------------------------------------------------

    /**
     * Picks the hammer up if it is lying under the player.
     *
     * <p>The hammer leaves the floor and goes into the player's hands. It
     * can only be picked up once, because it is no longer on the floor after
     * that.
     *
     * @return true if the hammer was there to take
     */
    public boolean pickUpHammer(Pos pos) {
        if (hammer.isHeld() || hammerOnFloor == null || !hammerOnFloor.equals(pos)) {
            return false;
        }
        hammerOnFloor = null;
        hammer.pickUp();
        events.add(Event.HAMMER_PICKED_UP);
        return true;
    }

    /**
     * Swings the hammer at the tile the player is facing.
     *
     * <p>The swing hits one tile: the one in front of the player. It does
     * two things, depending on what is there:
     *
     * <ul>
     *   <li>A snake in that tile is killed.</li>
     *   <li>A cracked wall in that tile is broken, and becomes ordinary
     *       floor the player can walk through.</li>
     * </ul>
     *
     * <p>The swing only happens if the hammer is ready. After a swing the
     * hammer needs {@link GameConfig#HAMMER_COOLDOWN_TICKS} ticks to
     * recharge, which is what makes a snake a real threat: by the time the
     * hammer is ready again, the snake has moved.
     *
     * <p>A swing at a boss only lands while the boss is open. A swing at a
     * closed boss bounces off the plates, so the player has to be ready for
     * the window rather than swinging at will.
     *
     * @return true if the hammer swung
     */
    public boolean swingHammer() {
        if (!hammer.isHeld()) {
            return false;
        }
        if (!hammer.trySwing()) {
            // The hammer is still recharging. The renderer shows the
            // cooldown, so the player knows why nothing happened.
            events.add(Event.HAMMER_NOT_READY);
            return false;
        }
        events.add(Event.HAMMER_SWUNG);

        Pos target = player.position().offset(player.facing());
        if (!grid.contains(target)) {
            return true;
        }

        Snake snake = snakeAt(target);
        if (snake != null) {
            snakes.remove(snake);
            events.add(Event.SNAKE_KILLED);
            return true;
        }

        // The boss is checked before the wall, because the boss stands on a
        // floor tile and would otherwise be missed.
        if (boss != null && boss.position().equals(target)) {
            hitBoss();
            return true;
        }

        if (grid.tileAt(target) == Tile.CRACKED_WALL) {
            // The wall breaks and the tile becomes ordinary floor.
            grid.setTile(target, Tile.FLOOR);
            events.add(Event.WALL_BROKEN);
        }
        return true;
    }

    /**
     * Advances the boss by one tick.
     *
     * <p>The boss is watched for the moment it opens up, because that is the
     * moment the player is waiting for and the moment the renderer wants to
     * show a flash.
     */
    private void tickBoss() {
        if (boss == null || boss.isDefeated()) {
            return;
        }
        boolean wasOpen = boss.isVulnerable();
        boss.tick();
        if (!wasOpen && boss.isVulnerable()) {
            events.add(Event.BOSS_OPENED);
        }
    }

    /**
     * Applies a hammer hit to the boss.
     *
     * <p>The hit only lands while the boss is open. When it lands the boss
     * loses a point of health, and if that was the last one the boss is
     * defeated and the exit opens.
     */
    private void hitBoss() {
        if (boss.hurt()) {
            events.add(Event.BOSS_HURT);
            if (boss.isDefeated()) {
                bossDefeated = true;
                events.add(Event.BOSS_DEFEATED);
            }
            return;
        }
        // The boss's plates were shut. The hammer bounced off.
        events.add(Event.BOSS_BLOCKED);
    }

    /**
     * Checks whether a snake has caught the player.
     *
     * <p>A snake kills the player on touch. There is no way to walk past
     * one - the player has to kill it with the hammer first, or wait for it
     * to move on.
     */
    private void checkForSnakeContact() {
        if (snakeAt(player.position()) != null) {
            die();
        }
    }

    // ---------------------------------------------------------------------
    // Boulders
    // ---------------------------------------------------------------------

    /** The boulder standing on a tile, or null if there is none. */
    public Boulder boulderAt(Pos pos) {
        for (Boulder boulder : boulders) {
            if (boulder.position().equals(pos)) {
                return boulder;
            }
        }
        return null;
    }

    /**
     * Tries to push a boulder one tile in a direction.
     *
     * <p>The rules of pushing:
     *
     * <ul>
     *   <li>The tile beyond the boulder has to accept a boulder. That rules
     *       out walls, and also rules out the edge of the stage.</li>
     *   <li>There must be no other boulder in the way.</li>
     *   <li>An enemy standing in the way is crushed rather than blocking the
     *       push.</li>
     * </ul>
     *
     * <p>A boulder pushed into a pit fills it: the pit becomes ordinary floor,
     * so the boulder ends up sitting on solid ground rather than falling in.
     *
     * @param boulder the boulder to push
     * @param direction the direction to push it in
     * @return true if the boulder moved
     */
    public boolean tryPushBoulder(Boulder boulder, Direction direction) {
        Pos beyond = boulder.position().offset(direction);
        if (!grid.contains(beyond) || !grid.tileAt(beyond).acceptsBoulder()) {
            return false;
        }

        // A second boulder in the way stops the push.
        if (boulderAt(beyond) != null) {
            return false;
        }

        // An enemy in the way is crushed, which clears the way.
        Snake crushed = snakeAt(beyond);
        if (crushed != null) {
            snakes.remove(crushed);
            events.add(Event.BOULDER_CRUSHED_ENEMY);
        }

        boulder.moveTo(beyond);

        // A boulder that lands in a pit fills it. The rubble it leaves is
        // solid ground the player can walk on.
        if (grid.tileAt(beyond) == Tile.PIT) {
            grid.setTile(beyond, Tile.PIT_FILLED);
            events.add(Event.BOULDER_FILLED_PIT);
        }

        // A boulder that lands on a switch flips it, the same way the player
        // does. The switch latches, so the boulder cannot turn it back off
        // and lock the level.
        flipSwitchAt(beyond);
        return true;
    }

    /**
     * Tries to move the player one tile.
     *
     * <p>Walking into a boulder pushes it rather than stopping the player, as
     * long as the boulder can move. If the boulder cannot move, the player
     * cannot move either - the boulder is in the way.
     *
     * <p>Walking into a closed door tries to open it. This has to happen
     * before the walkability check, because a closed door is not walkable
     * and the player would otherwise be turned away before the key was ever
     * tried.
     *
     * @return true if the player started a step
     */
    public boolean tryMove(Direction direction) {
        Pos target = player.position().offset(direction);

        // A closed door is not walkable, so it has to be opened before the
        // walkability check. If the right key is not held, the door stays
        // shut and the move is refused.
        if (grid.contains(target) && grid.tileAt(target) == Tile.DOOR_CLOSED) {
            if (!tryOpenDoor(target)) {
                return false;
            }
        }

        if (!grid.isWalkable(target)) {
            return false;
        }

        Boulder boulder = boulderAt(target);
        if (boulder != null && !tryPushBoulder(boulder, direction)) {
            return false;
        }
        // The boss is too big to walk through. It cannot be pushed either,
        // so it is simply in the way.
        if (boss != null && !boss.isDefeated() && boss.position().equals(target)) {
            return false;
        }
        return player.tryMove(direction, grid);
    }

    /**
     * Advances the stage by one tick.
     *
     * <p>The whole tick happens here, in a fixed order: the player's move is
     * carried out first, then everything animates forward, and the events
     * from the tick are left for the renderer to read.
     *
     * <p>A dead player does not move. The stage waits for a respawn, which
     * the screen asks for once it has finished playing the death animation.
     *
     * @param move the direction the player asked to move in, or null if they
     *             did not ask for anything
     */
    public void tick(Direction move) {
        events.clear();

        if (dead) {
            // The player is dead. Nothing moves until they are respawned.
            return;
        }

        if (move != null) {
            tryMove(move);
        }

        player.tick();
        for (Boulder boulder : boulders) {
            boulder.tick();
        }
        for (SpikeTrap trap : spikeTraps) {
            trap.tick();
        }
        tickBoss();
        hammer.tick();
        ticksElapsed++;

        // Standing on a diamond picks it up. The state does the counting, so
        // a diamond can never be collected twice.
        collectDiamond(player.position());

        // Standing on a key picks it up, and standing on a switch flips it.
        pickUpKey(player.position());
        flipSwitchAt(player.position());

        // Standing on the hammer picks it up.
        pickUpHammer(player.position());

        // Standing on a checkpoint banks the diamonds and takes a snapshot.
        if (stage.checkpoints().contains(player.position())) {
            activateCheckpoint(player.position());
        }

        // Standing on the exit finishes the stage. The flag is set once, so
        // walking back off the exit does not un-finish the stage.
        //
        // A stage with a boss keeps its exit sealed until the boss is dead,
        // so the player cannot walk out without fighting.
        if (!reachedExit && !isExitSealed() && isOnExit(player.position())) {
            reachedExit = true;
            events.add(Event.STAGE_COMPLETE);
        }

        // Death is checked last, so a player who reaches a checkpoint on the
        // same tile as a pit banks their diamonds before they die.
        checkForDeath();

        // A snake catches the player after the tile checks, so a player who
        // walks into a pit and a snake on the same tick dies of the pit.
        checkForSnakeContact();

        // The snakes move last, after everything has been checked. A player
        // who steps onto a snake has to die there and then, rather than
        // watch it slither off before the check gets to them.
        for (Snake snake : snakes) {
            snake.tick();
        }
    }

    /** Advances the stage by one tick without the player moving. */
    public void tick() {
        tick(null);
    }

    /**
     * True if the tile at a position is the exit.
     *
     * <p>The exit can be written in two ways: as an {@code X} in the grid, or
     * as an {@code exit=} setting. Both end up as the stage's exit position,
     * and this asks whether the player is standing on it.
     */
    private boolean isOnExit(Pos pos) {
        Pos exit = stage.exit();
        return exit != null && exit.equals(pos);
    }

    /**
     * Checks whether the player is standing somewhere that kills them.
     *
     * <p>A pit and an always-on spike always kill. A timed spike only kills
     * while it is out, so the trap is asked what phase it is in. During the
     * warning the tile is still safe, because the spikes have not come out
     * yet.
     */
    private void checkForDeath() {
        if (!isDeadly(player.position())) {
            return;
        }
        die();
    }

    /**
     * Kills the player.
     *
     * <p>The diamonds collected since the last checkpoint are lost. The
     * banked ones stay banked, because the counter is what enforces that and
     * the snapshot is what restores it.
     */
    public void die() {
        if (dead) {
            return;
        }
        dead = true;
        diamonds.onDeath();
        events.add(Event.PLAYER_DIED);
    }

    /**
     * Puts the player back at the last checkpoint.
     *
     * <p>If no checkpoint has been reached, the player goes back to the
     * start of the stage. The stage is put back exactly as it was when the
     * checkpoint was reached: the doors that were open are open again, the
     * boulder is back where it was, and the diamonds that had been collected
     * are collected again.
     */
    public void respawn() {
        if (!dead) {
            return;
        }
        dead = false;

        if (checkpoint != null) {
            checkpoint.restoreInto(this);
        } else {
            // No checkpoint reached, so the stage starts again.
            player.teleportTo(stage.playerStart());
            diamonds.onDeath();
        }
        // The exit is not part of the snapshot, so it is put back to how it
        // was before the death. In practice the flag is only ever set on the
        // last tick of a stage, because reaching the exit finishes the stage
        // there and then, but clearing it keeps the state honest.
        reachedExit = false;
        events.add(Event.RESPAWNED);
    }

    /** True when the player is dead and waiting to be respawned. */
    public boolean isDead() {
        return dead;
    }

    /**
     * The snapshot of the last checkpoint, or null if the player has not
     * reached one yet.
     */
    public CheckpointSnapshot checkpoint() {
        return checkpoint;
    }

    // ---------------------------------------------------------------------
    // Restoring a snapshot
    //
    // These are used by CheckpointSnapshot.restoreInto. They are public so
    // the snapshot can put the state back, and they are deliberately dull -
    // no rules, just "put this value here".
    // ---------------------------------------------------------------------

    /** Replaces the grid with a copy of the given one. */
    public void replaceGrid(Grid replacement) {
        this.grid = replacement;
    }

    /** Sets which diamonds are still on the floor. */
    public void setRemainingDiamonds(Set<Pos> remaining) {
        this.remainingDiamonds.clear();
        this.remainingDiamonds.addAll(remaining);
    }

    /** Puts the boulders back where they were. */
    public void setBoulderPositions(List<Pos> positions) {
        boulders.clear();
        for (Pos pos : positions) {
            boulders.add(new Boulder(pos));
        }
    }

    /**
     * Puts the hammer back as it was.
     *
     * <p>The hammer either was in the player's hands or it was lying on the
     * floor. A snapshot taken before the pickup restores it to the floor, so
     * the player can pick it up again.
     */
    public void setHammer(boolean held, Pos onFloor) {
        hammer.reset();
        if (held) {
            hammer.pickUp();
            this.hammerOnFloor = null;
        } else {
            this.hammerOnFloor = onFloor;
        }
    }

    /**
     * Puts the snakes back where they were.
     *
     * <p>The snakes are rebuilt from the stage's own specs, so each one keeps
     * its patrol path, and then moved back to the tile it was on. The path
     * index matters as much as the position: it is what decides where in its
     * patrol the snake was, and so which way it walks next. The identity
     * says which snake of the stage this is, so a snake that was killed
     * before the checkpoint stays dead.
     */
    public void setSnakePositions(List<Pos> positions, List<Integer> pathIndices,
                                  List<Integer> identities) {
        snakes.clear();
        List<SnakeSpec> specs = stage.snakes();
        int count = Math.min(positions.size(),
                Math.min(pathIndices.size(), identities.size()));
        for (int i = 0; i < count; i++) {
            int identity = identities.get(i);
            if (identity < 0 || identity >= specs.size()) {
                continue;
            }
            Snake snake = new Snake(specs.get(identity), identity);
            snake.restoreTo(pathIndices.get(i), positions.get(i));
            snakes.add(snake);
        }
    }

    /**
     * Puts the timed spikes back where they were.
     *
     * <p>Each trap is matched to the one in the snapshot by its tile, and
     * put back into the phase and the countdown it was in. That matters
     * because a spike that was halfway through its warning when the player
     * died has to warn again, rather than suddenly being out.
     */
    public void setSpikeTraps(List<Pos> positions, List<SpikeTrap.Phase> phases,
                              List<Integer> ticksRemaining) {
        int count = Math.min(positions.size(),
                Math.min(phases.size(), ticksRemaining.size()));
        for (int i = 0; i < count; i++) {
            Pos pos = positions.get(i);
            for (SpikeTrap trap : spikeTraps) {
                if (trap.position().equals(pos)) {
                    trap.restoreTo(phases.get(i), ticksRemaining.get(i));
                    break;
                }
            }
        }
    }

    /** Sets the checkpoints the player has reached. */
    public void setActivatedCheckpoints(Set<Pos> checkpoints) {
        this.activatedCheckpoints.clear();
        this.activatedCheckpoints.addAll(checkpoints);
    }

    /** Sets the keys the player is carrying. */
    public void setHeldKeys(List<String> keys) {
        this.heldKeys.clear();
        this.heldKeys.addAll(keys);
    }

    /** Sets the keys that are on the floor. */
    public void setKeysOnFloor(Map<String, Pos> keys) {
        this.keysOnFloor.clear();
        this.keysOnFloor.putAll(keys);
    }

    /** Sets which switches are on. */
    public void setSwitchStates(Map<String, Boolean> states) {
        this.switchStates.clear();
        this.switchStates.putAll(states);
    }

    /** Sets the doors that are open. */
    public void setOpenDoors(Set<String> doors) {
        this.openDoors.clear();
        this.openDoors.addAll(doors);
    }

    /** Sets the gates that are open. */
    public void setOpenGates(Set<String> gates) {
        this.openGates.clear();
        this.openGates.addAll(gates);
    }
}
