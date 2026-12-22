package thaumcraft.client.renderers.models.gear;

import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.Model;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;

/** Port of 1.12.2 CustomArmorHelper: gives armor a {@link ModelCustomArmor}, one for each kind of wearer. */
public class CustomArmorExtension implements IClientItemExtensions {
    private final BiFunction<HumanoidModel<?>, EquipmentSlot, ModelCustomArmor> factory;
    /** By the plain armor model that it stands in for. That one is of a single slot. */
    private final Map<Model<?>, ModelCustomArmor> models = new IdentityHashMap<>();

    public CustomArmorExtension(BiFunction<HumanoidModel<?>, EquipmentSlot, ModelCustomArmor> factory) {
        this.factory = factory;
    }

    public void clear() {
        this.models.clear();
    }

    @Override
    @SuppressWarnings("rawtypes")
    public Model getHumanoidArmorModel(ItemStack stack, EquipmentClientInfo.LayerType type, Model original) {
        return original instanceof HumanoidModel<?> worn && stack.has(DataComponents.EQUIPPABLE)
                ? this.models.computeIfAbsent(worn, _ -> this.factory.apply(worn, stack.get(DataComponents.EQUIPPABLE).slot())) : original;
    }
}
