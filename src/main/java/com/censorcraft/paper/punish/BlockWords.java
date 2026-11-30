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
        add(m, "plant plants greenery nature natural green", "grass|fern|bush|vine|kelp|seagrass|sapling|flower|bamboo|cactus|azalea|moss|lily pad|sugar cane|leaves|lichen|roots|tulip|poppy|dandelion");
        add(m, "flower flowers bloom blossom petals", "tulip|poppy|dandelion|orchid|allium|bluet|daisy|cornflower|lily|rose|peony|lilac|torchflower|pitcher|sunflower|petals|blossom|azalea");
        add(m, "garden gardening yard park lawn", "flower|grass|fern|farmland|tulip|poppy|dandelion|rose|peony|lilac|leaves|bush|composter|path|fence");
        add(m, "farm", "wheat|carrot|potato|beetroot|melon|pumpkin|hay block|farmland|sweet berry|cocoa|sugar cane|bamboo|composter|cake|kelp|egg|wool|fence|gate|grass block");
        add(m, "farming farmer crop crops field food", "wheat|carrot|potato|beetroot|melon|pumpkin|hay block|farmland|sweet berry|cocoa|sugar cane|bamboo|composter|cake|kelp");
        add(m, "harvest", "wheat|carrot|potato|beetroot|melon|pumpkin|hay block|farmland|sweet berry|cocoa|sugar cane|bamboo|composter|cake|kelp|leaves|orange|terracotta");
        add(m, "fruit vegetable vegetables veggie veggies", "melon|pumpkin|carrot|potato|beetroot|sweet berry|cocoa");
        add(m, "cake dessert sweet sweets candy sugar snack dinner lunch breakfast hungry eat eating", "cake|sugar cane|honey|melon|pumpkin|hay block|candle");
        add(m, "bush bushes shrub", "bush|leaves|azalea|dead bush|berry");
        add(m, "mushroom mushrooms fungus fungi shroom shrooms", "mushroom|fungus|shroom|nylium|roots");
        add(m, "moss mossy moist", "moss|vine|lichen|azalea|clay");
        add(m, "cactus desert dry arid", "sand|sandstone|cactus|dead bush|terracotta|red sand");
        add(m, "hot", "sand|sandstone|cactus|dead bush|terracotta|red sand|fire|campfire|magma|lava|torch|lantern|netherrack|soul fire|shroomlight");
        add(m, "bamboo panda", "bamboo|scaffolding");
        add(m, "spring blossoming", "flower|grass|leaves|cherry|petals|sapling|azalea|tulip|poppy");
        add(m, "autumn fall", "leaves|pumpkin|hay block|orange|terracotta|sweet berry|carrot");
        add(m, "summer sunny beach vacation holiday", "sand|sandstone|sunflower|water|glass|grass|coral|sea pickle|kelp|lily");
        add(m, "winter cold freeze freezing frozen snow snowy icy chilly christmas", "ice|snow|powder snow|spruce|frosted|packed ice|blue ice");
        add(m, "swamp bog marsh", "mangrove|lily pad|vine|mud|moss|clay|water|slime|sapling|fern");
        add(m, "tropical island paradise", "jungle|bamboo|cocoa|melon|vine|sand|water|coral|kelp|sea|leaves");
        add(m, "dirt earth soil ground mud muddy clay dig digging", "dirt|grass block|podzol|mycelium|mud|farmland|clay|gravel|rooted|moss");
        add(m, "stone rock rocks rocky boulder pebble pebbles cobble", "cobble|deepslate|andesite|diorite|granite|tuff|basalt|blackstone|calcite|dripstone|obsidian|stone");
        add(m, "sand sandy dune dunes", "sand|sandstone|suspicious sand");
        add(m, "gravel road street path trail way sidewalk", "path|gravel|cobble|stone brick|slab|rail|carpet|dirt path");
        add(m, "mountain mountains hill hills cliff cliffs peak valley canyon", "stone|andesite|diorite|granite|tuff|calcite|deepslate|ore|dripstone|snow|ice|gravel|powder snow");
        add(m, "cave caves cavern underground dungeon dungeons tunnel tunnels", "stone|deepslate|ore|tuff|dripstone|amethyst|calcite|moss|glow lichen|azalea|spore blossom|sculk|cobweb|spawner|rail|torch");
        add(m, "mine mines mining miner", "ore|deepslate|stone|tuff|rail|torch|ladder|raw|ancient debris|tnt|gravel|cobble");
        add(m, "ore ores mineral minerals", "ore|ancient debris|raw");
        add(m, "volcano volcanic eruption", "lava|magma|basalt|blackstone|obsidian|netherrack|fire");
        add(m, "lava magma molten", "lava|magma|fire|obsidian|basalt|blackstone");
        add(m, "brick bricks masonry stonework", "brick");
        add(m, "metal metals metallic steel", "iron|gold|copper|netherite|chain|anvil|lightning rod|hopper|cauldron|bars|rail");
        add(m, "gem gems gemstone jewel jewels jewelry crystal crystals crystalline", "diamond|emerald|amethyst|lapis|quartz|redstone|calcite");
        add(m, "treasure rich money cash wealth wealthy loot gold golden", "gold|diamond|emerald|ancient debris|netherite|chest|beacon|lapis|raw");
        add(m, "precious valuable expensive shiny sparkle sparkly glitter glitzy fancy luxury", "diamond|emerald|gold|netherite|amethyst|beacon|lapis|quartz|purpur|glowstone");
        add(m, "shine", "diamond|emerald|gold|netherite|amethyst|beacon|lapis|quartz|purpur|glowstone|torch|lantern|sea lantern|shroomlight|froglight|candle|lamp|campfire|end rod|light");
        add(m, "cheap basic simple starter starting common poor", "dirt|cobble|stone|plank|log|sand|gravel|grass block|leaves");
        add(m, "hard solid strong heavy sturdy", "obsidian|netherite|anvil|reinforced deepslate|iron|diamond|deepslate|stone");
        add(m, "soft fluffy cozy comfy cushion", "wool|carpet|snow|sand|gravel|moss|powder snow|^bed");
        add(m, "water ocean sea lake river pond pool swim swimming wet rain fish fishing aquatic underwater drown", "water|kelp|seagrass|coral|sponge|prismarine|sea pickle|lily pad|ice|conduit|sea lantern|bubble");
        add(m, "coral reef reefs", "coral|sea pickle|sponge|kelp|seagrass|prismarine");
        add(m, "bath bathroom shower tub sink toilet", "cauldron|water|glass|quartz|smooth quartz|bars");
        add(m, "fire flame flames burn burning burnt heat warm warmth bonfire", "fire|campfire|magma|lava|torch|lantern|netherrack|soul fire|shroomlight");
        add(m, "light lights lamp lamps lantern lanterns bright glow glowing lighting", "torch|lantern|glowstone|sea lantern|shroomlight|froglight|candle|lamp|campfire|end rod|beacon|light");
        add(m, "candle candles birthday", "candle|cake");
        add(m, "sun sunshine daytime day sunlight sunset sunrise", "daylight detector|glowstone|sunflower|torch|shroomlight");
        add(m, "moon night nighttime star stars space galaxy universe cosmic dark darkness", "end stone|obsidian|glowstone|end rod|black|sculk|deepslate|soul|coal|crying obsidian");
        add(m, "sky clouds cloud air heaven", "glass|light blue|white wool|snow|powder snow|end rod");
        add(m, "nether hell hellish underworld inferno demon demons devil", "netherrack|nether|soul|basalt|blackstone|crimson|warped|glowstone|magma|quartz|ancient debris|shroomlight|lava|fire|wart");
        add(m, "end ender endermen enderman dragon dragons dimension portal portals teleport teleporting", "end stone|end rod|end portal|end gateway|chorus|purpur|obsidian|dragon egg|dragon head|nether portal|crying obsidian|respawn anchor");
        add(m, "magic magical enchant enchanted enchanting wizard witch spell spells potion potions sorcery", "enchanting table|brewing stand|cauldron|bookshelf|lectern|end rod|amethyst|crying obsidian|respawn anchor|beacon");
        add(m, "book books library libraries read reading study school learn", "bookshelf|lectern|enchanting table|chiseled bookshelf");
        add(m, "danger dangerous deadly kill killer death die dying dead trap traps risky", "lava|fire|magma|cactus|tnt|cobweb|wither rose|sweet berry|powder snow|pointed dripstone|soul fire|sculk|skull|tripwire|pressure plate");
        add(m, "spooky scary ghost haunted horror evil creepy halloween", "sculk|soul|skull|cobweb|spawner|jack o lantern|pumpkin|candle|bone|deepslate|wither rose|blackstone");
        add(m, "monster monsters mob mobs zombie zombies skeleton skeletons creeper creepers spider spiders undead", "spawner|skull|head|sculk|cobweb|trial spawner|bone|soul sand");
        add(m, "web webs", "cobweb");
        add(m, "bomb bombs explosion explosive dynamite blast blasting", "tnt|respawn anchor|fire|obsidian");
        add(m, "poison poisonous toxic wither", "wither rose|sculk|soul sand|soul soil|skull|slime|sweet berry");
        add(m, "skull skulls head heads face", "skull|head");
        add(m, "pumpkin pumpkins", "pumpkin|jack o lantern");
        add(m, "bone bones", "bone");
        add(m, "trial vault vaults chamber chambers", "trial spawner|vault|crafter|copper|tuff");
        add(m, "ruin ruins ruined ancient old temple pyramid tomb tombs archaeology", "sandstone|mossy|cracked|ancient debris|chiseled|suspicious sand|suspicious gravel|moss|vine|cobweb|deepslate brick|tnt");
        add(m, "house houses home homes buildings base bases hut cabin shack shelter room rooms apartment", "plank|brick|stairs|slab|door|glass|wall|fence|^bed|chest|crafting table|furnace|torch|lantern|carpet|bookshelf");
        add(m, "building", "plank|brick|stairs|slab|door|glass|wall|fence|^bed|chest|crafting table|furnace|torch|lantern|carpet|bookshelf|log|stone|concrete|terracotta|scaffolding");
        add(m, "build builds built builder construction construct", "plank|brick|stairs|slab|door|glass|wall|fence|log|stone|concrete|terracotta|scaffolding");
        add(m, "castle castles fort fortress palace king queen royal kingdom throne", "stone brick|cobble|wall|gold|purpur|quartz|diamond|beacon|banner|carpet|deepslate brick|iron bars|door|stairs");
        add(m, "wall walls barrier barriers border fence fences fencing prison jail cage", "wall|fence|iron bars|glass|brick|cobble|barrier");
        add(m, "door doors gate gates entrance exit enter entry", "door|gate|trapdoor");
        add(m, "window windows glass glasses", "glass|pane");
        add(m, "roof roofs ceiling floor floors tile tiles flooring", "stairs|slab|plank|terracotta|carpet|tile|brick|deepslate tile");
        add(m, "stair stairs step steps staircase", "stairs|slab");
        add(m, "bridge bridges", "plank|slab|stairs|fence|rail|scaffolding");
        add(m, "pillar pillars column columns tower towers", "pillar|quartz|purpur|stone brick|log|deepslate|chiseled|wall");
        add(m, "ladder ladders climb climbing scaffold scaffolding", "ladder|scaffolding|vine|weeping vines|twisting vines");
        add(m, "sleep sleeping sleepy tired nap bedtime", "^bed");
        add(m, "furniture decor decoration decorations decorate decorating", "^bed|chest|table|loom|barrel|bookshelf|lectern|banner|carpet|flower pot|candle|lantern|head|glazed terracotta|glass");
        add(m, "pretty cute nice beautiful art artistic lovely gorgeous aesthetic", "flower|banner|carpet|candle|lantern|flower pot|glazed terracotta|stained glass|amethyst|azalea|cherry|petals|moss|tulip|rose");
        add(m, "cloth clothes clothing fabric rug rugs blanket blankets", "wool|carpet|banner|^bed");
        add(m, "color colors colour colours colorful colourful rainbow paint painting dye dyed", "wool|concrete|terracotta|glass|carpet|banner|candle|shulker box|glazed|concrete powder|^bed");
        add(m, "chest chests storage inventory stash box boxes container containers", "chest|barrel|shulker|ender chest");
        add(m, "craft crafting crafter workstation workshop work job tool tools", "crafting table|furnace|smithing|anvil|grindstone|stonecutter|loom|cartography|fletching|blast furnace|smoker|brewing|enchanting|lectern|composter|cauldron|barrel");
        add(m, "smith smithing blacksmith forge forging weapon weapons armor", "anvil|smithing table|grindstone|blast furnace|furnace|iron|netherite|gold");
        add(m, "kitchen cook cooking cooks bake baking oven stove grill barbecue bbq", "furnace|smoker|blast furnace|campfire|cauldron|composter|barrel|cake");
        add(m, "table tables desk desks", "table|crafting table|enchanting table|smithing table|cartography table|fletching table");
        add(m, "redstone tech technology electric electricity electronic machine machines power circuit circuits computer computers robot robots wire wires wiring automatic automation", "redstone|piston|repeater|comparator|observer|dispenser|dropper|hopper|lever|button|pressure plate|tripwire|target|daylight detector|note block|lamp|rail|tnt|sculk sensor|lightning rod|crafter");
        add(m, "rail rails train trains railway railroad subway track tracks minecart", "rail");
        add(m, "music song songs sing singing noise sound loud radio concert band", "note block|jukebox|bell|sculk sensor");
        add(m, "bell bells ring ringing", "bell");
        add(m, "honey bee bees beehive hive sticky", "honey|honeycomb|bee nest|beehive|slime");
        add(m, "slime slimy bouncy bounce goo", "slime|honey|mud");
        add(m, "frog frogs toad", "froglight|frogspawn|lily pad|mud|mangrove|slime");
        add(m, "egg eggs", "egg|frogspawn");
        add(m, "turtle turtles", "turtle egg|sea pickle|seagrass|sand");
        add(m, "animal animals pet pets barn", "hay block|egg|wool|fence|gate|grass block");
        add(m, "sniffer sniffers", "sniffer egg|torchflower|pitcher|moss");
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
