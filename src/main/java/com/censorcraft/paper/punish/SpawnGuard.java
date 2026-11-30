package com.censorcraft.paper.punish;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.configuration.ConfigurationSection;

/**
 * Keeps a square column around the world spawn point safe from the delete punishments
 * (every height, so there's always ground for players to spawn on).
 */
final class SpawnGuard {

    /** Blocks on each side of the spawn point that are protected when the config doesn't say otherwise. */
    static final int DEFAULT_RADIUS = 32;

    private final boolean active;
    private final int minX, maxX, minZ, maxZ;

    SpawnGuard(int spawnX, int spawnZ, int radius) {
        this.active = radius > 0;
        this.minX = spawnX - radius;
        this.maxX = spawnX + radius;
        this.minZ = spawnZ - radius;
        this.maxZ = spawnZ + radius;
    }

    /** Reads {@code protect_spawn_radius} (blocks, 0 = off) from the punishment's config. */
    static SpawnGuard of(World world, ConfigurationSection cfg) {
        Location spawn = world.getSpawnLocation();
        return new SpawnGuard(spawn.getBlockX(), spawn.getBlockZ(), cfg.getInt("protect_spawn_radius", DEFAULT_RADIUS));
    }

    boolean active() {
        return active;
    }

    boolean contains(int blockX, int blockZ) {
        return active && blockX >= minX && blockX <= maxX && blockZ >= minZ && blockZ <= maxZ;
    }

    /** The whole chunk is protected. */
    boolean coversChunk(int chunkX, int chunkZ) {
        if (!active) return false;
        int x0 = chunkX << 4, z0 = chunkZ << 4;
        return x0 >= minX && x0 + 15 <= maxX && z0 >= minZ && z0 + 15 <= maxZ;
    }

    /** Part of the chunk is protected. */
    boolean touchesChunk(int chunkX, int chunkZ) {
        if (!active) return false;
        int x0 = chunkX << 4, z0 = chunkZ << 4;
        return x0 <= maxX && x0 + 15 >= minX && z0 <= maxZ && z0 + 15 >= minZ;
    }
}
