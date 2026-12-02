package com.teamwizardry.refraction.api;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.NotNull;

/**
 * A dimension + position pair, replacing LibrarianLib's {@code features.utilities.DimWithPos}.
 *
 * <p>1.20.1: a dimension is a {@link ResourceKey}&lt;{@link Level}&gt; rather than the old int id.</p>
 */
public record DimWithPos(ResourceKey<Level> dim, BlockPos pos) {

	public DimWithPos(Level level, BlockPos pos) {
		this(level.dimension(), pos);
	}

	public DimWithPos(ResourceKey<Level> dim, BlockPos pos) {
		this.dim = dim;
		this.pos = pos.immutable();
	}


	/**
	 * Round-trippable string form: {@code <dimension location>;<packed pos long>}.
	 */
	@Override
	public @NotNull String toString() {
		return dim.location() + ";" + pos.asLong();
	}

	public static DimWithPos fromString(String s) {
		int split = s.lastIndexOf(';');
		ResourceKey<Level> dim = ResourceKey.create(Registries.DIMENSION, ResourceLocation.parse(s.substring(0, split)));
		BlockPos pos = BlockPos.of(Long.parseLong(s.substring(split + 1)));
		return new DimWithPos(dim, pos);
	}

	@Override
	public boolean equals(Object o) {
		if (this == o) return true;
		if (!(o instanceof DimWithPos that)) return false;
		return dim.equals(that.dim) && pos.equals(that.pos);
	}

}
