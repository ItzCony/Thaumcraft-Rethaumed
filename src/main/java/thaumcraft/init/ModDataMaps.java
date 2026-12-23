package thaumcraft.init;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStackTemplate;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.aspects.AspectEntry;
import thaumcraft.api.aspects.AspectList;

/**
 * Data maps replacing the hard coded 1.12.2 ConfigAspects tables
 * ({@code data/<ns>/data_maps/item/aspects.json}, {@code data/<ns>/data_maps/entity_type/aspects.json}).
 * Other mods and datapacks can add or override entries the normal data map way.
 */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ModDataMaps {
    public static final DataMapType<Item, AspectEntry> ITEM_ASPECTS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aspects"), Registries.ITEM, AspectEntry.CODEC)
            .synced(AspectEntry.CODEC, false)
            .build();

    public static final DataMapType<EntityType<?>, AspectList> ENTITY_ASPECTS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "aspects"), Registries.ENTITY_TYPE, AspectEntry.ASPECT_MAP_CODEC)
            .synced(AspectEntry.ASPECT_MAP_CODEC, false)
            .build();

    /**
     * 1.12 IMC message championWhiteList: which monsters may be champions, and how much likelier than one in a hundred.
     * Thaumcraft sent its own list to the mod "Thaumcraft", but it is called "thaumcraft", so none of those ever became one in 1.12.
     */
    public static final DataMapType<EntityType<?>, Integer> CHAMPIONS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "champions"), Registries.ENTITY_TYPE, Codec.INT)
            .build();

    /** 1.12 ThaumcraftApi.addWarpToItem: how much warp the making of an item gives. */
    public static final DataMapType<Item, Integer> CRAFTING_WARP = DataMapType
            .builder(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "crafting_warp"), Registries.ITEM, ExtraCodecs.POSITIVE_INT)
            .build();

    @SubscribeEvent
    static void register(RegisterDataMapTypesEvent event) {
        event.register(ITEM_ASPECTS);
        event.register(CRAFTING_WARP);
        event.register(SMELTING_BONUS);
        event.register(SPECIAL_MINING_RESULT);
        event.register(ENTITY_ASPECTS);
        event.register(CHAMPIONS);
    }

    /** 1.12 ThaumcraftApi.addSmeltingBonus: what an infernal furnace may give on top, tried once and once more for each bellows. */
    public record SmeltingBonus(ItemStackTemplate result, float chance) {
        public static final Codec<SmeltingBonus> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(SmeltingBonus::result),
                Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 0.33F).forGetter(SmeltingBonus::chance)
        ).apply(i, SmeltingBonus::new));
    }

    public static final DataMapType<Item, List<SmeltingBonus>> SMELTING_BONUS = DataMapType
            .builder(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "smelting_bonus"), Registries.ITEM, SmeltingBonus.CODEC.listOf())
            .build();

    /** 1.12 Utils.addSpecialMiningResult: what a refining tool may make of a drop. */
    public record MiningResult(ItemStackTemplate result, float chance) {
        public static final Codec<MiningResult> CODEC = RecordCodecBuilder.create(i -> i.group(
                ItemStackTemplate.CODEC.fieldOf("result").forGetter(MiningResult::result),
                Codec.FLOAT.optionalFieldOf("chance", 1.0F).forGetter(MiningResult::chance)
        ).apply(i, MiningResult::new));
    }

    public static final DataMapType<Item, MiningResult> SPECIAL_MINING_RESULT = DataMapType
            .builder(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "special_mining_result"), Registries.ITEM, MiningResult.CODEC)
            .build();

    private ModDataMaps() {}
}
