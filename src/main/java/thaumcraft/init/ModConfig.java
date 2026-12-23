package thaumcraft.init;

import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.ModConfigSpec.BooleanValue;
import net.neoforged.neoforge.common.ModConfigSpec.ConfigValue;
import net.neoforged.neoforge.common.ModConfigSpec.DoubleValue;
import net.neoforged.neoforge.common.ModConfigSpec.IntValue;

/** Port of 1.12.2 ModConfig: the options of what is ported so far, with their old names, texts and defaults. */
public final class ModConfig {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    static {
        BUILDER.push("graphics");
    }

    public static final BooleanValue LARGE_TAG_TEXT = option("largeTagText", false,
            "Setting this to true will make the amount text in aspect tags twice as large. Useful for certain resolutions and custom fonts.");
    public static final BooleanValue DISABLE_SHADERS = option("disableShaders", false,
            "This setting will disable certain thaumcraft shaders for those who experience FPS drops.");
    public static final BooleanValue NO_STRESS = option("nostress", false,
            "Set to true to disable anxiety triggers like the heartbeat sound.");
    public static final BooleanValue DIAL_BOTTOM = option("dialBottom", false,
            "Set to true to have the wand dial display in the bottom left instead of the top left.");
    public static final BooleanValue CROOKED = option("crooked", true,
            "Hate crooked labels, kittens, puppies and all things awesome? If yes, set this to false.");
    public static final BooleanValue SHOW_GOLEM_EMOTES = option("showGolemEmotes", true,
            "Will golems display emote particles if they recieve orders or encounter problems");
    public static final BooleanValue SHOW_TAGS = option("showTags", false,
            "Item aspects are hidden by default and pressing shift reveals them.",
            "Changing this setting to 'true' will reverse this behaviour and always",
            "display aspects unless shift is pressed.");
    public static final BooleanValue BLUE_BIOME = option("blueBiome", false,
            "Set this to true to get the old blue magical forest back.");

    static {
        BUILDER.pop().push("misc");
    }

    public static final BooleanValue NO_SLEEP = option("noSleep", false,
            "Setting this to true will make you get the recipe book for salis mundus without having to sleep first.");
    public static final BooleanValue WUSS_MODE = option("wussMode", false,
            "Setting this to true disables Warp, Taint spread and similar mechanics. You wuss.");
    public static final BooleanValue ALLOW_CHEAT_SHEET = option("allowCheatSheet", false,
            "Enables a version of the Thauminomicon in creative mode that grants you all the research when you first use it.");

    public static final IntValue SHIELD_RECHARGE = BUILDER.comment("How many milliseconds passes between runic shielding recharge ticks.",
            "Lower values equals faster recharge. Minimum of 500.").defineInRange("shieldRecharge", 2000, 500, Integer.MAX_VALUE);
    public static final IntValue SHIELD_WAIT = BUILDER.comment("How many milliseconds passes after a shield has been reduced to zero",
            "before it can start recharging again. Minimum of 0.").defineInRange("shieldWait", 4000, 0, Integer.MAX_VALUE);
    public static final IntValue SHIELD_COST = BUILDER.comment("How much vis it costs to recharge a single unit of shielding. Minimum of 0.")
            .defineInRange("shieldCost", 1, 0, Integer.MAX_VALUE);

    static {
        BUILDER.pop().push("world");
    }

