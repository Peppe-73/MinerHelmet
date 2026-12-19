package eu.codexe.minershelmet.managers;

import eu.codexe.minershelmet.MinersHelmetPlugin;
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

public class LightManager {

    /** How often (in runs of the task) we re-check that the player still wears the helmet. */
    private static final int WEAR_CHECK_EVERY = 10;
    /** Above this movement per update (blocks) the player counts as "moving". */
    private static final double MOVING_THRESHOLD = 0.05;
    /** Hysteresis used while the player is moving: small, so the light advances one block at a time. */
    private static final double MOVING_SMOOTHING = 0.1;

    private final MinersHelmetPlugin plugin;
    private int lightLevel;
    private int updateInterval;
    private int maxDistance;
    private double smoothingThreshold;
    private int fadeTicks;

    /** Player UUID → the light block currently assigned to that player. */
    private final Map<UUID, Block> activeLights = new HashMap<>();
    /** Player UUID → their repeating task. */
    private final Map<UUID, BukkitTask> tasks = new HashMap<>();
    /** Player UUID → eye position at the previous update (to detect movement). */
    private final Map<UUID, Vector> lastEye = new HashMap<>();
    /**
     * Light blocks placed by this plugin → how many players are using them.
     * Prevents two players from deleting each other's light, and prevents the
     * plugin from taking over (and later deleting) LIGHT blocks placed by builders.
     */
    private final Map<Block, Integer> ownedLights = new HashMap<>();
    /** Old light blocks that are fading out → their current light level. */
    private final Map<Block, Integer> fadingLights = new HashMap<>();

    private final BukkitTask fadeTask;

    public LightManager(MinersHelmetPlugin plugin) {
        this.plugin = plugin;
        this.lightLevel         = plugin.getPluginConfig_().getLightLevel();
        this.updateInterval     = plugin.getPluginConfig_().getLightUpdateInterval();
        this.maxDistance        = plugin.getPluginConfig_().getLightMaxDistance();
        this.smoothingThreshold = plugin.getPluginConfig_().getSmoothingThreshold();
        this.fadeTicks          = plugin.getPluginConfig_().getFadeTicks();

        // One shared task that dims the old lights a little every tick
        this.fadeTask = Bukkit.getScheduler().runTaskTimer(plugin, this::tickFading, 1L, 1L);
    }

    // ------------------------------------------------------------------ //
    //  Public API
    // ------------------------------------------------------------------ //

