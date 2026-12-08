package com.teamwizardry.refraction.api;

import com.teamwizardry.refraction.api.beam.IReflectiveArmor;
import com.teamwizardry.refraction.api.internal.DummyInternalHandler;
import com.teamwizardry.refraction.api.internal.IInternalHandler;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.phys.Vec3;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.awt.Color;
import java.util.ArrayList;
import java.util.List;

/**
 * Created by Saad on 10/9/2016.
 *
 * <p>1.20.1 notes: {@code EnumDyeColor}->{@link DyeColor} ({@code SILVER}->{@code LIGHT_GRAY}),
 * {@code RayTraceResult}->{@link HitResult}/{@link BlockHitResult}, {@code World}->Level,
 * {@code getArmorInventoryList()}->{@link LivingEntity#getArmorSlots()}. The old
 * {@code OreDictionary}/item-metadata recipe-matching helpers were removed — recipe comparison in
 * 1.20.1 is tag/ingredient based and belongs in the (data-driven) recipe layer.</p>
 */
public final class Utils {

	// DO NOT MODIFY
	public static IInternalHandler HANDLER = new DummyInternalHandler();

	private Utils() {
	}

	public static Color getColorFromDyeEnum(DyeColor dye) {
		switch (dye) {
			case WHITE:
				return Color.WHITE;
			case ORANGE:
				return Color.ORANGE;
			case MAGENTA:
				return Color.MAGENTA;
			case LIGHT_BLUE:
				return new Color(0xadd8e6);
			case YELLOW:
				return Color.YELLOW;
			case LIME:
				return new Color(0x32cd32);
			case PINK:
				return Color.PINK;
			case GRAY:
				return Color.GRAY;
			case LIGHT_GRAY:
				return new Color(0xd3d3d3);
			case CYAN:
				return Color.CYAN;
			case PURPLE:
				return new Color(0xa020f0);
			case BLUE:
				return Color.BLUE;
			case BROWN:
				return new Color(0x8b4513);
			case GREEN:
				return Color.GREEN;
			case RED:
				return Color.RED;
			case BLACK:
				return Color.BLACK;
			default:
				return Color.WHITE;
		}
	}

	public static boolean doColorsMatchNoAlpha(@Nonnull Color color1, @Nonnull Color color2) {
		return color1.getRed() == color2.getRed() && color1.getGreen() == color2.getGreen() && color1.getBlue() == color2.getBlue();
	}

	public static boolean doColorsMatch(@Nonnull Color color1, @Nonnull Color color2) {
		return color1.getRed() == color2.getRed() && color1.getGreen() == color2.getGreen() && color1.getBlue() == color2.getBlue() && color1.getAlpha() == color2.getAlpha();
	}

	public static Color mixColors(Color color1, Color color2, double percent) {
		float r = ((color1.getRed() / 255f) + (color2.getRed() / 255f)) / 2f;
		float g = ((color1.getGreen() / 255f) + (color2.getGreen() / 255f)) / 2f;
		float b = ((color1.getBlue() / 255f) + (color2.getBlue() / 255f)) / 2f;
		float a = ((color1.getAlpha() / 255f) + (color2.getAlpha() / 255f)) / 2f;

		if (Math.round(r * 255f) == color2.getRed()) r = color2.getRed() / 255f;
		if (Math.round(g * 255f) == color2.getGreen()) g = color2.getGreen() / 255f;
		if (Math.round(b * 255f) == color2.getBlue()) b = color2.getBlue() / 255f;
		if (Math.round(a * 255f) == color2.getAlpha()) a = color2.getAlpha() / 255f;

		return new Color(r, g, b, a);
	}

	/**
	 * Returns whatever side of a block that the given beam is hitting.
	 *
	 * @param trace the {@link HitResult} to be checked
	 * @return the {@link Direction} of the beam-block collision, or {@code null}
	 */
	@Nullable
	public static Direction getCollisionSide(HitResult trace) {
		if (trace != null && trace.getType() == HitResult.Type.BLOCK) {
			BlockPos pos = ((BlockHitResult) trace).getBlockPos();
			Vec3 hitPos = trace.getLocation();
			Vec3 center = new Vec3(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5);
			Vec3 dir = hitPos.subtract(center);
			return Direction.getApproximateNearest((float) dir.x, (float) dir.y, (float) dir.z);
		}
		return null;
	}

	public static boolean simpleAreStacksEqual(ItemStack stack, ItemStack stack2) {
		return stack.getItem() == stack2.getItem();
	}

	public static double getColorDistance(Color one, Color two) {
		if (one == null || two == null) return Double.MAX_VALUE;
		double meanRed = (one.getRed() + two.getRed()) / 2.0;
		int r = one.getRed() - two.getRed();
		int g = one.getGreen() - two.getGreen();
		int b = one.getBlue() - two.getBlue();
		double weightR = 2 + meanRed / 256;
		double weightG = 4;
		double weightB = 2 + (255 - meanRed) / 256;
		return weightR * r * r + weightG * g * g + weightB * b * b;
	}

	@Nullable
	public static ItemStack getStackFromString(String itemId) {
		Identifier location = Identifier.parse(itemId);
		ItemStack stack = null;

		if (BuiltInRegistries.ITEM.containsKey(location)) {
			Item item = BuiltInRegistries.ITEM.getValue(location);
			if (item != null) stack = new ItemStack(item);

		} else if (BuiltInRegistries.BLOCK.containsKey(location)) {
			Block block = BuiltInRegistries.BLOCK.getValue(location);
			if (block != null) stack = new ItemStack(block);

		}
		return stack;
	}

	/**
	 * Greedy bijection match: every {@code input} stack must be consumed by exactly one of the
	 * {@code required} ingredients, and every ingredient must be satisfied. Replaces the 1.12
	 * {@code OreDictionary}-based {@code matchItemLists}/{@code itemEquals} helpers.
	 */
	public static boolean matchIngredients(List<ItemStack> input, List<Ingredient> required) {
		if (input.size() != required.size()) return false;
		List<Ingredient> remaining = new ArrayList<>(required);
		for (ItemStack stack : input) {
			boolean matched = false;
			for (int j = 0; j < remaining.size(); j++) {
				if (remaining.get(j).test(stack)) {
					remaining.remove(j);
					matched = true;
					break;
				}
			}
			if (!matched) return false;
		}
		return remaining.isEmpty();
	}

	public static boolean entityWearsFullReflective(LivingEntity entity) {
		for (net.minecraft.world.entity.EquipmentSlot slot : new net.minecraft.world.entity.EquipmentSlot[]{
				net.minecraft.world.entity.EquipmentSlot.HEAD, net.minecraft.world.entity.EquipmentSlot.CHEST,
				net.minecraft.world.entity.EquipmentSlot.LEGS, net.minecraft.world.entity.EquipmentSlot.FEET}) {
			ItemStack armor = entity.getItemBySlot(slot);
			if (armor.isEmpty() || !(armor.getItem() instanceof IReflectiveArmor)) {
				return false;
			}
		}
		return true;
	}
}
