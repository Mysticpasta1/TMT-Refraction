package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Toggles a confirm-armed build on the builder: {@code arm = true} starts placing (without needing
 * a pink beam), {@code arm = false} cancels it. When {@code reset} is set the builder first tears
 * down its previous build (refunding those blocks) before arming, so "Build & close" always rebuilds
 * from the latest painted grid. The current blueprint is sent separately by the editor's save packet
 * so the server builds from the latest painted grid.
 */
public record PacketBuilderArm(BlockPos pos, boolean arm, boolean reset) {

	public static void encode(PacketBuilderArm msg, FriendlyByteBuf buf) {
		buf.writeBlockPos(msg.pos);
		buf.writeBoolean(msg.arm);
		buf.writeBoolean(msg.reset);
	}

	public static PacketBuilderArm decode(FriendlyByteBuf buf) {
		return new PacketBuilderArm(buf.readBlockPos(), buf.readBoolean(), buf.readBoolean());
	}

	public static void handle(PacketBuilderArm msg, Supplier<NetworkEvent.Context> ctx) {
		ctx.get().enqueueWork(() -> {
			var player = ctx.get().getSender();
			if (player != null) {
				var world = player.getCommandSenderWorld();
				if (world.getBlockEntity(msg.pos) instanceof TileBuilder builder) {
					// A cube bank builds only from its anchor, so arm/dismantle there.
					TileBuilder target = builder;
					if (builder.groupCube() >= 2
							&& world.getBlockEntity(builder.groupAnchor()) instanceof TileBuilder anchor)
						target = anchor;
					if (msg.arm) {
						if (msg.reset) target.dismantle();
						target.armBuild();
					} else {
						target.disarm();
					}
				}
			}
		});
		ctx.get().setPacketHandled(true);
	}
}
