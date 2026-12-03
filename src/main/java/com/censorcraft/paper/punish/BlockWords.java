package com.censorcraft.paper.punish;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Pure-Java matching rules for delete_chunk: which spoken words refer to which block names.
 * Block names are lowercase with spaces, e.g. "stripped oak log".
 */
final class BlockWords {

    private BlockWords() {}

    /** Grammar words that only appear in block names like "lily of the valley". Never triggers on their own. */
    private static final Set<String> GRAMMAR_WORDS = Set.of("the", "and", "with", "for", "its");

    /** Words that appear in block names but never trigger on their own. Empty by default: everything triggers. */
    static Set<String> defaultIgnore() {
        return Set.of();
    }

    /** The big "everyday words" list (opt in with `aliases: broad`). "say X" -> delete every block whose name contains one of these fragments ("^word" = whole word only). */
    static Map<String, List<String>> broadAliases() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        add(m, "wood wooden", "log|wood|plank|stem|hyphae");
        add(m, "woods", "log|wood|plank|stem|hyphae|leaves|sapling|vine|bamboo|cocoa|azalea|mangrove roots|propagule");
        add(m, "tree trees forest jungle", "log|leaves|sapling|wood|vine|bamboo|cocoa|azalea|mangrove roots|propagule");
        add(m, "leaf leaves foliage", "leaves|azalea|petals");
        add(m, "plant plants", "grass|fern|bush|vine|kelp|seagrass|sapling|flower|bamboo|cactus|azalea|moss|lily pad|sugar cane|leaves|lichen|roots|tulip|poppy|dandelion");
        add(m, "flower flowers", "tulip|poppy|dandelion|orchid|allium|bluet|daisy|cornflower|lily|rose|peony|lilac|torchflower|pitcher|sunflower|petals|blossom|azalea");
        add(m, "bush bushes shrub", "bush|leaves|azalea|dead bush|berry");
        add(m, "mushroom mushrooms fungus fungi shroom shrooms", "mushroom|fungus|shroom|nylium|roots");
        add(m, "moss mossy", "moss|vine|lichen|azalea|clay");
        add(m, "bamboo", "bamboo|scaffolding");
        add(m, "snow", "snow|powder snow");
        add(m, "sand", "sand|suspicious sand");
        add(m, "ore", "ore|ancient debris|raw");
        add(m, "metal", "iron|gold|copper|netherite|chain|anvil|lightning rod|hopper|cauldron|bars|rail");
        add(m, "water ocean sea lake", "water|kelp|seagrass|coral|sponge|prismarine|sea pickle|lily pad|ice|conduit|sea lantern|bubble");
        add(m, "coral reef reefs", "coral|sea pickle|sponge|kelp|seagrass|prismarine");
        add(m, "fire flame flames", "fire|campfire|magma|lava|torch|lantern|netherrack|soul fire|shroomlight");
        add(m, "light lights lamp lamps lantern lanterns", "torch|lantern|glowstone|sea lantern|shroomlight|froglight|candle|lamp|campfire|end rod|beacon|light");
        add(m, "book books", "bookshelf|lectern|enchanting table|chiseled bookshelf");
        add(m, "web webs", "cobweb");
        add(m, "skull skulls head heads", "skull|head");
        add(m, "pumpkin pumpkins", "pumpkin|jack o lantern");
        add(m, "bone bones", "bone");
        add(m, "trial vault vaults chamber chambers", "trial spawner|vault|crafter|copper|tuff");
        add(m, "ruin ruins ruined ancient old temple pyramid tomb tombs archaeology", "sandstone|mossy|cracked|ancient debris|chiseled|suspicious sand|suspicious gravel|moss|vine|cobweb|deepslate brick|tnt");
        add(m, "house houses home homes buildings base bases hut cabin shack shelter room rooms apartment", "plank|brick|stairs|slab|door|glass|wall|fence|^bed|chest|crafting table|furnace|torch|lantern|carpet|bookshelf");
        add(m, "door doors gate gates", "door|gate|trapdoor");
        add(m, "window windows glass glasses", "glass|pane");
        add(m, "stair stairs step steps staircase", "stairs|slab");
        add(m, "scaffold scaffolding", "scaffolding");
        add(m, "vine vines", "vine|weeping vines|twisting vines");
        add(m, "chest chests", "chest|ender chest");
        add(m, "table tables", "table|crafting table|enchanting table|smithing table|cartography table|fletching table");
        add(m, "honey", "honey|honeycomb");
        add(m, "bee bees beehive hive", "bee nest|beehive");
        add(m, "egg eggs", "egg|frogspawn");
        add(m, "turtle turtles", "turtle egg");
        add(m, "sniffer sniffers", "sniffer egg");
        addHomophones(m);
        return m;
    }

    /** Like add(), but the whole phrase is ONE trigger ("deep slate"), not separate words. */
    private static void phrase(Map<String, List<String>> m, String phrase, String fragments) {
        m.put(phrase, List.of(fragments.split("\\|")));
    }

    private static void add(Map<String, List<String>> m, String words, String fragments) {
        List<String> list = List.of(fragments.split("\\|"));
        for (String w : words.split(" ")) m.merge(w, list, (a, b) -> {
            List<String> merged = new ArrayList<>(a);
            for (String f : b) if (!merged.contains(f)) merged.add(f);
            return merged;
        });
    }

    /** Default: exact block words (with plurals / partial names, handled elsewhere) plus a few close synonyms. */
    static Map<String, List<String>> closeAliases() {
        Map<String, List<String>> m = new LinkedHashMap<>();
        add(m, "wood woods wooden", "log|wood|plank|stem|hyphae");
        add(m, "leaf", "leaves");
        add(m, "rock rocks", "^stone|cobble|deepslate|andesite|diorite|granite|tuff|basalt|blackstone");
        add(m, "stone stones", "cobblestone");
        add(m, "soil earth", "dirt|grass block|podzol|farmland|rooted dirt");
        add(m, "sand", "sandstone");
        addHomophones(m);
        return m;
    }

    private static void addHomophones(Map<String, List<String>> m) {
        // Whisper often writes block names as the nearest everyday word or as two words: map those back
        add(m, "tough tuff", "tuff");
        add(m, "skulk sculk", "sculk");
        phrase(m, "deep slate", "deepslate");
        phrase(m, "cobble stone", "cobble");
        phrase(m, "red stone", "redstone");
        phrase(m, "glow stone", "glowstone");
        phrase(m, "black stone", "blackstone");
        phrase(m, "sand stone", "sandstone");
        phrase(m, "lode stone", "lodestone");
        phrase(m, "load stone", "lodestone");
        phrase(m, "nether rack", "netherrack");
    }

    /** Reads an {@code aliases:} config value (a map of word -> list). null means "use the defaults". */
    static Map<String, List<String>> parseAliases(Object raw) {
        if (raw == null) return closeAliases();
        if (raw instanceof String preset) {
            return switch (preset.trim().toLowerCase(Locale.ROOT)) {
                case "broad", "big", "all" -> broadAliases();
                case "none", "off" -> new LinkedHashMap<>();
                default -> closeAliases();
            };
        }
        Map<?, ?> map = raw instanceof org.bukkit.configuration.ConfigurationSection cs ? cs.getValues(false)
                : raw instanceof Map<?, ?> m ? m : null;
        Map<String, List<String>> out = new LinkedHashMap<>();
        if (map == null) return out;
        for (Map.Entry<?, ?> e : map.entrySet()) {
            List<String> values = new ArrayList<>();
            if (e.getValue() instanceof Iterable<?> it) {
                for (Object o : it) values.add(String.valueOf(o).toLowerCase(Locale.ROOT).trim());
            } else if (e.getValue() != null) {
                values.add(String.valueOf(e.getValue()).toLowerCase(Locale.ROOT).trim());
            }
            out.put(String.valueOf(e.getKey()).toLowerCase(Locale.ROOT).trim(), values);
        }
        return out;
    }

    /** Every word/phrase that can trigger the punishment (also with plural endings). */
    static List<String> vocabulary(List<String> blockNames, boolean exact, Set<String> ignore,
                                   Map<String, List<String>> aliases) {
        Set<String> vocab = new LinkedHashSet<>(blockNames);
        if (!exact) {
            for (String name : blockNames) {
                for (String token : name.split(" ")) {
                    if (token.length() >= 3 && !GRAMMAR_WORDS.contains(token) && !ignore.contains(token)) vocab.add(token);
                }
            }
            vocab.addAll(aliases.keySet());
        }
        Set<String> all = new LinkedHashSet<>(vocab);
        for (String w : vocab) {
            all.add(w + "s");
            all.add(w + "es");
        }
        return new ArrayList<>(all);
    }

    /** "oak log" contains "oak" and "log": keep only the longest phrases so one word can't fire several rules. */
    static Set<String> dropContained(Set<String> spoken) {
        Set<String> keep = new LinkedHashSet<>();
        for (String a : spoken) {
            boolean inside = false;
            for (String b : spoken) {
                if (!a.equals(b) && (" " + b + " ").contains(" " + a + " ")) {
                    inside = true;
                    break;
                }
            }
            if (!inside) keep.add(a);
        }
        return keep;
    }

    private static List<String> forms(String s) {
        List<String> f = new ArrayList<>(3);
        f.add(s);
        if (s.endsWith("es") && s.length() > 4) f.add(s.substring(0, s.length() - 2));
        if (s.endsWith("s") && s.length() > 3) f.add(s.substring(0, s.length() - 1));
        f.add(s.endsWith("s") ? s + "es" : s + "s");
        return f;
    }

    static boolean matches(String blockName, Set<String> spoken, boolean exact, Map<String, List<String>> aliases) {
        String padded = " " + blockName + " ";
        for (String s : spoken) {
            for (String form : forms(s)) {
                if (blockName.equals(form)) return true;
                if (exact) continue;
                if (padded.contains(" " + form + " ")) return true;
                List<String> fragments = aliases.get(form);
                if (fragments != null) {
                    for (String fragment : fragments) {
                        if (fragment.startsWith("^")) {
                            String word = fragment.substring(1);
                            if (padded.contains(" " + word + " ") || padded.contains(" " + word + "s ")) return true;
                        } else if (blockName.contains(fragment)) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }

    static Set<String> parseIgnore(List<String> configured) {
        Set<String> s = new HashSet<>();
        for (String w : configured) s.add(w.toLowerCase(Locale.ROOT).trim());
        return s;
    }
}
