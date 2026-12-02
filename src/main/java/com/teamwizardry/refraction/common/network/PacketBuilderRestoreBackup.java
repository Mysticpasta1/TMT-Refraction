package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Restores one of the builder's previous-blueprint backups ({@code index} is chronological:
 * 0 = oldest held, highest = newest). Sent by the grid editor's backup chips; the restore syncs
 * the tile, and the open editor re-reads the grid when that sync arrives. A cube bank keeps its
 * backups on the anchor, like its blueprint.
 */
public record PacketBuilderRestoreBackup(BlockPos pos, int index) implements CustomPacketPayload {

	public static final CustomPacketPayload.Type<PacketBuilderRestoreBackup> TYPE =
			new CustomPacketPayload.Type<>(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "builder_restore_backup"));

	public static final StreamCodec<FriendlyByteBuf, PacketBuilderRestoreBackup> STREAM_CODEC = StreamCodec.of(
			(buf, msg) -> {
				buf.writeBlockPos(msg.pos);
				buf.writeVarInt(msg.index);
			},
			buf -> new PacketBuilderRestoreBackup(buf.readBlockPos(), buf.readVarInt()));

	public static void handle(PacketBuilderRestoreBackup msg, IPayloadContext ctx) {
		ctx.enqueueWork(() -> {
			var player = ctx.player();
			if (player != null) {
				var world = player.getCommandSenderWorld();
				if (world.getBlockEntity(msg.pos) instanceof TileBuilder builder) {
					TileBuilder target = builder;
					if (builder.groupCube() >= 2
							&& world.getBlockEntity(builder.groupAnchor()) instanceof TileBuilder anchor)
						target = anchor;
					target.restoreBackup(msg.index);
				}
			}
		});
	}

	@Override
	public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
