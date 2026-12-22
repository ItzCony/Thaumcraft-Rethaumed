package thaumcraft.common.lib.network.fx;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import thaumcraft.Thaumcraft;

/** 1.12 PacketFXBlockArc: lightning from somewhere to the middle of a block. */
public record BlockArcPayload(BlockPos to, Vec3 from, float r, float g, float b) implements CustomPacketPayload {
    public static final Type<BlockArcPayload> TYPE = new Type<>(Identifier.fromNamespaceAndPath(Thaumcraft.MODID, "fx_block_arc"));
    public static final StreamCodec<ByteBuf, BlockArcPayload> STREAM_CODEC = StreamCodec.composite(
            BlockPos.STREAM_CODEC, BlockArcPayload::to, Vec3.STREAM_CODEC, BlockArcPayload::from,
            ByteBufCodecs.FLOAT, BlockArcPayload::r, ByteBufCodecs.FLOAT, BlockArcPayload::g, ByteBufCodecs.FLOAT, BlockArcPayload::b, BlockArcPayload::new);

    public BlockArcPayload(BlockPos to, Entity from, float r, float g, float b) {
        this(to, from.position().add(0.0, from.getBbHeight() / 2.0F, 0.0), r, g, b);
    }

    @Override
    public Type<BlockArcPayload> type() {
        return TYPE;
    }
}
