package thaumcraft.api.golems.parts;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import thaumcraft.api.golems.EnumGolemTrait;

/** Port of 1.12.2 GolemMaterial. */
public class GolemMaterial {
    private static final List<GolemMaterial> MATERIALS = new ArrayList<>();

    public final String key;
    public final List<String> research;
    public final Identifier texture;
    public final int itemColor;
    public final int healthMod;
    public final int armor;
    public final int damage;
    public final Supplier<ItemStack> componentBase;
    public final Supplier<ItemStack> componentMechanism;
    public final List<EnumGolemTrait> traits;
    private byte id;

    public GolemMaterial(String key, List<String> research, Identifier texture, int itemColor, int healthMod, int armor, int damage,
            Supplier<ItemStack> componentBase, Supplier<ItemStack> componentMechanism, EnumGolemTrait... traits) {
        this.key = key;
        this.research = research;
        this.texture = texture;
        this.itemColor = itemColor;
        this.healthMod = healthMod;
        this.armor = armor;
        this.damage = damage;
        this.componentBase = componentBase;
        this.componentMechanism = componentMechanism;
        this.traits = List.of(traits);
    }

    public static void register(GolemMaterial material) {
        material.id = (byte) MATERIALS.size();
        MATERIALS.add(material);
    }

    public static List<GolemMaterial> getMaterials() {
        return Collections.unmodifiableList(MATERIALS);
    }

    public byte getId() {
        return this.id;
    }

    public Component getLocalizedName() {
        return Component.translatable("golem.material." + this.key.toLowerCase(Locale.ROOT));
    }

    public Component getLocalizedDescription() {
        return Component.translatable("golem.material.text." + this.key.toLowerCase(Locale.ROOT));
    }
}
