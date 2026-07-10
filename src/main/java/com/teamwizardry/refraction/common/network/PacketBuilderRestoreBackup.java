package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Restores one of the builder's previous-blueprint backups ({@code index} is chronological:
 * 0 = oldest held, highest = newest). Sent by the grid editor's backup chips; the restore syncs
 * the tile, and the open editor re-reads the grid when that sync arrives. A cube bank keeps its
 * backups on the anchor, like its blueprint.
 */
public record PacketBuilderRestoreBackup(BlockPos pos, int index) {

	public static void encode(PacketBuilderRestoreBackup msg, FriendlyByteBuf buf) {
		buf.writeBlockPos(msg.pos);
		buf.writeVarInt(msg.index);
	}

	public static PacketBuilderRestoreBackup decode(FriendlyByteBuf buf) {
		return new PacketBuilderRestoreBackup(buf.readBlockPos(), buf.readVarInt());
	}

	public static void handle(PacketBuilderRestoreBackup msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			var player = ctx.get().getSender();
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
		ctx.get().setPacketHandled(true);
	}
}
