package com.censorcraft.paper.punish;

import com.censorcraft.paper.CensorCraftPlugin;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/** All built-in punishments, ported from the Forge mod (the client-side "crash" became "kick"). */
public final class Punishments {

    private static final Map<String, Punishment> REGISTRY = new HashMap<>();

    static {
        for (Punishment p : List.of(new Kill(), new Ignite(), new Lightning(), new Explosion(), new Teleport(),
                new Commands(), new MobEffects(), new Entities(), new DimensionHop(), new Delete(), new ChunkDelete(), new Kick())) {
            REGISTRY.put(p.id(), p);
        }
    }

    private Punishments() {}

    public static Punishment get(String id) {
        return id == null ? null : REGISTRY.get(id.toLowerCase(Locale.ROOT));
    }

    public static Set<String> ids() {
        return REGISTRY.keySet();
    }

    // ---------------------------------------------------------------------------------------------------------

    static final class Kill implements Punishment {
        public String id() { return "kill"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            if (e.cfg().getBoolean("ignore_totem", false)) {
                p.setHealth(0); // bypasses totems
            } else {
                p.damage(1_000_000.0); // goes through normal damage, so a totem can still save them
            }
        }
    }

    static final class Ignite implements Punishment {
        public String id() { return "ignite"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            double seconds = e.cfg().getDouble("ignite_seconds", 5.0);
            p.setFireTicks((int) Math.round(seconds * 20));
        }
    }

    static final class Lightning implements Punishment {
        public String id() { return "lightning"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            int strikes = Math.max(1, Math.min(1000, e.cfg().getInt("strikes", 1)));
            Location loc = p.getLocation();
            for (int i = 0; i < strikes; i++) p.getWorld().strikeLightning(loc);
        }
    }

    static final class Explosion implements Punishment {
        public String id() { return "explosion"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            float radius = (float) c.getDouble("explosion_radius", 5.0);
            p.getWorld().createExplosion(p.getLocation(), radius,
                    c.getBoolean("create_fires", true), c.getBoolean("explosion_griefing", true));
        }
    }

    static final class Teleport implements Punishment {
        public String id() { return "teleport"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            double x = c.getDouble("x_coord", 0), y = c.getDouble("y_coord", 50), z = c.getDouble("z_coord", 0);
            Location here = p.getLocation();
            Location target = c.getBoolean("coords", false)
                    ? new Location(here.getWorld(), x, y, z, here.getYaw(), here.getPitch())
                    : here.clone().add(x, y, z);
            p.teleport(target);
        }
    }

    static final class Commands implements Punishment {
        public String id() { return "commands"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            boolean wrap = c.getBoolean("wrap_execute", true);
            for (String raw : c.getStringList("commands")) {
                String cmd = raw.startsWith("/") ? raw.substring(1) : raw;
                cmd = cmd.replace("%player%", p.getName());
                // Console has full permissions; "execute as/at" makes ~ ~ ~ resolve to the player.
                if (wrap) cmd = "execute as " + p.getName() + " at " + p.getName() + " run " + cmd;
                Bukkit.dispatchCommand(Bukkit.getConsoleSender(), cmd);
            }
        }
    }

    static final class MobEffects implements Punishment {
        public String id() { return "mob_effects"; }

        @SuppressWarnings("deprecation")
        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            int ticks = c.getInt("duration", 300);
            int amplifier = Math.max(0, Math.min(255, c.getInt("amplifier", 1)));
            for (String name : c.getStringList("effects")) {
                if (name.isBlank()) continue;
                PotionEffectType type = PotionEffectType.getByKey(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
                if (type == null) {
                    plugin.getLogger().warning("Unknown mob effect '" + name + "'");
                    continue;
                }
                p.addPotionEffect(new PotionEffect(type, ticks, amplifier));
            }
        }
    }

    static final class Entities implements Punishment {
        public String id() { return "entities"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            int quantity = Math.max(1, c.getInt("quantity", 1));
            List<String> names = c.getStringList("entities");
            for (int i = 0; i < quantity; i++) {
                for (String name : names) {
                    if (name.isBlank()) continue;
                    EntityType type = Registry.ENTITY_TYPE.get(NamespacedKey.minecraft(name.toLowerCase(Locale.ROOT)));
                    if (type == null) {
                        plugin.getLogger().warning("Unknown entity type '" + name + "'");
                        continue;
                    }
                    try {
                        p.getWorld().spawnEntity(p.getLocation(), type);
                    } catch (IllegalArgumentException ex) {
                        plugin.getLogger().warning("Entity '" + name + "' can't be spawned");
                    }
                }
            }
        }
    }

    // ---------------------------------------------------------------------------------------------------------

