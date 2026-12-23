package thaumcraft.client.renderers.entity;

import java.util.Optional;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.monster.zombie.BabyZombieModel;
import net.minecraft.client.model.monster.zombie.ZombieModel;
import net.minecraft.client.renderer.entity.AbstractZombieRenderer;
import net.minecraft.client.renderer.entity.ArmorModelSet;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ZombieRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.EquipmentAsset;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.minecraft.world.item.equipment.Equippable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.ThaumcraftMaterials;
import thaumcraft.common.entities.monster.EntityInhabitedZombie;

/** Port of 1.12.2 RenderInhabitedZombie. */
public class RenderInhabitedZombie extends AbstractZombieRenderer<EntityInhabitedZombie, ZombieRenderState, ZombieModel<ZombieRenderState>> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "textures/entity/czombie.png");
    private static final ResourceKey<EquipmentAsset> OLD_PLATE = ResourceKey.create(EquipmentAssets.ROOT_ID, Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "zombie_plate"));

    public RenderInhabitedZombie(EntityRendererProvider.Context context) {
        super(context, new ZombieModel<>(context.bakeLayer(ModelLayers.ZOMBIE)), new ZombieModel<>(RenderBrainyZombie.baby().bakeRoot()),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_ARMOR, context.getModelSet(), ZombieModel<ZombieRenderState>::new),
                ArmorModelSet.bake(ModelLayers.ZOMBIE_BABY_ARMOR, context.getModelSet(), BabyZombieModel<ZombieRenderState>::new));
    }

    @Override
    public ZombieRenderState createRenderState() {
        return new ZombieRenderState();
    }

    @Override
    public void extractRenderState(EntityInhabitedZombie zombie, ZombieRenderState state, float partialTicks) {
        super.extractRenderState(zombie, state, partialTicks);
        wearOut(state.headEquipment);
        wearOut(state.chestEquipment);
        wearOut(state.legsEquipment);
    }

    /** 1.12 ItemCultistPlateArmor: the plate of the cult looks battered on it. The state has stacks of its own. */
    private static void wearOut(ItemStack armor) {
        Equippable worn = armor.get(DataComponents.EQUIPPABLE);
        if (worn != null && worn.assetId().equals(Optional.of(ThaumcraftMaterials.ARMORMAT_CULTIST_PLATE.assetId()))) {
            armor.set(DataComponents.EQUIPPABLE, Equippable.builder(worn.slot()).setAsset(OLD_PLATE).build());
        }
    }

    @Override
    public Identifier getTextureLocation(ZombieRenderState state) {
        return TEXTURE;
    }
}
