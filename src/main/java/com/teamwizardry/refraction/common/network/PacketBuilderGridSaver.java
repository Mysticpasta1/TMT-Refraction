package com.teamwizardry.refraction.common.network;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.tile.TileBuilder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Saves the blueprint painted in the client grid editor to the server tile. The grid edge length
 * is dynamic (16 for a lone builder, 32/64 for cube banks), so cells are sent <b>sparsely</b>: a
 * block-id palette, then per painted cell its coords (one byte each), palette index, the full block
 * state id (covers facing, rotation, half, bed part and every other property), referenced random-pool
 * id (0 = fixed) and the cell's optional data tag (sign text / item-frame entity marker; null for
 * plain cells). The random pools themselves (id, type, direction mask, block list) travel alongside.
 */
public record PacketBuilderGridSaver(BlockPos pos, BlockState[][][] grid, boolean preview,
                                     byte[][][] cellPool, CompoundTag[][][] cellNbt,
                                     List<TileBuilder.RandomPool> pools,
                                     int layer, float zoom, int panX, int panY) implements CustomPacketPayload {

    private static final int MAX_SIZE = TileBuilder.SIZE * (1 << (TileBuilder.MAX_CUBE - 1));

    public static final CustomPacketPayload.Type<PacketBuilderGridSaver> TYPE =
            new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath(Constants.MOD_ID, "builder_grid_saver"));

    public static final StreamCodec<FriendlyByteBuf, PacketBuilderGridSaver> STREAM_CODEC = StreamCodec.of(
            PacketBuilderGridSaver::encode, PacketBuilderGridSaver::decode);

    public static void encode(FriendlyByteBuf buf, PacketBuilderGridSaver msg) {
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
            buf.writeResourceLocation(BuiltInRegistries.BLOCK.getKey(block));

        // Sparse cells: coords + palette index + full block state + pool id + optional data.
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
                    // One id covers every block-state property, including modded ones.
                    buf.writeVarInt(Block.BLOCK_STATE_REGISTRY.getId(state));
                    buf.writeByte(msg.cellPool != null ? msg.cellPool[i][j][k] : 0);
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
                buf.writeResourceLocation(BuiltInRegistries.BLOCK.getKey(b));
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
            palette.add(BuiltInRegistries.BLOCK.get(id));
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
            int stateId = buf.readVarInt();
            byte poolId = buf.readByte();
            CompoundTag data = buf.readNbt();
            if (i >= size || j >= size || k >= size) continue;
            if (palIdx > 0 && palIdx <= palette.size() && palette.get(palIdx - 1) != null) {
                grid[i][j][k] = Block.stateById(stateId);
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
                Block block = BuiltInRegistries.BLOCK.get(buf.readResourceLocation());
                if (block != null) pool.blocks.add(block);
            }
            pools.add(pool);
        }
        return new PacketBuilderGridSaver(pos, grid, preview, cellPool, cellNbt, pools,
                layer, zoom, panX, panY);
    }

    public static void handle(PacketBuilderGridSaver msg, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            var player = ctx.player();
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
    }

    @Override
    public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
