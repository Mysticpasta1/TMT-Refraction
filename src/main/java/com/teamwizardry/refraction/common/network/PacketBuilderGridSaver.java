package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BedPart;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Saves the blueprint painted in the client grid editor to the server tile. The grid edge length
 * is dynamic (16 for a lone builder, 32/64 for cube banks), so cells are sent <b>sparsely</b>: a
 * block-id palette, then per painted cell its coords (one byte each), palette index, facing/axis
 * code (0 = none, 1-6 = Direction+1, 7-9 = Axis+7), referenced random-pool id (0 = fixed) and the
 * cell's optional data tag (sign text / item-frame entity marker; null for plain cells).
 * The random pools themselves (id, type, direction mask, block list) travel alongside.
 */
public record PacketBuilderGridSaver(BlockPos pos, BlockState[][][] grid, boolean preview,
                                      byte[][][] cellPool, CompoundTag[][][] cellNbt,
                                      List<TileBuilder.RandomPool> pools,
                                      int layer, float zoom, int panX, int panY) {

    private static final int MAX_SIZE = TileBuilder.SIZE * (1 << (TileBuilder.MAX_CUBE - 1));

    public static void encode(PacketBuilderGridSaver msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.preview);
        int size = msg.grid.length;
        buf.writeVarInt(size);

        // Build a palette of unique block types.
        Map<Block, Integer> palette = new LinkedHashMap<>();
        int cells = 0;
        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++)
                for (int k = 0; k < size; k++) {
                    BlockState state = msg.grid[i][j][k];
                    if (state != null) {
                        palette.putIfAbsent(state.getBlock(), palette.size() + 1);
                        cells++;
                    }
                }

        buf.writeVarInt(palette.size());
        for (Block block : palette.keySet())
            buf.writeResourceLocation(ForgeRegistries.BLOCKS.getKey(block));

        // Sparse cells: coords + palette index + facing/axis + pool id.
        buf.writeVarInt(cells);
        for (int i = 0; i < size; i++)
            for (int j = 0; j < size; j++)
                for (int k = 0; k < size; k++) {
                    BlockState state = msg.grid[i][j][k];
                    if (state == null) continue;
                    buf.writeByte(i);
                    buf.writeByte(j);
                    buf.writeByte(k);
                    buf.writeVarInt(palette.get(state.getBlock()));
                    int facing = 0;
                    if (state.hasProperty(BlockStateProperties.FACING))
                        facing = state.getValue(BlockStateProperties.FACING).ordinal() + 1;
                    else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
                        facing = state.getValue(BlockStateProperties.HORIZONTAL_FACING).ordinal() + 1;
                    else if (state.hasProperty(BlockStateProperties.AXIS))
                        facing = state.getValue(BlockStateProperties.AXIS).ordinal() + 7;
                    buf.writeByte(facing);
                    int rotation = state.hasProperty(BlockStateProperties.ROTATION_16) ? state.getValue(BlockStateProperties.ROTATION_16) + 1 : 0;
                    buf.writeByte(rotation);
                    int half = state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF) ? state.getValue(BlockStateProperties.DOUBLE_BLOCK_HALF).ordinal() + 1 : 0;
                    buf.writeByte(half);
				int bedPart = state.hasProperty(BlockStateProperties.BED_PART) ? state.getValue(BlockStateProperties.BED_PART).ordinal() + 1 : 0;
				buf.writeByte(bedPart);
				// When the state carries properties beyond the ones above (candles, repeater
				// delay, powered…), ship the full BlockState so they survive the round-trip.
				BlockState simple = state.getBlock().defaultBlockState();
				if (facing >= 1 && facing <= 6) {
					Direction dir = Direction.values()[facing - 1];
					if (simple.hasProperty(BlockStateProperties.FACING))
						simple = simple.setValue(BlockStateProperties.FACING, dir);
					else if (simple.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && dir.getAxis().isHorizontal())
						simple = simple.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
				} else if (facing >= 7 && facing <= 9) {
					if (simple.hasProperty(BlockStateProperties.AXIS))
						simple = simple.setValue(BlockStateProperties.AXIS, Direction.Axis.values()[facing - 7]);
				}
				if (rotation >= 1 && rotation <= 16 && simple.hasProperty(BlockStateProperties.ROTATION_16))
					simple = simple.setValue(BlockStateProperties.ROTATION_16, rotation - 1);
				if (half >= 1 && half <= 2 && simple.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))
					simple = simple.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.values()[half - 1]);
				if (bedPart >= 1 && bedPart <= 2 && simple.hasProperty(BlockStateProperties.BED_PART))
					simple = simple.setValue(BlockStateProperties.BED_PART, BedPart.values()[bedPart - 1]);
				// Field order must mirror decode(): pool, full, [state], data.
				buf.writeByte(msg.cellPool != null ? msg.cellPool[i][j][k] : 0);
				boolean full = !simple.equals(state);
				buf.writeBoolean(full);
				if (full) buf.writeNbt(net.minecraft.nbt.NbtUtils.writeBlockState(state));
				buf.writeNbt(msg.cellNbt != null ? msg.cellNbt[i][j][k] : null);
                }

        // View state.
        buf.writeVarInt(msg.layer);
        buf.writeFloat(msg.zoom);
        buf.writeVarInt(msg.panX);
        buf.writeVarInt(msg.panY);

        // Random pools.
        List<TileBuilder.RandomPool> pools = msg.pools != null ? msg.pools : List.of();
        buf.writeVarInt(pools.size());
        for (TileBuilder.RandomPool pool : pools) {
            buf.writeByte(pool.id);
            buf.writeBoolean(pool.dir);
            buf.writeByte(pool.dirMask);
            buf.writeVarInt(pool.blocks.size());
            for (Block b : pool.blocks)
                buf.writeResourceLocation(ForgeRegistries.BLOCKS.getKey(b));
        }
    }

    public static PacketBuilderGridSaver decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean preview = buf.readBoolean();
        int size = Math.max(TileBuilder.SIZE, Math.min(MAX_SIZE, buf.readVarInt()));

        int paletteSize = buf.readVarInt();
        List<Block> palette = new ArrayList<>(paletteSize);
        for (int i = 0; i < paletteSize; i++) {
            ResourceLocation id = buf.readResourceLocation();
            palette.add(ForgeRegistries.BLOCKS.getValue(id));
        }

        BlockState[][][] grid = new BlockState[size][size][size];
        byte[][][] cellPool = new byte[size][size][size];
        CompoundTag[][][] cellNbt = new CompoundTag[size][size][size];
        int cells = Math.min(buf.readVarInt(), size * size * size);
        for (int q = 0; q < cells; q++) {
            int i = buf.readByte() & 0xFF;
            int j = buf.readByte() & 0xFF;
            int k = buf.readByte() & 0xFF;
            int palIdx = buf.readVarInt();
            int facing = buf.readByte() & 0xFF;
            int rotation = buf.readByte() & 0xFF;
            int half = buf.readByte() & 0xFF;
            int bedPart = buf.readByte() & 0xFF;
				byte poolId = buf.readByte();
				boolean full = buf.readBoolean();
				CompoundTag fullState = full ? buf.readNbt() : null;
				CompoundTag data = buf.readNbt();
				if (i >= size || j >= size || k >= size) continue;
				if (palIdx > 0 && palIdx <= palette.size() && palette.get(palIdx - 1) != null) {
					BlockState state = palette.get(palIdx - 1).defaultBlockState();
					if (facing >= 1 && facing <= 6) {
						Direction dir = Direction.values()[facing - 1];
						if (state.hasProperty(BlockStateProperties.FACING))
							state = state.setValue(BlockStateProperties.FACING, dir);
						else if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && dir.getAxis().isHorizontal())
							state = state.setValue(BlockStateProperties.HORIZONTAL_FACING, dir);
					} else if (facing >= 7 && facing <= 9) {
						if (state.hasProperty(BlockStateProperties.AXIS))
							state = state.setValue(BlockStateProperties.AXIS, Direction.Axis.values()[facing - 7]);
					}
					if (rotation >= 1 && rotation <= 16 && state.hasProperty(BlockStateProperties.ROTATION_16))
						state = state.setValue(BlockStateProperties.ROTATION_16, rotation - 1);
					if (half >= 1 && half <= 2 && state.hasProperty(BlockStateProperties.DOUBLE_BLOCK_HALF))
						state = state.setValue(BlockStateProperties.DOUBLE_BLOCK_HALF, DoubleBlockHalf.values()[half - 1]);
					if (bedPart >= 1 && bedPart <= 2 && state.hasProperty(BlockStateProperties.BED_PART))
						state = state.setValue(BlockStateProperties.BED_PART, BedPart.values()[bedPart - 1]);
					if (fullState != null) state = TileBuilder.readBlockStateNbt(fullState);
					grid[i][j][k] = state;
					cellPool[i][j][k] = poolId;
					cellNbt[i][j][k] = data;
				}
        }

        int layer = buf.readVarInt();
        float zoom = buf.readFloat();
        int panX = buf.readVarInt();
        int panY = buf.readVarInt();

        int poolCount = buf.readVarInt();
        List<TileBuilder.RandomPool> pools = new ArrayList<>(poolCount);
        for (int q = 0; q < poolCount; q++) {
            byte id = buf.readByte();
            boolean dir = buf.readBoolean();
            byte dirMask = buf.readByte();
            TileBuilder.RandomPool pool = new TileBuilder.RandomPool(id, dir);
            pool.dirMask = dirMask;
            int blockCount = buf.readVarInt();
            for (int b = 0; b < blockCount; b++) {
                Block block = ForgeRegistries.BLOCKS.getValue(buf.readResourceLocation());
                if (block != null) pool.blocks.add(block);
            }
            pools.add(pool);
        }
        return new PacketBuilderGridSaver(pos, grid, preview, cellPool, cellNbt, pools,
                layer, zoom, panX, panY);
    }

    public static void handle(PacketBuilderGridSaver msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            var player = ctx.get().getSender();
            if (player != null) {
                var world = player.getCommandSenderWorld();
                if (world.getBlockEntity(msg.pos) instanceof TileBuilder builder) {
                    builder.setGridData(msg.grid, msg.cellPool != null ? msg.cellPool
                            : new byte[msg.grid.length][msg.grid.length][msg.grid.length], msg.cellNbt);
                    builder.preview = msg.preview;
                    builder.pools.clear();
                    if (msg.pools != null) builder.pools.addAll(msg.pools);
                    builder.guiLayer = Math.max(0, Math.min(msg.grid.length - 1, msg.layer));
                    builder.guiZoom = Math.max(1.0f, msg.zoom);
                    builder.guiPanX = msg.panX;
                    builder.guiPanY = msg.panY;
                    builder.setChanged();
                    builder.sync();
                }
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