    static final class DimensionHop implements Punishment {
        private enum Dim { OVERWORLD, NETHER, END, RANDOM }

        public String id() { return "dimension"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            World from = p.getWorld();
            Dim current = dimOf(from);
            Dim desired = parse(c.getString("dimension"), Dim.NETHER);

            if (desired == current) {
                if (!c.getBoolean("enable_fallback", true)) {
                    plugin.getLogger().warning(p.getName() + " is already in " + current + ", no fallback enabled");
                    return;
                }
                desired = parse(c.getString("fallback"), Dim.RANDOM);
                if (desired == current) desired = Dim.RANDOM;
            }
            if (desired == Dim.RANDOM) {
                List<Dim> options = new ArrayList<>(List.of(Dim.OVERWORLD, Dim.NETHER, Dim.END));
                options.remove(current);
                desired = options.get(ThreadLocalRandom.current().nextInt(options.size()));
            }

            World dest = worldFor(desired);
            if (dest == null) {
                plugin.getLogger().warning("No loaded " + desired + " world to send " + p.getName() + " to");
                return;
            }

            Location here = p.getLocation();
            double scale = current == Dim.OVERWORLD && desired == Dim.NETHER ? 1 / 8.0
                    : current == Dim.NETHER && desired == Dim.OVERWORLD ? 8.0 : 1.0;
            int x = (int) Math.floor(here.getX() * scale);
            int z = (int) Math.floor(here.getZ() * scale);

            Location target = c.getBoolean("safe_teleport", true)
                    ? findSafe(dest, x, z, desired, c.getBoolean("avoid_nether_roof", true), c.getBoolean("summon_dirt_block", true))
                    : new Location(dest, x + 0.5, here.getY(), z + 0.5);
            target.setYaw(here.getYaw());
            target.setPitch(here.getPitch());
            p.teleport(target);
        }

        private static Dim parse(String s, Dim fallback) {
            if (s == null) return fallback;
            try {
                return Dim.valueOf(s.trim().toUpperCase(Locale.ROOT));
            } catch (IllegalArgumentException ex) {
                return fallback;
            }
        }

        private static Dim dimOf(World w) {
            return switch (w.getEnvironment()) {
                case NETHER -> Dim.NETHER;
                case THE_END -> Dim.END;
                default -> Dim.OVERWORLD;
            };
        }

        private static World worldFor(Dim d) {
            World.Environment env = switch (d) {
                case NETHER -> World.Environment.NETHER;
                case END -> World.Environment.THE_END;
                default -> World.Environment.NORMAL;
            };
            for (World w : Bukkit.getWorlds()) if (w.getEnvironment() == env) return w;
            return null;
        }

        private static Location findSafe(World w, int x, int z, Dim d, boolean avoidRoof, boolean dirt) {
            w.getChunkAt(x >> 4, z >> 4); // load it
            if (d == Dim.OVERWORLD) {
                return new Location(w, x + 0.5, w.getHighestBlockYAt(x, z) + 1, z + 0.5);
            }
            int top = d == Dim.NETHER ? (avoidRoof ? 120 : 126) : 120;
            int bottom = d == Dim.NETHER ? 32 : w.getMinHeight() + 1;
            for (int y = top; y > bottom; y--) {
                Block below = w.getBlockAt(x, y - 1, z);
                Block feet = w.getBlockAt(x, y, z);
                Block head = w.getBlockAt(x, y + 1, z);
                Material bt = below.getType();
                if (bt.isSolid() && bt != Material.MAGMA_BLOCK && bt != Material.BEDROCK
                        && feet.isPassable() && !feet.isLiquid() && head.isPassable() && !head.isLiquid()) {
                    return new Location(w, x + 0.5, y, z + 0.5);
                }
            }
            // nowhere safe: carve out a spot (optionally with a dirt block under it)
            int y = 64;
            w.getBlockAt(x, y, z).setType(Material.AIR);
            w.getBlockAt(x, y + 1, z).setType(Material.AIR);
            if (dirt) w.getBlockAt(x, y - 1, z).setType(Material.DIRT);
            return new Location(w, x + 0.5, y, z + 0.5);
        }
    }

    // ---------------------------------------------------------------------------------------------------------

    static final class Delete implements Punishment {
        private static volatile List<String> blockNames;

        public String id() { return "delete"; }

        private static List<String> blockNames() {
            List<String> names = blockNames;
            if (names == null) {
                names = Arrays.stream(Material.values())
                        .filter(m -> !m.isLegacy() && m.isBlock() && !m.isAir())
                        .map(m -> m.name().toLowerCase(Locale.ROOT).replace('_', ' '))
                        .distinct().toList();
                blockNames = names;
            }
            return names;
        }

