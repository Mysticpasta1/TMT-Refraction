package com.teamwizardry.refraction.api;

import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;

/**
 * A pair of (distinct) {@link Direction}s, replacing LibrarianLib's
 * {@code features.utilities.EnumBiFacing}. Used as the fiber-optic cable's connected-state property.
 *
 * <p>Ordinal order is preserved from the 1.12 enum so the optic-fiber AABB/model indices still line
 * up.</p>
 */
public enum EnumBiFacing implements StringRepresentable {
	UP_NORTH(Direction.UP, Direction.NORTH),
	UP_SOUTH(Direction.UP, Direction.SOUTH),
	UP_WEST(Direction.UP, Direction.WEST),
	UP_EAST(Direction.UP, Direction.EAST),
	UP_DOWN(Direction.UP, Direction.DOWN),
	DOWN_NORTH(Direction.DOWN, Direction.NORTH),
	DOWN_SOUTH(Direction.DOWN, Direction.SOUTH),
	DOWN_WEST(Direction.DOWN, Direction.WEST),
	DOWN_EAST(Direction.DOWN, Direction.EAST),
	WEST_NORTH(Direction.WEST, Direction.NORTH),
	WEST_SOUTH(Direction.WEST, Direction.SOUTH),
	WEST_EAST(Direction.WEST, Direction.EAST),
	EAST_NORTH(Direction.EAST, Direction.NORTH),
	EAST_SOUTH(Direction.EAST, Direction.SOUTH),
	NORTH_SOUTH(Direction.NORTH, Direction.SOUTH);

	private final Direction primary;
	private final Direction secondary;

	EnumBiFacing(Direction primary, Direction secondary) {
		this.primary = primary;
		this.secondary = secondary;
	}

	public Direction getPrimary() {
		return primary;
	}

	public Direction getSecondary() {
		return secondary;
	}

	public boolean contains(Direction facing) {
		return primary == facing || secondary == facing;
	}

	public Direction getOther(Direction facing) {
		return facing == primary ? secondary : primary;
	}

	@Nullable
	public static EnumBiFacing getBiForFacings(Direction a, Direction b) {
		if (a == null || b == null || a == b) return null;
		for (EnumBiFacing value : values()) {
			if ((value.primary == a && value.secondary == b) || (value.primary == b && value.secondary == a))
				return value;
		}
		return null;
	}

	@Override
	@Nonnull
	public String getSerializedName() {
		return name().toLowerCase();
	}
}
