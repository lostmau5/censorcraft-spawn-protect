package com.censorcraft.paper.punish;

import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;

import java.util.Locale;
import java.util.Set;

/**
 * Deletes nearby blocks whose names contain a spoken taboo. Walks the area top to bottom, a slice of it per tick.
 * Port of CensorCraft's Delete punishment.
 */
final class DeleteJob implements Job {

    private final World world;
    private final int cx, cy, cz, radius, side, total;
    private final boolean cubic;
    private final Set<String> taboos;
    private final SpawnGuard guard;
    private int index;

    DeleteJob(World world, int cx, int cy, int cz, int radius, boolean cubic, Set<String> taboos, SpawnGuard guard) {
        this.guard = guard;
        this.world = world;
        this.cx = cx;
        this.cy = cy;
        this.cz = cz;
        this.radius = radius;
        this.cubic = cubic;
        this.taboos = taboos;
        this.side = radius * 2 + 1;
        this.total = side * side * side;
    }

    @Override
    public boolean tick(long deadlineNanos) {
        int radiusSq = radius * radius;
        int layer = side * side;
        do {
            if (index >= total) return true;
            int yIndex = index / layer;
            int rem = index % layer;
            int x = rem / side - radius;
            int y = radius - yIndex; // top to bottom
            int z = rem % side - radius;
            index++;

            if (!cubic && x * x + y * y + z * z > radiusSq) continue;

            int bx = cx + x, by = cy + y, bz = cz + z;
            if (by < world.getMinHeight() || by >= world.getMaxHeight()) continue;
            if (guard.contains(bx, bz)) continue;
            if (!world.isChunkLoaded(bx >> 4, bz >> 4)) continue;

            Block block = world.getBlockAt(bx, by, bz);
            Material type = block.getType();
            if (type.isAir()) continue;

            String name = type.name().toLowerCase(Locale.ROOT).replace('_', ' ');
            for (String taboo : taboos) {
                if (name.contains(taboo)) {
                    block.setType(Material.AIR);
                    break;
                }
            }
        } while (System.nanoTime() < deadlineNanos);
        return false;
    }
}
