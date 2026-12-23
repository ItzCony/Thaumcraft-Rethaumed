package thaumcraft.common.lib.network;

import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import thaumcraft.Thaumcraft;
import thaumcraft.api.capabilities.PlayerKnowledge.ResearchFlag;
import thaumcraft.api.capabilities.ThaumcraftCapabilities;
import thaumcraft.common.lib.crafting.ThaumcraftCraftingManager;
import thaumcraft.common.lib.network.fx.BlockArcPayload;
import thaumcraft.common.lib.network.fx.BlockBamfPayload;
import thaumcraft.common.lib.network.fx.BlockMistPayload;
import thaumcraft.common.lib.network.fx.BoreDigPayload;
import thaumcraft.common.lib.network.fx.EssentiaSourcePayload;
import thaumcraft.common.lib.network.fx.FocusEffectPayload;
import thaumcraft.common.lib.network.fx.FocusImpactPayload;
import thaumcraft.common.lib.network.fx.InfusionSourcePayload;
import thaumcraft.common.lib.network.fx.PollutePayload;
import thaumcraft.common.lib.network.fx.ScanSourcePayload;
import thaumcraft.common.lib.network.fx.ShieldPayload;
import thaumcraft.common.lib.network.fx.SlashPayload;
import thaumcraft.common.lib.network.fx.SonicPayload;
import thaumcraft.common.lib.network.fx.WispZapPayload;
import thaumcraft.common.lib.network.fx.ZapPayload;
import thaumcraft.common.lib.research.ResearchManager;

/** Payload registration (replaces the 1.12 SimpleNetworkWrapper in PacketHandler). */
@EventBusSubscriber(modid = Thaumcraft.MODID)
public final class ModNetwork {
    @SubscribeEvent
    static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToClient(SyncAspectsPayload.TYPE, SyncAspectsPayload.STREAM_CODEC,
                        (payload, context) -> ThaumcraftCraftingManager.setObjectTags(payload.tags(), context.player().level().potionBrewing()))
                // their client handlers are in ThaumcraftClient, EffectPackets and WarpVision
                .playToClient(BlockArcPayload.TYPE, BlockArcPayload.STREAM_CODEC)
                .playToClient(BlockBamfPayload.TYPE, BlockBamfPayload.STREAM_CODEC)
                .playToClient(EssentiaSourcePayload.TYPE, EssentiaSourcePayload.STREAM_CODEC)
                .playToClient(InfusionSourcePayload.TYPE, InfusionSourcePayload.STREAM_CODEC)
                .playToClient(BlockMistPayload.TYPE, BlockMistPayload.STREAM_CODEC)
                .playToClient(WispZapPayload.TYPE, WispZapPayload.STREAM_CODEC)
                .playToClient(SlashPayload.TYPE, SlashPayload.STREAM_CODEC)
                .playToClient(BoreDigPayload.TYPE, BoreDigPayload.STREAM_CODEC)
                .playToClient(SonicPayload.TYPE, SonicPayload.STREAM_CODEC)
                .playToClient(ScanSourcePayload.TYPE, ScanSourcePayload.STREAM_CODEC)
                .playToClient(ShieldPayload.TYPE, ShieldPayload.STREAM_CODEC)
                .playToServer(BaublesInventoryPayload.TYPE, BaublesInventoryPayload.STREAM_CODEC, (payload, context) -> payload.handle((ServerPlayer) context.player()))
                .playToServer(PlayerFlagPayload.TYPE, PlayerFlagPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToClient(FocusEffectPayload.TYPE, FocusEffectPayload.STREAM_CODEC)
                .playToClient(FocusImpactPayload.TYPE, FocusImpactPayload.STREAM_CODEC)
                .playToClient(ZapPayload.TYPE, ZapPayload.STREAM_CODEC)
                .playToServer(FocusNodesPayload.TYPE, FocusNodesPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(FocusNamePayload.TYPE, FocusNamePayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(GolemPressPayload.TYPE, GolemPressPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(LogisticsRequestPayload.TYPE, LogisticsRequestPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(FocusChangePayload.TYPE, FocusChangePayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(ItemKeyPayload.TYPE, ItemKeyPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToClient(PollutePayload.TYPE, PollutePayload.STREAM_CODEC)
                .playToClient(ResearchReloadPayload.TYPE, ResearchReloadPayload.STREAM_CODEC)
                .playToClient(ResearchCompletePayload.TYPE, ResearchCompletePayload.STREAM_CODEC)
                .playToClient(KnowledgeGainPayload.TYPE, KnowledgeGainPayload.STREAM_CODEC)
                .playToClient(AuraPayload.TYPE, AuraPayload.STREAM_CODEC)
                .playToClient(SealPayload.TYPE, SealPayload.STREAM_CODEC)
                .playToClient(LogisticsPayload.TYPE, LogisticsPayload.STREAM_CODEC)
                .playToClient(MiscEventPayload.TYPE, MiscEventPayload.STREAM_CODEC)
                .playToServer(ResearchProgressPayload.TYPE, ResearchProgressPayload.STREAM_CODEC,
                        (payload, context) -> ResearchManager.advanceFromBook((ServerPlayer) context.player(), payload.key()))
                .playToServer(SelectThaumatoriumRecipePayload.TYPE, SelectThaumatoriumRecipePayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(StartTheoryPayload.TYPE, StartTheoryPayload.STREAM_CODEC, (payload, context) -> payload.handle(context.player()))
                .playToServer(ResearchSeenPayload.TYPE, ResearchSeenPayload.STREAM_CODEC, (payload, context) -> {
                    for (ResearchFlag flag : ResearchFlag.values()) {
                        ThaumcraftCapabilities.getKnowledge(context.player()).clearResearchFlag(payload.key(), flag);
                    }
                });
    }

    private ModNetwork() {}
}
