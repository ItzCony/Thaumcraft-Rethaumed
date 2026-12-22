package thaumcraft.common.entities;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.IEntityWithComplexSpawn;
import org.jspecify.annotations.Nullable;
import thaumcraft.client.fx.FXDispatcher;
import thaumcraft.init.ModEntities;

/** Port of 1.12.2 EntityFollowingItem: an item that flies to someone, faster and faster, and drops once it is there. */
public class EntityFollowingItem extends EntitySpecialItem implements IEntityWithComplexSpawn {
    private static final int BUBBLES = 10;

    /** 10 leaves blue bubbles, the others the glow of nitor. */
    private int type = 3;
    private @Nullable Entity target;
    private int slowness = 20;

    public EntityFollowingItem(EntityType<? extends EntityFollowingItem> type, Level level) {
        super(type, level);
    }

    public EntityFollowingItem(Level level, double x, double y, double z, ItemStack stack, @Nullable Entity target, int type) {
        this(ModEntities.FOLLOWING_ITEM.get(), level);
        this.setPos(x, y, z);
        this.setItem(stack);
        this.setYRot(this.random.nextFloat() * 360.0F);
        this.target = target;
        this.type = type;
    }

    @Override
    public void tick() {
        if (this.target == null) {
            this.setDeltaMovement(this.getDeltaMovement().add(0.0, -0.04F, 0.0));
        } else {
            Vec3 way = this.target.position().add(0.0, this.target.getBbHeight() / 2.0F, 0.0).subtract(this.position());
            if (this.slowness > 1) {
                this.slowness--;
            }
            double distance = way.length();
            if (distance > 0.5) {
                this.setDeltaMovement(way.scale(1.0 / (distance * this.slowness)));
            } else {
                this.setDeltaMovement(this.getDeltaMovement().scale(0.1F));
                this.target = null;
            }
            if (this.level().isClientSide()) {
                this.trail();
            }
        }
        super.tick();
    }

    private void trail() {
        float x = (float) this.xo + (this.random.nextFloat() - this.random.nextFloat()) * 0.125F;
        float y = (float) this.yo + this.getBbHeight() / 2.0F + Mth.sin(this.getAge() / 10.0F + this.bobOffs) * 0.1F + 0.1F
                + (this.random.nextFloat() - this.random.nextFloat()) * 0.125F;
        float z = (float) this.zo + (this.random.nextFloat() - this.random.nextFloat()) * 0.125F;
        if (this.type == BUBBLES) {
            FXDispatcher.INSTANCE.crucibleBubble(x, y, z, 0.33F, 0.33F, 1.0F);
        } else {
            FXDispatcher.INSTANCE.drawNitorCore(x, y, z, this.random.nextGaussian() * 0.01F, this.random.nextGaussian() * 0.01F, this.random.nextGaussian() * 0.01F);
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        super.addAdditionalSaveData(output);
        output.putShort("type", (short) this.type);
    }

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        super.readAdditionalSaveData(input);
        this.type = input.getShortOr("type", (short) 0);
    }

    @Override
    public void writeSpawnData(RegistryFriendlyByteBuf buffer) {
        buffer.writeVarInt(this.target == null ? -1 : this.target.getId());
        buffer.writeByte(this.type);
    }

    @Override
    public void readSpawnData(RegistryFriendlyByteBuf buffer) {
        this.target = this.level().getEntity(buffer.readVarInt());
        this.type = buffer.readByte();
    }
}