        private static String normalize(String name) {
            return name.toLowerCase(Locale.ROOT).trim()
                    .replaceFirst("^block of ", "").replaceFirst(" block$", "").replaceFirst(" ore$", "");
        }

        @Override
        public List<String> customTaboos(PunishmentEntry e) {
            boolean exact = e.cfg().getBoolean("exact_match", true);
            List<String> names = exact ? blockNames() : blockNames().stream().map(Delete::normalize).distinct().toList();
            List<String> partial = e.cfg().getStringList("block_name_contains");
            if (partial.isEmpty()) return names;
            List<String> out = new ArrayList<>();
            for (String n : names) if (partial.stream().noneMatch(n::contains)) out.add(n);
            out.addAll(partial);
            return out;
        }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            int radius = Math.max(1, c.getInt("radius", 5));
            Location l = p.getLocation();
            plugin.jobs().add(new DeleteJob(p.getWorld(), l.getBlockX(), l.getBlockY(), l.getBlockZ(),
                    radius, c.getBoolean("cubic", true), taboos, SpawnGuard.of(p.getWorld(), c)));
        }
    }

    static final class ChunkDelete implements Punishment {
        public String id() { return "delete_chunk"; }

        private static boolean exactMode(ConfigurationSection c) {
            String mode = c.getString("match_mode");
            if (mode != null) return mode.equalsIgnoreCase("exact");
            return c.getBoolean("exact_match", false);
        }

        private static java.util.Set<String> ignore(ConfigurationSection c) {
            return c.contains("ignore_words")
                    ? BlockWords.parseIgnore(c.getStringList("ignore_words"))
                    : BlockWords.defaultIgnore();
        }

        @Override
        public List<String> customTaboos(PunishmentEntry e) {
            ConfigurationSection c = e.cfg();
            return BlockWords.vocabulary(Delete.blockNames(), exactMode(c), ignore(c),
                    BlockWords.parseAliases(c.get("aliases")));
        }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            boolean exact = exactMode(c);
            java.util.Map<String, List<String>> aliases = BlockWords.parseAliases(c.get("aliases"));
            Set<String> spoken = BlockWords.dropContained(taboos);
            World world = p.getWorld();

            String scope = c.getString("scope", "chunk").trim().toLowerCase(Locale.ROOT);
            java.util.Iterator<int[]> iterator;
            boolean load = false;
            String what;
            switch (scope) {
                case "loaded" -> {
                    List<int[]> list = new ArrayList<>();
                    for (Chunk ch : world.getLoadedChunks()) list.add(new int[]{ch.getX(), ch.getZ()});
                    iterator = list.iterator();
                    what = "all " + list.size() + " loaded chunks in " + world.getName();
                }
                case "world" -> {
                    int r = Math.max(1, Math.min(2048, c.getInt("world_radius_chunks", 128)));
                    Chunk here = p.getLocation().getChunk();
                    iterator = ChunkDeleteJob.rings(here.getX(), here.getZ(), r);
                    load = true;
                    what = "every explored chunk within " + r + " chunks of " + p.getName() + " in " + world.getName() + " (nearest first)";
                }
                default -> {
                    int radius = Math.max(0, Math.min(32, c.getInt("chunk_radius", 0)));
                    Chunk center = p.getLocation().getChunk();
                    List<int[]> list = new ArrayList<>();
                    for (int dx = -radius; dx <= radius; dx++) {
                        for (int dz = -radius; dz <= radius; dz++) {
                            list.add(new int[]{center.getX() + dx, center.getZ() + dz});
                        }
                    }
                    iterator = list.iterator();
                    what = list.size() + " chunk(s) around " + p.getName();
                }
            }
            SpawnGuard guard = SpawnGuard.of(world, c);
            plugin.getLogger().info("delete_chunk: clearing " + spoken + " in " + what
                    + (guard.active() ? " (spawn protected)" : " (spawn NOT protected)"));
            plugin.jobs().add(new ChunkDeleteJob(world, iterator, load, material -> {
                String name = material.name().toLowerCase(Locale.ROOT).replace('_', ' ');
                return BlockWords.matches(name, spoken, exact, aliases);
            }, plugin.getLogger(), p.getName(), guard));
        }
    }

    static final class Kick implements Punishment {
        public String id() { return "kick"; }

        public void apply(Player p, Set<String> taboos, PunishmentEntry e, CensorCraftPlugin plugin) {
            ConfigurationSection c = e.cfg();
            String message = c.getString("message", "You said a forbidden word.");
            long delay = Math.max(0, Math.round(c.getDouble("delay_seconds", 0) * 20));
            Bukkit.getScheduler().runTaskLater(plugin, () -> {
                if (p.isOnline()) p.kick(Component.text(message));
            }, delay);
        }
    }
}
