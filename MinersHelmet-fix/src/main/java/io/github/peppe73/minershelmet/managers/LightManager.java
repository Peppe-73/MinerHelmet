package io.github.peppe73.minershelmet.managers;

import io.github.peppe73.minershelmet.MinersHelmetPlugin;
import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scheduler.BukkitTask;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Two lights per player:
 * <ul>
 *   <li><b>head light</b>: on the player's head block, full level. It moves with the
 *       player at a steady pace, so walking looks much more regular than a single
 *       light jumping around in front of you;</li>
 *   <li><b>beam</b>: a weaker light where the player is looking, only when that
 *       point is far enough away to add something to the head light.</li>
 * </ul>
 */
public class LightManager {

    private enum Slot { HEAD, BEAM }

    /** How often (in runs of the task) we re-check that the player still wears the helmet. */
    private static final int WEAR_CHECK_EVERY = 10;
    /** Above this movement per update (blocks) the player counts as "moving". */
    private static final double MOVING_THRESHOLD = 0.05;
    /** Beam hysteresis while moving: small, so the beam advances one block at a time. */
    private static final double MOVING_SMOOTHING = 0.1;
    /** Head light hysteresis: tiny, only to stop flicker when standing exactly on a block edge. */
    private static final double HEAD_SMOOTHING = 0.15;
    /** No beam closer than this to the eyes: the head light already covers it. */
    private static final double MIN_BEAM_DISTANCE = 2.5;

    private final MinersHelmetPlugin plugin;
    private int headLevel;
    private int beamLevel;
    private int updateInterval;
    private int maxDistance;
    private double smoothingThreshold;
    private int fadeTicks;

    /** Player UUID → their repeating task. */
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();
    /** Player UUID → eye position at the previous update (to detect movement). */
    private final Map<UUID, Vector> lastEye = new HashMap<>();
    /** Player UUID → current block of each of their lights. */
    private final Map<UUID, Map<Slot, Block>> playerLights = new HashMap<>();
    /**
     * Light blocks placed by this plugin → who is using them and at what level.
     * The block shows the highest requested level. Lets lights be shared between
     * players (or between head and beam) and never touches LIGHT blocks placed by builders.
     */
    private final Map<Block, Map<String, Integer>> ownedLights = new HashMap<>();
    /** Old light blocks that are fading out → their current level. */
    private final Map<Block, Integer> fadingLights = new HashMap<>();

    private final BukkitTask fadeTask;

