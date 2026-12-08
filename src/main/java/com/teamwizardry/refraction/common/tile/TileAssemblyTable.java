package com.teamwizardry.refraction.common.tile;

import com.teamwizardry.refraction.api.EventAssemblyTableCraft;
import com.teamwizardry.refraction.api.MultipleBeamTile;
import com.teamwizardry.refraction.api.recipe.AssemblyBehaviors;
import com.teamwizardry.refraction.api.recipe.AssemblyTableRecipe;
import com.teamwizardry.refraction.api.recipe.IAssemblyBehavior;
import com.teamwizardry.refraction.init.ModBlockEntities;
import com.teamwizardry.refraction.init.recipies.ModRecipes;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import com.teamwizardry.refraction.common.caps.RefractionItemHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * Created by Demoniaque
 *
 * <p>1.20.1 port: extends the ported {@link MultipleBeamTile}. LibrarianLib's custom byte-stream sync
 * ({@code readCustomBytes}/{@code writeCustomBytes} + {@code CommonUtilMethods}) is dropped in favour
 * of vanilla NBT sync (inherited {@code getUpdateTag}/{@code getUpdatePacket}); the two inventories
 * are exposed as NeoForge item-handler capabilities (output on {@link Direction#DOWN},
 * inventory on the other sides). The assembly-recipe API ({@code AssemblyBehaviors}/
 * {@code IAssemblyBehavior}) and the progress/done particle packets are part of later milestones and
 * are referenced/stubbed here.</p>
 */
public class TileAssemblyTable extends MultipleBeamTile {

	/**
	 * The locked-in recipe, resolved lazily: {@link #load} runs before the block entity is given a
	 * level, so the recipe manager isn't reachable there. {@link #behaviorKey} is the persisted and
	 * synced truth; {@code behavior} is a server-side cache of it.
	 */
	@Nullable
	public IAssemblyBehavior behavior;
	/** Id of the in-progress recipe ({@code null} when idle). Drives the inventory locks on both sides. */
	@Nullable
	private String behaviorKey;

	/** True while a craft is under way, so the table refuses to be loaded or emptied mid-craft. */
	public boolean isCrafting() {
		return behaviorKey != null;
	}

	@Nonnull
	public RefractionItemHandler output = new RefractionItemHandler(1) {
		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			return stack;
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (isCrafting()) return ItemStack.EMPTY;
			else return super.extractItem(slot, amount, simulate);
		}

		@Override
		protected void onContentsChanged(int slot, ItemStack previousContents) {
			setChanged();
		}
	};

	@Nonnull
	public RefractionItemHandler inventory = new RefractionItemHandler(54) {
		@Nonnull
		@Override
		public ItemStack insertItem(int slot, @Nonnull ItemStack stack, boolean simulate) {
			if (!output.getStackInSlot(0).isEmpty()) return stack;
			if (isCrafting()) return stack;
			return super.insertItem(slot, stack, simulate);
		}

		@Nonnull
		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			if (!output.getStackInSlot(0).isEmpty()) return ItemStack.EMPTY;
			if (isCrafting()) return ItemStack.EMPTY;
			return super.extractItem(slot, amount, simulate);
		}

		@Override
		protected int getCapacity(int slot, @Nonnull ItemResource resource) {
			return 1;
		}

		@Override
		protected void onContentsChanged(int slot, ItemStack previousContents) {
			setChanged();
		}
	};

	public int craftingTime = 0;

	public TileAssemblyTable(BlockPos pos, BlockState state) {
		super(ModBlockEntities.ASSEMBLY_TABLE.get(), pos, state);
	}

	@Override
	public void loadAdditional(@Nonnull net.minecraft.world.level.storage.ValueInput input) {
		super.loadAdditional(input);
		behaviorKey = input.getStringOr("behavior", "");
		if (behaviorKey.isEmpty()) behaviorKey = null;
		behavior = null; // re-resolved on the next tick, once a level (and recipe manager) exists
		inventory.deserialize(input.childOrEmpty("items"));
		output.deserialize(input.childOrEmpty("beamOutputs"));
		craftingTime = input.getIntOr("craftingTime", 0);
	}

	@Override
	protected void saveAdditional(@Nonnull net.minecraft.world.level.storage.ValueOutput output) {
		super.saveAdditional(output);
		if (behaviorKey != null) output.putString("behavior", behaviorKey);
		inventory.serialize(output.child("items"));
		this.output.serialize(output.child("beamOutputs"));
		output.putInt("craftingTime", craftingTime);
	}

	/**
	 * Every recipe the table can run: the data-driven ones first, then any an addon registered in
	 * code through {@link AssemblyBehaviors}.
	 */
	private Iterable<Map.Entry<String, IAssemblyBehavior>> allBehaviors() {
		List<Map.Entry<String, IAssemblyBehavior>> all = new ArrayList<>();
		if (level != null && level.getServer() != null)
			for (net.minecraft.world.item.crafting.RecipeHolder<?> holder : level.getServer().getRecipeManager().getRecipes())
				if (holder.value() instanceof AssemblyTableRecipe recipe)
					all.add(Map.entry(holder.id().toString(), recipe));
		for (Map.Entry<String, IAssemblyBehavior> entry : AssemblyBehaviors.getBehaviors().entrySet())
			all.add(Map.entry(entry.getKey(), entry.getValue()));
		return all;
	}

	/** Re-attaches {@link #behavior} to the id restored from NBT, once the recipe manager is reachable. */
	@Nullable
	private IAssemblyBehavior resolveBehavior() {
		if (behavior != null || behaviorKey == null) return behavior;
		for (Map.Entry<String, IAssemblyBehavior> entry : allBehaviors())
			if (entry.getKey().equals(behaviorKey)) {
				behavior = entry.getValue();
				return behavior;
			}
		// The recipe was removed from the pack while a craft was in progress: let the table go idle
		// rather than stay locked forever.
		behaviorKey = null;
		craftingTime = 0;
		setChanged();
		return null;
	}


	@Override
	public void serverTick() {
		super.serverTick();
		if (level.isClientSide() || inputBeams.isEmpty()) return;
		if (!level.hasNeighborSignal(worldPosition) && level.getBestNeighborSignal(worldPosition) == 0) return;
		if (outputBeam == null) return;

		Color color = outputBeam.getColor();

		IAssemblyBehavior behavior = resolveBehavior();
		if (behavior != null) {
			if (behavior.tick(color, inventory, output, craftingTime++)) {
				// Crafting in progress: red sparks swirling above the table (was PacketAssemblyProgressParticles).
				if (craftingTime % 4 == 0 && level instanceof net.minecraft.server.level.ServerLevel sl)
					sl.sendParticles(net.minecraft.core.particles.DustParticleOptions.REDSTONE,
							worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5,
							4, 0.3, 0.15, 0.3, 0.0);
			} else {
				EventAssemblyTableCraft eventAssemblyTableCraft = new EventAssemblyTableCraft(level, worldPosition, output.getStackInSlot(0));
				NeoForge.EVENT_BUS.post(eventAssemblyTableCraft);
				this.behavior = null;
				behaviorKey = null;
				// Done: green flash (was PacketAssemblyDoneParticles).
				if (level instanceof net.minecraft.server.level.ServerLevel sl)
					sl.sendParticles(net.minecraft.core.particles.ParticleTypes.HAPPY_VILLAGER,
							worldPosition.getX() + 0.5, worldPosition.getY() + 1.1, worldPosition.getZ() + 0.5,
							25, 0.4, 0.3, 0.4, 0.0);
			}
			setChanged();
			sync();
			return;
		}

		// getAllRecipesFor copies its result, so don't walk the recipe manager on an empty table.
		if (com.teamwizardry.refraction.api.CapsUtils.getOccupiedSlotCount(inventory) == 0) return;

		for (Map.Entry<String, IAssemblyBehavior> entry : allBehaviors()) {
			if (entry.getValue().canAccept(color, inventory)) {
				craftingTime = 0;
				this.behavior = entry.getValue();
				behaviorKey = entry.getKey();
				setChanged();
				sync();
				break;
			}
		}
	}
}