    /** Starts a repeating task that tracks the player's gaze and places a light block. */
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
                updateLight(player);
            }
        }.runTaskTimer(plugin, 0L, updateInterval);

        tasks.put(uuid, task);
    }

    /** Stops tracking the player and removes their light block. */
    public void stopTracking(Player player) {
        UUID uuid = player.getUniqueId();
        BukkitTask task = tasks.remove(uuid);
        if (task != null) task.cancel();
        lastEye.remove(uuid);
        release(activeLights.remove(uuid));
    }

    /** Restarts every running task, e.g. after the update interval changed on reload. */
    public void restartAll() {
        for (UUID uuid : new ArrayList<>(tasks.keySet())) {
            Player player = Bukkit.getPlayer(uuid);
            if (player != null && player.isOnline()) {
                startTracking(player);
            } else {
                BukkitTask task = tasks.remove(uuid);
                if (task != null) task.cancel();
                lastEye.remove(uuid);
                release(activeLights.remove(uuid));
            }
        }
    }

    /** Removes ALL active light blocks (called on plugin disable). */
    public void removeAllLights() {
        fadeTask.cancel();
        for (BukkitTask task : tasks.values()) task.cancel();
        tasks.clear();
        activeLights.clear();
        lastEye.clear();
        for (Block block : ownedLights.keySet()) clearLight(block);
        for (Block block : fadingLights.keySet()) clearLight(block);
        ownedLights.clear();
        fadingLights.clear();
    }

    // ------------------------------------------------------------------ //
    //  Core update logic
    // ------------------------------------------------------------------ //

    private void updateLight(Player player) {
        UUID uuid    = player.getUniqueId();
        Location eye = player.getEyeLocation();
        Vector dir   = eye.getDirection().normalize();
        World world  = Objects.requireNonNull(eye.getWorld());
        Vector eyeVec = eye.toVector();

        // Is the player walking / flying right now?
        Vector previousEye = lastEye.put(uuid, eyeVec.clone());
        boolean moving = previousEye != null
                && previousEye.distanceSquared(eyeVec) > MOVING_THRESHOLD * MOVING_THRESHOLD;

        Block current = activeLights.get(uuid);

        // The current light is no longer valid (other world, or someone placed a block in it)
        if (current != null && (!current.getWorld().equals(world) || current.getType() != Material.LIGHT)) {
            release(activeLights.remove(uuid));
            current = null;
        }

        // ── 1. Precise (NOT block-snapped) point where the light should be ──
        // ignorePassableBlocks = true: tall grass, flowers, torches don't stop the beam.
        RayTraceResult hit = world.rayTraceBlocks(eye, dir, maxDistance, FluidCollisionMode.NEVER, true);
        Vector target;
        if (hit != null) {
            // Slightly in front of the surface we hit, i.e. inside the air block in front of it
            target = hit.getHitPosition().subtract(dir.clone().multiply(0.4));
        } else {
            target = eyeVec.clone().add(dir.clone().multiply(maxDistance));
        }

        // ── 2. Hysteresis ──────────────────────────────────────────────────
        // Standing still: a wide dead-zone stops the light flickering between two
        // blocks when the crosshair sits on an edge.
        // Moving: a small dead-zone, so the light keeps up one block at a time
        // instead of lagging behind and then jumping.
        if (current != null) {
            double smoothing = moving ? Math.min(smoothingThreshold, MOVING_SMOOTHING) : smoothingThreshold;
            Vector centre = current.getLocation().toVector().add(new Vector(0.5, 0.5, 0.5));
            double radius = 0.5 + smoothing;
            if (target.distanceSquared(centre) <= radius * radius) return;
        }

        // ── 3. Find a free block, walking back from the target towards the eye ──
        Block next = findPlaceable(world, target, eyeVec);
        if (next == null) {
            release(activeLights.remove(uuid));
            return;
        }
        if (next.equals(current)) return;

        // ── 4. Place the NEW light first, THEN let the old one fade out ────
        acquire(next);
        activeLights.put(uuid, next);
        release(current);
    }

    /** Lowers the level of every fading light; removes it when it reaches 0. */
    private void tickFading() {
        if (fadingLights.isEmpty()) return;
        int step = Math.max(1, (int) Math.ceil(lightLevel / (double) Math.max(1, fadeTicks)));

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

    private void acquire(Block block) {
        Integer count = ownedLights.get(block);
        if (count != null) {
            ownedLights.put(block, count + 1);
            return;
        }
        fadingLights.remove(block); // re-using a block that was fading: bring it back to full
        setLevel(block, lightLevel);
        ownedLights.put(block, 1);
    }

    private void release(Block block) {
        if (block == null) return;
        Integer count = ownedLights.get(block);
        if (count == null) return; // not ours: never touch it
        if (count > 1) {
            ownedLights.put(block, count - 1);
            return;
        }
        ownedLights.remove(block);
        if (block.getType() != Material.LIGHT) return;
        if (fadeTicks > 0) {
            fadingLights.put(block, lightLevel);
        } else {
            block.setType(Material.AIR, false);
        }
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

    // ---- Setters (for config reload) ----

    public void setLightLevel(int level)            { this.lightLevel = level; }
    public void setUpdateInterval(int interval)     { this.updateInterval = interval; }
    public void setMaxDistance(int distance)        { this.maxDistance = distance; }
    public void setSmoothingThreshold(double t)     { this.smoothingThreshold = t; }
    public void setFadeTicks(int ticks)             { this.fadeTicks = ticks; }
}
