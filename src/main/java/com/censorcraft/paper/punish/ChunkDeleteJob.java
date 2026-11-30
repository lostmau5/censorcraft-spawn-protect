package com.censorcraft.paper.punish;

import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.EnumMap;
import java.util.Iterator;
import java.util.Map;
import java.util.function.Predicate;
import java.util.logging.Logger;

/**
 * Deletes every block of the spoken type in a stream of chunks, top to bottom, spread over server ticks
 * so it can't freeze the server. Chunks that aren't loaded are skipped, or (loadMissing) loaded from disk
 * if they were already generated. Never generates new terrain.
 */
final class ChunkDeleteJob implements Job {

    private final World world;
    private final Iterator<int[]> chunks;
    private final boolean loadMissing;
    private final Predicate<Material> matcher;
    private final Map<Material, Boolean> memo = new EnumMap<>(Material.class);
    private final int maxY;
    private final int perChunk;
    private final Logger log;
    private final String who;
    private final SpawnGuard guard;
    private boolean partlyProtected;

    private Chunk chunk;
    private int index;
    private int removed;
    private int touched;
    private long lastProgress = System.currentTimeMillis();

    ChunkDeleteJob(World world, Iterator<int[]> chunks, boolean loadMissing, Predicate<Material> matcher,
                   Logger log, String who, SpawnGuard guard) {
        this.guard = guard;
        this.world = world;
        this.chunks = chunks;
        this.loadMissing = loadMissing;
        this.matcher = matcher;
        this.log = log;
        this.who = who;
        this.maxY = world.getMaxHeight() - 1;
        this.perChunk = 16 * 16 * (world.getMaxHeight() - world.getMinHeight());
    }

    /** Chunk coordinates in rings spiralling outward from a centre chunk, so the area around the player goes first. */
    static Iterator<int[]> rings(int cx, int cz, int radius) {
        return new Iterator<>() {
            private int r = 0;
            private int i = 0;

            @Override
            public boolean hasNext() {
                return r <= radius;
            }

            @Override
            public int[] next() {
                if (r == 0) {
                    r = 1;
                    i = 0;
                    return new int[]{cx, cz};
                }
                int side = i / (2 * r);
                int off = i % (2 * r);
                int dx;
                int dz;
                switch (side) {
                    case 0 -> { dx = -r + off; dz = -r; }
                    case 1 -> { dx = r; dz = -r + off; }
                    case 2 -> { dx = r - off; dz = r; }
                    default -> { dx = -r; dz = r - off; }
                }
                if (++i >= 8 * r) {
                    r++;
                    i = 0;
                }
                return new int[]{cx + dx, cz + dz};
            }
        };
    }

    @Override
    public boolean tick(long deadlineNanos) {
        int steps = 0;
        while (true) {
            long now = System.currentTimeMillis();
            if (now - lastProgress >= 10_000) {
                lastProgress = now;
                log.info("delete in progress for " + who + ": " + touched + " chunk(s) done so far, " + removed + " block(s) removed");
            }
            if (chunk == null) {
                if (!chunks.hasNext()) {
                    log.info("delete finished for " + who + ": removed " + removed + " block(s) in " + touched + " chunk(s)");
                    return true;
                }
                int[] cc = chunks.next();
                if (world.isChunkLoaded(cc[0], cc[1])) {
                    chunk = world.getChunkAt(cc[0], cc[1]);
                } else if (loadMissing && world.isChunkGenerated(cc[0], cc[1])) {
                    chunk = world.getChunkAt(cc[0], cc[1], false); // load from disk, never generate
                } else {
                    if ((++steps & 63) == 0 && System.nanoTime() >= deadlineNanos) return false;
                    continue;
                }
                if (guard.coversChunk(chunk.getX(), chunk.getZ())) {
                    chunk = null; // entirely inside the protected spawn area
                    continue;
                }
                partlyProtected = guard.touchesChunk(chunk.getX(), chunk.getZ());
                index = 0;
                touched++;
            }

            while (index < perChunk) {
                int y = maxY - index / 256;
                int rem = index % 256;
                int x = rem / 16;
                int z = rem % 16;
                index++;

                if (partlyProtected && guard.contains(chunk.getX() * 16 + x, chunk.getZ() * 16 + z)) continue;

                Block block = chunk.getBlock(x, y, z);
                Material type = block.getType();
                if (!type.isAir() && memo.computeIfAbsent(type, matcher::test)) {
                    block.setType(Material.AIR, false); // no physics updates, so big deletions don't cascade
                    removed++;
                }
                if ((++steps & 511) == 0 && System.nanoTime() >= deadlineNanos) return false;
            }
            chunk = null;
        }
    }
}
