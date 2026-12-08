package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.ConfigValues;
import com.teamwizardry.refraction.api.PosUtils;
import com.teamwizardry.refraction.api.beam.Beam;
import com.teamwizardry.refraction.api.beam.EffectTracker;
import com.teamwizardry.refraction.api.beam.IBeamOwner;
import com.teamwizardry.refraction.init.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;
import com.teamwizardry.refraction.common.caps.RefractionItemHandler;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.UUID;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: LibrarianLib's {@code ModuleInventory}/auto-sync becomes a NeoForge
 * {@link RefractionItemHandler} exposed as an item-handler capability by {@code ModCapabilities};
 * {@code BlockDirectional.FACING}->{@link BlockStateProperties#FACING};
 * {@code net.minecraft.init.Items}->{@link Items}. The glowstone glitter particle effect (formerly
 * {@code ParticleBuilder}/{@code ParticleSpawner} inside a client runnable — which also incorrectly
 * gated the beam) is deferred to the client/particle milestone; the beam + fuel logic now runs
 * server-side as intended.</p>
 */
public class TileLaser extends BlockEntity implements IBeamOwner {

	@Nullable
	private UUID beamOwner;

	public final RefractionItemHandler inventory = new RefractionItemHandler(1) {
		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (stack.getItem() == Items.GLOWSTONE_DUST) return super.insertItem(slot, stack, simulate);
			else return stack;
		}

		@Override
		protected void onContentsChanged(int slot, ItemStack previousContents) {
			setChanged();
		}
	};
	public int tick = 0;

	public TileLaser(BlockPos pos, BlockState state) {
		super(ModBlockEntities.LASER.get(), pos, state);
	}

	public static void tick(Level level, BlockPos pos, BlockState state, TileLaser tile) {
		if (level.getBlockEntity(pos) != tile || level.hasNeighborSignal(pos) || level.getBestNeighborSignal(pos) > 0)
			return;
		if (tile.inventory.getStackInSlot(0).isEmpty()) return;

		Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
		Direction face = state.getValue(BlockStateProperties.FACING);
		Vec3 vec = PosUtils.getVecFromFacing(face);

		// TODO: client-side glowstone glitter particles (was ParticleBuilder/ParticleSpawner) —
		//  restore during the client/particle milestone via RegisterParticleProvidersEvent.

		Color color = new Color(255, 255, 255, ConfigValues.GLOWSTONE_ALPHA);
		new Beam(level, center, vec, EffectTracker.getEffect(color)).setOwner(tile.beamOwner).spawn();

		if (tile.tick < ConfigValues.GLOWSTONE_FUEL_EXPIRE_DELAY) tile.tick++;
		else {
			tile.tick = 0;
			tile.inventory.extractItem(0, 1, false);
			tile.setChanged();
		}
	}

	@Nullable
	@Override
	public UUID getBeamOwner() {
		return beamOwner;
	}

	@Override
	public void setBeamOwner(@Nullable UUID owner) {
		this.beamOwner = owner;
		setChanged();
	}

	@Override
	protected void saveAdditional(@Nonnull ValueOutput output) {
		super.saveAdditional(output);
		inventory.serialize(output.child("inventory"));
		output.putInt("tick", tick);
		IBeamOwner.save(output, beamOwner);
	}

	@Override
	public void loadAdditional(@Nonnull ValueInput input) {
		super.loadAdditional(input);
		inventory.deserialize(input.childOrEmpty("inventory"));
		tick = input.getIntOr("tick", 0);
		beamOwner = IBeamOwner.load(input);
	}
}
