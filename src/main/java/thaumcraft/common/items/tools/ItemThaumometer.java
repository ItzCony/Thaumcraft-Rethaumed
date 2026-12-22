package thaumcraft.common.items.tools;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.network.PacketDistributor;
import org.jspecify.annotations.Nullable;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.api.research.ScanningManager;
import thaumcraft.common.lib.network.AuraPayload;
import thaumcraft.common.lib.research.ResearchManager;
import thaumcraft.common.world.aura.AuraChunk;
import thaumcraft.common.world.aura.AuraHandler;
import thaumcraft.init.ModParticles;
import thaumcraft.init.ModSounds;

/**
 * Port of 1.12.2 ItemThaumometer: scans what the player looks at, shows the aura and hints at what is worth scanning.
 */
public class ItemThaumometer extends Item {
    private static final double SCAN_RANGE = 9.0;
    private static final double HINT_RANGE = 16.0;

    public ItemThaumometer(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        Entity target = pointedEntity(player, SCAN_RANGE);
        HitResult hit = target != null ? null : player.pick(player.blockInteractionRange(), 1.0F, true);
        BlockPos pos = hit instanceof BlockHitResult block && hit.getType() == HitResult.Type.BLOCK ? block.getBlockPos() : null;
        if (player instanceof ServerPlayer serverPlayer) {
            ScanningManager.scanTheThing(serverPlayer, target != null ? target : pos);
        } else if (level.isClientSide()) {
            level.playLocalSound(player, ModSounds.SCAN.get(), player.getSoundSource(), 0.5F, 1.0F);
            if (target != null) {
                runes(level, target.position().add(0.0, target.getEyeHeight() / 2.0F, 0.0));
            } else if (pos != null) {
                runes(level, Vec3.atBottomCenterOf(pos).add(0.0, 0.25, 0.0));
            }
        }
        return InteractionResult.SUCCESS;
    }

    private static void runes(Level level, Vec3 at) {
        RandomSource rand = level.getRandom();
        for (int i = 0; i < 10; i++) {
            level.addParticle(ModParticles.colored(ModParticles.BLOCK_RUNES, 0.3F + rand.nextFloat() * 0.7F, 0.0F,
                    0.3F + rand.nextFloat() * 0.7F), at.x, at.y, at.z, 0.0, 0.0, 0.0);
        }
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity owner, @Nullable EquipmentSlot slot) {
        if (slot != null && slot.getType() == EquipmentSlot.Type.HAND && owner.tickCount % 20 == 0 && owner instanceof ServerPlayer player) {
            updateAura(player);
        }
    }

    private static void updateAura(ServerPlayer player) {
        AuraChunk aura = AuraHandler.getAuraChunk(player.level(), player.blockPosition());
        if (aura == null) {
            return;
        }
        if ((aura.getFlux() > aura.getVis() || aura.getFlux() > aura.getBase() / 3)
                && !ThaumcraftCapabilities.getKnowledge(player).isResearchKnown("FLUX") && ResearchManager.progressResearch(player, "FLUX")) {
            player.sendOverlayMessage(Component.translatable("research.FLUX.warn").withStyle(ChatFormatting.DARK_PURPLE));
        }
        PacketDistributor.sendToPlayer(player, new AuraPayload(aura.getBase(), aura.getVis(), aura.getFlux()));
    }

    /**
     * Client, every 5 ticks while held: sparkles on things that can still be scanned. Blocks are found by a beam that
     * wanders around where the player looks.
     *
     * @return the creature the player looks at, whose aspects are to be shown
     */
    public static @Nullable Entity hint(Player player) {
        Entity target = pointedEntity(player, HINT_RANGE);
        if (target != null && ScanningManager.isThingStillScannable(player, target)) {
            sparkle(player.level(), target.getBoundingBox());
        }
        RandomSource rand = player.getRandom();
        Vec3 eye = player.getEyePosition();
        Vec3 look = Vec3.directionFromRotation(player.getXRot() + rand.nextInt(25) - rand.nextInt(25),
                player.getYRot() + rand.nextInt(25) - rand.nextInt(25));
        BlockHitResult hit = player.level().clip(new ClipContext(eye, eye.add(look.scale(HINT_RANGE)),
                ClipContext.Block.OUTLINE, ClipContext.Fluid.ANY, player));
        if (hit.getType() == HitResult.Type.BLOCK && ScanningManager.isThingStillScannable(player, hit.getBlockPos())) {
            VoxelShape shape = player.level().getBlockState(hit.getBlockPos()).getShape(player.level(), hit.getBlockPos());
            sparkle(player.level(), (shape.isEmpty() ? new AABB(BlockPos.ZERO) : shape.bounds()).move(hit.getBlockPos()));
        }
        return target;
    }

    /** 1.12 FXDispatcher.scanHighlight: blue sparkles over all six sides of the box. */
    private static void sparkle(Level level, AABB box) {
        RandomSource rand = level.getRandom();
        Vec3 centre = box.getCenter();
        int num = Mth.ceil(box.getSize() * 2.0);
        for (Direction face : Direction.values()) {
            for (int i = 0; i < num * 2; i++) {
                ParticleOptions sparkle = ModParticles.colored(ModParticles.SPARKLE, Mth.nextInt(rand, 16, 32) / 255.0F,
                        Mth.nextInt(rand, 132, 165) / 255.0F, Mth.nextInt(rand, 223, 239) / 255.0F);
                level.addParticle(sparkle, on(centre.x, box.getXsize(), face.getStepX(), rand), on(centre.y, box.getYsize(), face.getStepY(), rand),
                        on(centre.z, box.getZsize(), face.getStepZ(), rand), 0.0, 0.0, 0.0);
            }
        }
    }

    private static double on(double centre, double size, int step, RandomSource rand) {
        return centre + (step != 0 ? step * (size / 2.0 + 0.01) : Mth.clamp(rand.nextGaussian() * 0.5, -0.5, 0.5) * size);
    }

    /** 1.12 EntityUtils.getPointedEntity, dropped items included. */
    private static @Nullable Entity pointedEntity(Player player, double range) {
        Vec3 from = player.getEyePosition();
        HitResult block = player.pick(range, 1.0F, false);
        double reach = block.getType() == HitResult.Type.MISS ? range : block.getLocation().distanceTo(from);
        Vec3 to = from.add(player.getLookAngle().scale(range));
        EntityHitResult hit = ProjectileUtil.getEntityHitResult(player, from, to,
                player.getBoundingBox().expandTowards(to.subtract(from)).inflate(1.0), e -> !e.isSpectator(), reach * reach);
        return hit == null ? null : hit.getEntity();
    }
}