    public LightManager(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
        loadSettings();
        this.fadeTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickFading, 1L, 1L);
    }

    /** Reads every light setting from the config. */
    public void loadSettings() {
        var cfg = plugin.getPluginConfig_();
        this.headLevel          = cfg.getLightLevel();
        this.beamLevel          = cfg.getBeamLevel();
        this.updateInterval     = cfg.getLightUpdateInterval();
        this.maxDistance        = cfg.getLightMaxDistance();
        this.smoothingThreshold = cfg.getSmoothingThreshold();
        this.fadeTicks          = cfg.getFadeTicks();
    }

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /** Starts a repeating task that keeps the player's lights up to date. */
    public void startTracking(Player player) {
        UUID uuid = player.getUniqueId();
        stopTracking(player); // cancel any existing task first

        BukkitTask task = new BukkitRunnable() {
            private int runs = 0;

            @Override
            public void run() {
                if (!player.isOnline()) {
                    plugin.getHelmetManager().deactivateHelmet(player);
                    stopTracking(player);
                    return;
                }
                // Safety net: helmet removed in ways no event catches
                // (/clear, helmet broken, dispenser, other plugins...).
                if (++runs % WEAR_CHECK_EVERY == 0
                        && !plugin.getHelmetManager().isWearingHelmet(player)) {
                    plugin.getHelmetManager().deactivateHelmet(player);
                    return;
                }
                updateLights(player);
            }
        }.runTaskTimer(plugin, 0L, updateInterval);

        tasks.put(uuid, task);
    }

    /** Stops tracking the player and removes their lights. */
    public void stopTracking(Player player) {
        stopTracking(player.getUniqueId());
    }

    private void stopTracking(UUID uuid) {
        BukkitTask task = tasks.remove(uuid);
        if (task != null) task.cancel();
        lastEye.remove(uuid);
        Map<Slot, Block> lights = playerLights.remove(uuid);
        if (lights != null) {
            for (Map.Entry<Slot, Block> e : lights.entrySet()) release(e.getValue(), key(uuid, e.getKey()));
        }
    }

    /** Restarts every running task (after a reload: new interval, new levels). */
    public void restartAll() {
        for (UUID uuid : new ArrayList<>(tasks.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            stopTracking(uuid);
            if (player != null && player.isOnline()) startTracking(player);
        }
    }

    /** Removes ALL light blocks (called on plugin disable). */
    public void removeAllLights() {
        fadeTask.cancel();
        for (BukkitTask task : tasks.values()) task.cancel();
        tasks.clear();
        lastEye.clear();
        playerLights.clear();
        for (Block block : ownedLights.keySet()) clearLight(block);
        for (Block block : fadingLights.keySet()) clearLight(block);
        ownedLights.clear();
        fadingLights.clear();
    }

    // ------------------------------------------------------------------ //
    //  Core update logic
    // ------------------------------------------------------------------ //

    private void updateLights(Player player) {
        UUID uuid     = player.getUniqueId();
        Location eye  = player.getEyeLocation();
        World world   = Objects.requireNonNull(eye.getWorld());
        Vector eyeVec = eye.toVector();

        Vector previousEye = lastEye.put(uuid, eyeVec.clone());
        boolean moving = previousEye != null
                && previousEye.distanceSquared(eyeVec) > MOVING_THRESHOLD * MOVING_THRESHOLD;

        Map<Slot, Block> lights = playerLights.computeIfAbsent(uuid, k -> new HashMap<>());

        // Drop lights that are no longer valid (other world, or someone placed a block there)
        for (Slot slot : Slot.values()) {
            Block b = lights.get(slot);
            if (b != null && (!b.getWorld().equals(world) || b.getType() != Material.LIGHT)) {
                release(lights.remove(slot), key(uuid, slot));
            }
        }

        updateHead(player, uuid, lights, world, eyeVec);
        updateBeam(uuid, lights, eye, world, eyeVec, moving);
    }

    /** Head light: the block at the player's eyes (or feet, e.g. when the head is under water). */
    private void updateHead(Player player, UUID uuid, Map<Slot, Block> lights, World world, Vector eyeVec) {
        Block current = lights.get(Slot.HEAD);
        if (headLevel <= 0) {
            release(lights.remove(Slot.HEAD), key(uuid, Slot.HEAD));
            return;
        }
        if (current != null && withinRadius(eyeVec, current, 0.5 + HEAD_SMOOTHING)) return;

        Block next = null;
        Block eyeBlock  = world.getBlockAt(eyeVec.getBlockX(), eyeVec.getBlockY(), eyeVec.getBlockZ());
        Block feetBlock = player.getLocation().getBlock();
        if (inWorld(world, eyeBlock) && canUse(eyeBlock)) next = eyeBlock;
        else if (inWorld(world, feetBlock) && canUse(feetBlock)) next = feetBlock;

        move(uuid, lights, Slot.HEAD, current, next, headLevel);
    }

    /** Beam: weaker light where the player is looking. */
    private void updateBeam(UUID uuid, Map<Slot, Block> lights, Location eye, World world,
                            Vector eyeVec, boolean moving) {
        Block current = lights.get(Slot.BEAM);
        if (beamLevel <= 0) {
            release(lights.remove(Slot.BEAM), key(uuid, Slot.BEAM));
            return;
        }

        Vector dir = eye.getDirection().normalize();
        // ignorePassableBlocks = true: tall grass, flowers, torches don't stop the beam.
        RayTraceResult hit = world.rayTraceBlocks(eye, dir, maxDistance, FluidCollisionMode.NEVER, true);
        Vector target = (hit != null)
                ? hit.getHitPosition().subtract(dir.clone().multiply(0.4))
                : eyeVec.clone().add(dir.clone().multiply(maxDistance));

        // Too close: the head light already lights it up
        if (target.distanceSquared(eyeVec) < MIN_BEAM_DISTANCE * MIN_BEAM_DISTANCE) {
            release(lights.remove(Slot.BEAM), key(uuid, Slot.BEAM));
            return;
        }

        // Hysteresis: wide when standing still, small while moving
        if (current != null) {
            double smoothing = moving ? Math.min(smoothingThreshold, MOVING_SMOOTHING) : smoothingThreshold;
            if (withinRadius(target, current, 0.5 + smoothing)) return;
        }

        Block next = findPlaceable(world, target, eyeVec);
        if (next != null && next.equals(lights.get(Slot.HEAD))) next = null; // head light is already there
        move(uuid, lights, Slot.BEAM, current, next, beamLevel);
    }

    /** Places the new light FIRST, then releases the old one, so there is never a dark frame. */
    private void move(UUID uuid, Map<Slot, Block> lights, Slot slot, Block current, Block next, int level) {
        if (Objects.equals(current, next)) return;
        String owner = key(uuid, slot);
        if (next != null) {
            acquire(next, owner, level);
            lights.put(slot, next);
        } else {
            lights.remove(slot);
        }
        release(current, owner);
    }

    /** Lowers the level of every fading light; removes it when it reaches 0. */
    private void tickFading() {
        if (fadingLights.isEmpty()) return;
        int step = Math.max(1, (int) Math.ceil(headLevel / (double) Math.max(1, fadeTicks)));

        Iterator<Map.Entry<Block, Integer>> it = fadingLights.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Block, Integer> entry = it.next();
            Block block = entry.getKey();
            if (block.getType() != Material.LIGHT) { // someone placed a block there
                it.remove();
                continue;
            }
            int level = entry.getValue() - step;
            if (level <= 0) {
                block.setType(Material.AIR, false);
                it.remove();
            } else {
                setLevel(block, level);
                entry.setValue(level);
            }
        }
    }

    // ------------------------------------------------------------------ //
    //  Helpers
    // ------------------------------------------------------------------ //

    private static String key(UUID uuid, Slot slot) {
        return uuid + ":" + slot.name();
    }

    private static boolean withinRadius(Vector point, Block block, double radius) {
        Vector centre = block.getLocation().toVector().add(new Vector(0.5, 0.5, 0.5));
        return point.distanceSquared(centre) <= radius * radius;
    }

    private static boolean inWorld(World world, Block block) {
        return block.getY() >= world.getMinHeight() && block.getY() < world.getMaxHeight();
    }

    /** Steps from {@code from} back towards {@code eye} in half-block steps until a usable block is found. */
    private Block findPlaceable(World world, Vector from, Vector eye) {
        Vector back = eye.clone().subtract(from);
        double length = back.length();
        if (length > 1e-6) back.multiply(1.0 / length);

        Vector p = from.clone();
        for (double travelled = 0; travelled <= length + 0.01; travelled += 0.5) {
            int y = p.getBlockY();
            if (y >= world.getMinHeight() && y < world.getMaxHeight()) {
                Block b = world.getBlockAt(p.getBlockX(), y, p.getBlockZ());
                if (canUse(b)) return b;
            }
            p.add(back.clone().multiply(0.5));
        }
        return null;
    }

    /** Empty air, or a LIGHT block that this plugin placed (in use or fading). */
    private boolean canUse(Block block) {
        return switch (block.getType()) {
            case AIR, CAVE_AIR -> true;
            case LIGHT -> ownedLights.containsKey(block) || fadingLights.containsKey(block);
            default -> false;
        };
    }

    private void acquire(Block block, String owner, int level) {
        fadingLights.remove(block);
        Map<String, Integer> users = ownedLights.computeIfAbsent(block, k -> new HashMap<>());
        users.put(owner, level);
        applyLevel(block, users);
    }

    private void release(Block block, String owner) {
        if (block == null) return;
        Map<String, Integer> users = ownedLights.get(block);
        if (users == null || users.remove(owner) == null) return; // not ours: never touch it
        if (!users.isEmpty()) {
            applyLevel(block, users); // someone else still uses it, maybe at a lower level
            return;
        }
        ownedLights.remove(block);
        if (block.getType() != Material.LIGHT) return;
        if (fadeTicks > 0) {
            fadingLights.put(block, currentLevel(block));
        } else {
            block.setType(Material.AIR, false);
        }
    }

    private void applyLevel(Block block, Map<String, Integer> users) {
        int max = 0;
        for (int l : users.values()) max = Math.max(max, l);
        if (block.getType() != Material.LIGHT || currentLevel(block) != max) setLevel(block, max);
    }

    private int currentLevel(Block block) {
        return (block.getBlockData() instanceof Levelled l) ? l.getLevel() : headLevel;
    }

    private void setLevel(Block block, int level) {
        BlockData data = Material.LIGHT.createBlockData();
        if (data instanceof Levelled levelled) {
            levelled.setLevel(Math.max(0, Math.min(level, levelled.getMaximumLevel())));
        }
        block.setBlockData(data, false);
    }

    private void clearLight(Block block) {
        if (block.getType() == Material.LIGHT) block.setType(Material.AIR, false);
    }
}
