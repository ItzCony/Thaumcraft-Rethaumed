package thaumcraft.api;

import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.level.block.Block;

/** Port of 1.12.2 ThaumcraftMaterials. */
public final class ThaumcraftMaterials {
    private static final TagKey<Item> INGOT_THAUMIUM = tag("c", "ingots/thaumium");
    private static final TagKey<Item> INGOT_VOID = tag("c", "ingots/void");
    public static final TagKey<Item> INGOT_BRASS = tag("c", "ingots/brass");
    public static final TagKey<Item> REPAIRS_ROBES = tag("thaumcraft", "repairs_robes");

    public static final ToolMaterial TOOLMAT_THAUMIUM =
            new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 500, 7.0F, 2.5F, 22, INGOT_THAUMIUM);
    public static final ToolMaterial TOOLMAT_ELEMENTAL =
            new ToolMaterial(BlockTags.INCORRECT_FOR_DIAMOND_TOOL, 1500, 9.0F, 3.0F, 18, INGOT_THAUMIUM);
    /** 1.12 harvest level 4: one more than diamond. */
    public static final ToolMaterial TOOLMAT_VOID =
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 150, 8.0F, 3.0F, 10, INGOT_VOID);

    /** 1.12 ItemCrimsonBlade.toolMatCrimsonVoid. */
    public static final ToolMaterial TOOLMAT_CRIMSON_VOID =
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 200, 8.0F, 3.5F, 20, INGOT_VOID);

    /** 1.12 ItemPrimalCrusher.material. */
    public static final ToolMaterial TOOLMAT_PRIMALVOID =
            new ToolMaterial(BlockTags.INCORRECT_FOR_NETHERITE_TOOL, 500, 8.0F, 4.0F, 20, INGOT_VOID);
    /** What pickaxes and shovels dig, and the taint. */
    public static final TagKey<Block> MINEABLE_WITH_CRUSHER =
            TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("thaumcraft", "mineable/primal_crusher"));
    public static final ArmorMaterial ARMORMAT_THAUMIUM =
            armor("thaumium", 25, 2, 5, 6, 2, 25, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, INGOT_THAUMIUM);
    public static final ArmorMaterial ARMORMAT_VOID =
            armor("void", 10, 3, 6, 8, 3, 10, SoundEvents.ARMOR_EQUIP_CHAIN, 1.0F, INGOT_VOID);

    public static final ArmorMaterial ARMORMAT_VOIDROBE =
            armor("void_robe", 18, 4, 7, 9, 4, 10, SoundEvents.ARMOR_EQUIP_LEATHER, 2.0F, INGOT_VOID);
    public static final ArmorMaterial ARMORMAT_FORTRESS =
            armor("fortress", 40, 3, 6, 7, 3, 25, SoundEvents.ARMOR_EQUIP_IRON, 3.0F, INGOT_THAUMIUM);

    public static final ArmorMaterial ARMORMAT_CULTIST_PLATE =
            armor("cultist_plate", 18, 2, 5, 6, 2, 13, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, ItemTags.REPAIRS_IRON_ARMOR);
    public static final ArmorMaterial ARMORMAT_CULTIST_ROBE =
            armor("cultist_robe", 17, 2, 4, 5, 2, 13, SoundEvents.ARMOR_EQUIP_CHAIN, 0.0F, ItemTags.REPAIRS_IRON_ARMOR);
    public static final ArmorMaterial ARMORMAT_CULTIST_LEADER =
            armor("cultist_leader", 30, 3, 6, 7, 3, 20, SoundEvents.ARMOR_EQUIP_IRON, 1.0F, ItemTags.REPAIRS_IRON_ARMOR);
    /** 1.12: plain iron with its own texture. */
    public static final ArmorMaterial ARMORMAT_CULTIST_BOOTS =
            armor("cultist_boots", 15, 2, 5, 6, 2, 9, SoundEvents.ARMOR_EQUIP_IRON, 0.0F, ItemTags.REPAIRS_IRON_ARMOR);

    /** 1.12 ARMORMAT_SPECIAL: its pieces differ in looks and in what repairs them. */
    public static ArmorMaterial special(String asset, TagKey<Item> repairs) {
        return armor(asset, 25, 1, 2, 3, 1, 25, SoundEvents.ARMOR_EQUIP_LEATHER, 1.0F, repairs);
    }

    private static ArmorMaterial armor(String asset, int durability, int boots, int legs, int chest, int helmet, int enchantability,
            Holder<SoundEvent> sound, float toughness, TagKey<Item> repairs) {
        return new ArmorMaterial(durability,
                Map.of(ArmorType.BOOTS, boots, ArmorType.LEGGINGS, legs, ArmorType.CHESTPLATE, chest, ArmorType.HELMET, helmet),
                enchantability, sound, toughness, 0.0F, repairs,
                ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath("thaumcraft", asset)));
    }

    private static TagKey<Item> tag(String namespace, String path) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath(namespace, path));
    }

    private ThaumcraftMaterials() {}
}
