package com.teamwizardry.refraction.integration;

import com.teamwizardry.refraction.api.ConfigValues;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.fluids.FluidStack;
import net.minecraftforge.fluids.capability.IFluidHandler;
import slimeknights.tconstruct.library.recipe.TinkerRecipeTypes;
import slimeknights.tconstruct.library.recipe.melting.IMeltingContainer;
import slimeknights.tconstruct.library.recipe.melting.IMeltingRecipe;

import javax.annotation.Nullable;
import java.util.Optional;

/**
 * The red beam melts items the way a smeltery would.
 *
 * <p>Only ever loaded behind a {@code ModList.isLoaded("tconstruct")} guard in
 * {@link IntegrationEvents#init()}.</p>
 *
 * <p>An item entity held in a red beam is looked up against Tinkers' melting recipes rather than the
 * vanilla furnace ones, and its fluid drains into a tank underneath (or beside) it. The beam has to be
 * hot enough: potency scales linearly from {@code tinkers_min_temperature} to
 * {@code tinkers_max_temperature}, so a dim beam melts tin and only a full-strength one touches steel.</p>
 *
 * <p>The melt is all-or-nothing. If no tank is adjacent, or the fluid does not fit, the item survives
 * and {@link com.teamwizardry.refraction.common.effect.EffectBurn} falls back to vanilla smelting —
 * molten metal is never dumped on the floor.</p>
 */
public final class TinkersIntegration {

	/** Beams carry an alpha of 0-255; potency arrives already reduced by distance falloff. */
	private static final int MAX_POTENCY = 255;

	/** A laser gets no ore-doubling: melting an ore in mid-air yields exactly what the recipe says. */
	private static final IMeltingContainer.IOreRate NO_ORE_BOOST = (type, amount) -> amount;

	private TinkersIntegration() {
	}

	/** The single stack a beam is melting, as Tinkers' recipe system wants to see it. */
	private record BeamMeltingContainer(ItemStack stack) implements IMeltingContainer {
		@Override
		public ItemStack getStack() {
			return stack;
		}

		@Override
		public IOreRate getOreRate() {
			return NO_ORE_BOOST;
		}
	}

	/** The Tinkers' temperature a beam of this potency sustains. */
	private static int temperatureFor(int potency) {
		int min = ConfigValues.TINKERS_MIN_TEMPERATURE;
		int max = ConfigValues.TINKERS_MAX_TEMPERATURE;
		return min + (int) ((max - min) * (Mth.clamp(potency, 0, MAX_POTENCY) / (double) MAX_POTENCY));
	}

	/**
	 * Melts one item off {@code entity} into a neighbouring tank.
	 *
	 * @return true when a melt happened, so the caller skips vanilla smelting.
	 */
	static boolean melt(Level level, ItemEntity entity, int potency) {
		if (level.isClientSide) return false;

		ItemStack stack = entity.getItem();
		if (stack.isEmpty()) return false;

		BeamMeltingContainer container = new BeamMeltingContainer(stack.copyWithCount(1));
		Optional<IMeltingRecipe> found = level.getRecipeManager()
				.getRecipeFor(TinkerRecipeTypes.MELTING.get(), container, level);
		if (found.isEmpty()) return false;

		IMeltingRecipe recipe = found.get();
		if (recipe.getTemperature(container) > temperatureFor(potency)) return false;

		FluidStack output = recipe.getOutput(container);
		if (output.isEmpty()) return false;

		IFluidHandler tank = findTank(level, entity.blockPosition());
		if (tank == null) return false;
		// All-or-nothing: a partial fill would silently destroy the remainder.
		if (tank.fill(output.copy(), IFluidHandler.FluidAction.SIMULATE) < output.getAmount()) return false;

		tank.fill(output.copy(), IFluidHandler.FluidAction.EXECUTE);
		recipe.handleByproducts(container, tank);

		stack.shrink(1);
		if (stack.isEmpty()) entity.discard();
		else entity.setItem(stack);

		if (level instanceof ServerLevel server) {
			server.sendParticles(ParticleTypes.LAVA, entity.getX(), entity.getY() + 0.2, entity.getZ(), 3, 0.1, 0.1, 0.1, 0.0);
			server.playSound(null, entity.blockPosition(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.3F, 1.8F);
		}
		return true;
	}

	/** The tank the melt drains into: the block underneath the item first, then its horizontal neighbours. */
	@Nullable
	private static IFluidHandler findTank(Level level, BlockPos itemPos) {
		IFluidHandler below = tankAt(level, itemPos.below(), Direction.UP);
		if (below != null) return below;

		for (Direction side : Direction.Plane.HORIZONTAL) {
			IFluidHandler beside = tankAt(level, itemPos.relative(side), side.getOpposite());
			if (beside != null) return beside;
		}
		return null;
	}

	@Nullable
	private static IFluidHandler tankAt(Level level, BlockPos pos, Direction face) {
		BlockEntity be = level.getBlockEntity(pos);
		return be == null ? null : be.getCapability(ForgeCapabilities.FLUID_HANDLER, face).orElse(null);
	}
}