    public static final IntValue ORE_DENSITY = BUILDER.comment("The % of normal ore amounts that will be spawned. For example 50 will spawn half",
            "the ores while 200 will spawn double. Default 100").worldRestart().defineInRange("oreDensity", 100, 1, 500);
    public static final BooleanValue GENERATE_MAGIC_FOREST = BUILDER.define("generateMagicForest", true);
    public static final IntValue MAGICAL_FOREST_WEIGHT = BUILDER.comment("Higher values increases number of magical forest biomes. If you are using biome",
            "addon mods you probably want to increase this weight quite a bit").worldRestart().defineInRange("biomeMagicalForestWeight", 5, 0, 100);
    public static final DoubleValue TAINT_SPREAD_RATE = BUILDER.comment("The % chance of taint fibres spreading on a block tick.",
            "Setting this to 0 will effectively stop taint fibre spread.").defineInRange("taintSpreadRate", 100.0, 0.0, 500.0);
    public static final IntValue TAINT_SPREAD_AREA = BUILDER.comment("The range at which taint can spread from a taint seed.",
            "This value is only a base and will be modified by flux levels.").defineInRange("taintSpreadArea", 32, 8, 256);
    public static final ConfigValue<String> OVERWORLD_DIM = BUILDER.comment("The dimension considered to be your 'overworld'.",
            "Certain TC structures will only spawn in this dim.").define("overworldDim", "minecraft:overworld");
    public static final ConfigValue<String> OUTER_DIM = BUILDER.comment("The dimension of the outer lands. As in 1.12.2 the mod does not make one.")
            .define("outerDim", "thaumcraft:outer_lands");
    public static final BooleanValue GENERATE_AURA = BUILDER.define("generateAura", true);
    public static final BooleanValue GENERATE_STRUCTURE = BUILDER.define("generateStructure", true);
    public static final BooleanValue GENERATE_CINNABAR = BUILDER.define("generateCinnabar", true);
    public static final BooleanValue GENERATE_AMBER = BUILDER.define("generateAmber", true);
    public static final BooleanValue GENERATE_QUARTZ = BUILDER.define("generateQuartz", true);
    public static final BooleanValue GENERATE_CRYSTALS = BUILDER.define("generateCrystals", true);
    public static final BooleanValue GENERATE_TREES = BUILDER.define("generateTrees", true);
    public static final ConfigValue<String> REGEN_KEY = BUILDER.comment("This key is used to keep track of which chunk have been generated/regenerated.",
            "Changing it will cause the regeneration code to run again, so only change it if you want it to happen.",
            "Useful to regen only one world feature at a time.").define("regenKey", "DEFAULT");
    // regenAura of 1.12 did nothing: the aura of old chunks is made anyway
    public static final BooleanValue REGEN_STRUCTURE = BUILDER.define("regenStructure", false);
    public static final BooleanValue REGEN_CINNABAR = BUILDER.define("regenCinnabar", false);
    public static final BooleanValue REGEN_AMBER = BUILDER.define("regenAmber", false);
    public static final BooleanValue REGEN_QUARTZ = BUILDER.define("regenQuartz", false);
    public static final BooleanValue REGEN_CRYSTALS = BUILDER.define("regenCrystals", false);
    public static final BooleanValue REGEN_TREES = BUILDER.define("regenTrees", false);

    public static final BooleanValue ALLOW_SPAWN_ANGRY_ZOMBIE = BUILDER.define("allowSpawnAngryZombie", true);
    public static final BooleanValue ALLOW_SPAWN_FIRE_BAT = BUILDER.define("allowSpawnFireBat", true);
    public static final BooleanValue ALLOW_SPAWN_WISP = BUILDER.define("allowSpawnWisp", true);
    public static final BooleanValue ALLOW_SPAWN_PECH = BUILDER.define("allowSpawnPech", true);
    public static final BooleanValue ALLOW_SPAWN_ELDER = BUILDER.define("allowSpawnElder", true);
    public static final BooleanValue ALLOW_CHAMPION_MOBS = BUILDER.comment("Setting this to false will disable spawning champion mobs. Even when false they will still",
            "have a greatly reduced chance of spawning in certain dangerous places.").define("allowChampionMobs", true);

    public static final ModConfigSpec SPEC = BUILDER.pop().build();

    private static BooleanValue option(String name, boolean value, String... comment) {
        return BUILDER.comment(comment).define(name, value);
    }

    private ModConfig() {}
}
