package thaumcraft.client.renderers.entity;

import com.mojang.blaze3d.pipeline.DepthStencilState;
import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.platform.CompareOp;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.rendertype.RenderSetup;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.jspecify.annotations.Nullable;
import thaumcraft.Thaumcraft;
import thaumcraft.api.golems.EnumGolemTrait;
import thaumcraft.api.golems.IGolemProperties;
import thaumcraft.api.golems.ISealDisplayer;
import thaumcraft.api.golems.parts.GolemPart;
import thaumcraft.api.golems.parts.PartModel;
import thaumcraft.api.golems.parts.PartModel.EnumAttachPoint;
import thaumcraft.client.lib.ObjModel;
import thaumcraft.common.golems.EntityThaumcraftGolem;
import thaumcraft.common.lib.utils.EntityUtils;

/** Port of 1.12.2 RenderThaumcraftGolem and of the PartModels that move by themselves. */
public class RenderThaumcraftGolem extends MobRenderer<EntityThaumcraftGolem, RenderThaumcraftGolem.State, RenderThaumcraftGolem.NoModel> {
    /** For whoever crouches with a bell: golems behind walls. */
    public static final RenderPipeline THROUGH_WALLS = RenderPipelines.ENTITY_TRANSLUCENT.toBuilder()
            .withLocation(id("pipeline/golem_through_walls")).withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, false)).build();
    private static final Function<Identifier, RenderType> TYPE_THROUGH_WALLS = Util.memoize(texture -> RenderType.create(
            "thaumcraft_golem_through_walls", RenderSetup.builder(THROUGH_WALLS).withTexture("Sampler0", texture)
                    .useLightmap().useOverlay().sortOnUpload().createRenderSetup()));
    private static final Identifier BASE = id("models/obj/golem_base.obj");
    private static final int GHOST = ARGB.white(0.15F);
    private static final int BEHIND = ARGB.colorFromFloat(0.25F, 0.25F, 0.25F, 0.25F);

    /** All of it is in {@link Parts}. */
    public static class NoModel extends EntityModel<State> {
        private NoModel() {
            super(new ModelPart(List.of(), Map.of()));
        }
    }

    public static class State extends LivingEntityRenderState {
        private IGolemProperties properties;
        private int dye;
        private boolean combat;
        private float aim;
        private float swing;
        private float speed;
        private float turn;
        private float wheel;
        private float rightGrinder;
        private float leftGrinder;
        private boolean behindWall;
        private final ItemStackRenderState held = new ItemStackRenderState();
        private final ItemStackRenderState hauled = new ItemStackRenderState();
        private boolean heldBlock;
        private boolean hauledBlock;
    }

    private final ItemModelResolver items;

    public RenderThaumcraftGolem(EntityRendererProvider.Context context) {
        super(context, new NoModel(), 0.3F);
        this.items = context.getItemModelResolver();
        this.addLayer(new Parts(this));
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Thaumcraft.MODID, path);
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public Identifier getTextureLocation(State state) {
        return state.properties.getMaterial().texture;
    }

    @Override
    public void extractRenderState(EntityThaumcraftGolem golem, State state, float partialTicks) {
        super.extractRenderState(golem, state, partialTicks);
        state.properties = golem.getProperties();
        state.dye = golem.getGolemColor() > 0 ? DyeColor.byId(golem.getGolemColor() - 1).getTextureDiffuseColor() : 0;
        state.combat = golem.isInCombat();
        state.aim = 90.0F - golem.xRotO;
        state.swing = golem.getAttackAnim(partialTicks);
        double x = golem.getX() - golem.xo;
        double z = golem.getZ() - golem.zo;
        state.speed = (float) (x * x + z * z);
        state.turn = golem.getYRot() - golem.yRotO;
        state.wheel = golem.wheelTurn;
        state.rightGrinder = grind(golem, state.swing, golem.tickCount + partialTicks);
        state.leftGrinder = state.rightGrinder;
        LocalPlayer player = Minecraft.getInstance().player;
        state.behindWall = player != null && player.isShiftKeyDown()
                && (player.getMainHandItem().getItem() instanceof ISealDisplayer || player.getOffhandItem().getItem() instanceof ISealDisplayer)
                && !EntityUtils.canEntityBeSeen(player, golem);
        ItemStack held = golem.getMainHandItem();
        ItemStack hauled = golem.getProperties().hasTrait(EnumGolemTrait.HAULER) ? golem.getOffhandItem() : ItemStack.EMPTY;
        this.items.updateForLiving(state.held, held, ItemDisplayContext.HEAD, golem);
        this.items.updateForLiving(state.hauled, hauled, ItemDisplayContext.HEAD, golem);
        state.heldBlock = held.getItem() instanceof BlockItem;
        state.hauledBlock = hauled.getItem() instanceof BlockItem;
    }

    /** 1.12 turned them twice with each picture; this is what that was at sixty pictures a second. */
    private static float grind(EntityThaumcraftGolem golem, float swing, float age) {
        float turns = Mth.clamp(age - golem.grinderAge, 0.0F, 10.0F) * 6.0F;
        float speed = Math.max(golem.grinderSpeed, swing * 20.0F);
        golem.grinderAge = age;
        golem.grinderTurn = (golem.grinderTurn + speed * turns) % 360.0F;
        golem.grinderSpeed = speed * (float) Math.pow(0.99, turns);
        return golem.grinderTurn;
    }

    private static class Parts extends RenderLayer<State, NoModel> {
        private Parts(RenderLayerParent<State, NoModel> renderer) {
            super(renderer);
        }

        @Override
        public void submit(PoseStack poseStack, SubmitNodeCollector collector, int light, State state, float yRot, float xRot) {
            poseStack.pushPose();
            poseStack.translate(0.0F, 1.501F, 0.0F); // the models of 1.12 stand upright
            poseStack.scale(-1.0F, -1.0F, 1.0F);
            if (!state.isInvisible || !state.isInvisibleToPlayer) {
                new Painter(poseStack, collector, light, state, state.isInvisible ? GHOST : -1, false).draw(yRot, xRot);
            }
            if (state.behindWall) {
                new Painter(poseStack, collector, light, state, BEHIND, true).draw(yRot, xRot);
            }
            poseStack.popPose();
        }
    }

    /** Draws one golem in one color. */
    private record Painter(PoseStack pose, SubmitNodeCollector collector, int light, State state, int color, boolean throughWalls) {
        private void draw(float headYaw, float headPitch) {
            IGolemProperties properties = this.state.properties;
            boolean glides = properties.hasTrait(EnumGolemTrait.WHEELED) || properties.hasTrait(EnumGolemTrait.FLYER);
            float pace = this.state.walkAnimationPos * 0.6662F;
            float stride = this.state.walkAnimationSpeed;
            float swayX = Mth.sin(this.state.ageInTicks * 0.067F) * 0.03F * Mth.RAD_TO_DEG;
            float swayZ = (Mth.cos(this.state.ageInTicks * 0.09F) * 0.05F + 0.05F) * Mth.RAD_TO_DEG;
            float bodyY = 0.0F;
            float rightX;
            float leftX;
            float rightZ;
            float leftZ;
            if (!this.state.held.isEmpty()) {
                rightX = 90.0F - swayZ / 2.0F;
                leftX = rightX;
                rightZ = -2.0F;
                leftZ = 2.0F;
            } else {
                rightX = glides ? swayX * 2.0F : Mth.cos(pace + Mth.PI) * stride * Mth.RAD_TO_DEG + swayX;
                leftX = glides ? -swayX * 2.0F : Mth.cos(pace) * stride * Mth.RAD_TO_DEG - swayX;
                rightZ = swayZ + 2.0F;
                leftZ = -swayZ - 2.0F;
            }
            if (this.state.swing > 0.0F) {
                float wiggle = -Mth.sin(Mth.sqrt(this.state.swing) * Mth.TWO_PI) * 0.2F;
                bodyY = wiggle * Mth.RAD_TO_DEG;
                rightZ = -Mth.sin(wiggle) * 3.0F * Mth.RAD_TO_DEG;
                rightX = -Mth.cos(wiggle) * 5.0F * Mth.RAD_TO_DEG;
            }
            this.pose.mulPose(Axis.YP.rotationDegrees(bodyY));
            float lean = this.state.speed * (glides ? 75.0F : 25.0F);
            this.pose.mulPose(Axis.XN.rotationDegrees(lean));
            this.pose.mulPose(Axis.ZN.rotationDegrees(lean * 0.06F * this.state.turn));

            this.pose.pushPose();
            this.pose.translate(0.0F, 0.5F, 0.0F);
            this.base("chest", this.color);
            this.base("waist", this.color);
            if (this.state.dye != 0) {
                this.base("flag", ARGB.multiply(this.color, this.state.dye));
            }
            this.parts(EnumAttachPoint.BODY, null);
            this.pose.popPose();

            this.pose.pushPose();
            this.pose.translate(0.0F, 0.75F, -0.03125F);
            this.pose.mulPose(Axis.YN.rotationDegrees(headYaw));
            this.pose.mulPose(Axis.XN.rotationDegrees(headPitch));
            this.parts(EnumAttachPoint.HEAD, null);
            this.base("head", this.color);
            this.pose.popPose();

            if (this.state.combat && properties.getArms().traits.contains(EnumGolemTrait.RANGED)) { // PartModelDarts
                rightX = this.state.aim + rightX / 10.0F;
                leftX = this.state.aim + leftX / 10.0F;
                bodyY /= 10.0F;
                rightZ /= 10.0F;
                leftZ /= 10.0F;
            }
            this.arm(HumanoidArm.RIGHT, 0.20625F, rightX, bodyY, rightZ);
            this.arm(HumanoidArm.LEFT, -0.20625F, leftX, 180.0F, -leftZ);
            this.leg(HumanoidArm.RIGHT, 0.09375F, Mth.cos(pace) * stride);
            this.leg(HumanoidArm.LEFT, -0.09375F, Mth.cos(pace + Mth.PI) * stride);

            if (!this.state.held.isEmpty()) {
                this.pose.pushPose();
                this.pose.translate(0.0F, 0.625F, 0.0F);
                this.pose.mulPose(Axis.XP.rotationDegrees(-swayZ * 0.5F));
                this.pose.scale(0.375F, 0.375F, 0.375F);
                this.pose.translate(0.0F, this.state.heldBlock ? 0.25F : -0.35F, -1.5F);
                this.item(this.state.held);
                this.pose.popPose();
            }
        }

        private void arm(HumanoidArm side, float x, float turnX, float turnY, float turnZ) {
            this.pose.pushPose();
            this.pose.translate(x, 0.6875F, 0.0F);
            this.pose.mulPose(Axis.XP.rotationDegrees(turnX));
            this.pose.mulPose(Axis.YP.rotationDegrees(turnY));
            this.pose.mulPose(Axis.ZP.rotationDegrees(turnZ));
            this.base("arm", this.color);
            this.parts(EnumAttachPoint.ARMS, side);
            this.pose.popPose();
        }

        private void leg(HumanoidArm side, float x, float turn) {
            this.pose.pushPose();
            this.pose.translate(x, 0.375F, 0.0F);
            this.pose.mulPose(Axis.XP.rotation(turn));
            this.parts(EnumAttachPoint.LEGS, side);
            this.pose.popPose();
        }

        private void parts(EnumAttachPoint place, @Nullable HumanoidArm side) {
            IGolemProperties properties = this.state.properties;
            for (GolemPart<?> part : List.of(properties.getHead(), properties.getArms(), properties.getLegs(), properties.getAddon())) {
                if (part.model != null && part.model.attachPoint() == place) {
                    this.part(part.model, side);
                }
            }
        }

        private void part(PartModel part, @Nullable HumanoidArm side) {
            ObjModel model = ObjModel.get(part.objModel());
            for (String name : model.partNames()) {
                boolean ofMaterial = PartModel.useMaterialTextureForObjectPart(name) || part.texture() == null;
                this.pose.pushPose();
                this.move(name, side);
                this.obj(model, name, ofMaterial ? this.state.properties.getMaterial().texture : part.texture(),
                        !ofMaterial && part.attachPoint() == EnumAttachPoint.HEAD, this.color);
                if (part.attachPoint() == EnumAttachPoint.BODY && name.equals("straps") && !this.state.hauled.isEmpty()) { // PartModelHauler
                    this.pose.scale(0.375F, 0.375F, 0.375F);
                    this.pose.translate(0.0F, 0.33F, this.state.hauledBlock ? 0.825F : 0.575F);
                    this.item(this.state.hauled);
                }
                this.pose.popPose();
            }
        }

        /** The preRenderObjectPart of the parts that move. */
        private void move(String name, @Nullable HumanoidArm side) {
            if (name.equals("grinder")) { // PartModelBreakers
                boolean left = side == HumanoidArm.LEFT;
                float turn = this.state.ageInTicks / 2.0F + (left ? this.state.leftGrinder + 22.0F : this.state.rightGrinder);
                this.pose.translate(0.0F, -0.34F, 0.0F);
                this.pose.mulPose(Axis.XP.rotationDegrees(left ? -turn : turn));
            } else if (name.startsWith("claw")) { // PartModelClaws
                float open = this.state.swing * 4.1F;
                open *= open;
                this.pose.translate(0.0F, -0.2F, 0.0F);
                this.pose.mulPose(Axis.XP.rotationDegrees(name.endsWith("1") ? open : -open));
            } else if (name.equals("wheel")) { // PartModelWheel
                this.pose.translate(0.0F, -0.375F, 0.0F);
                this.pose.mulPose(Axis.XN.rotationDegrees(this.state.wheel));
            }
        }

        private void base(String name, int color) {
            this.obj(ObjModel.get(BASE), name, this.state.properties.getMaterial().texture, false, color);
        }

        private void obj(ObjModel model, String name, Identifier texture, boolean glass, int color) {
            RenderType type = this.throughWalls ? TYPE_THROUGH_WALLS.apply(texture)
                    : glass || this.state.isInvisible ? RenderTypes.entityTranslucent(texture) : RenderTypes.entityCutout(texture);
            int overlay = LivingEntityRenderer.getOverlayCoords(this.state, 0.0F);
            this.collector.submitCustomGeometry(this.pose, type, (pose, buffer) -> model.render(name, pose, buffer, this.light, overlay, color));
            if (this.state.appearsGlowing() && !this.throughWalls) {
                this.collector.submitCustomGeometry(this.pose, RenderTypes.outline(texture),
                        (pose, buffer) -> model.render(name, pose, buffer, this.light, overlay, this.state.outlineColor));
            }
        }

        /** shortcut: what it carries is not seen through walls as in 1.12; items choose how they are drawn themselves. */
        private void item(ItemStackRenderState item) {
            if (this.throughWalls) {
                return;
            }
            item.submit(this.pose, this.collector, this.light, OverlayTexture.NO_OVERLAY, this.state.outlineColor);
        }
    }
}
