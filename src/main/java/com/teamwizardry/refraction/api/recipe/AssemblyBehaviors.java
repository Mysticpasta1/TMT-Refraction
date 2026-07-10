package com.teamwizardry.refraction.api.recipe;

import com.google.common.collect.HashBiMap;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.fml.ModLoadingContext;

import java.awt.Color;
import java.util.function.Function;

/**
 * @author WireSegal
 *         Created at 12:46 PM on 12/23/16.
 *
 * <p>1.20.1 port: LibrarianLib's {@code CommonUtilMethods.getCurrentModId()} is replaced by
 * {@link ModLoadingContext#getActiveNamespace()}.</p>
 */
public final class AssemblyBehaviors {
	private static final HashBiMap<String, IAssemblyBehavior> behaviors = HashBiMap.create();

	public static HashBiMap<String, IAssemblyBehavior> getBehaviors() {
		return behaviors;
	}

	public static IAssemblyBehavior register(String key, IAssemblyBehavior recipe) {
		key = ModLoadingContext.get().getActiveNamespace() + ":" + key;
		if (behaviors.containsKey(key))
			throw new IllegalArgumentException("Key " + key + " already used for an assembly recipe");
		behaviors.put(key, recipe);
		return recipe;
	}

	public static IAssemblyBehavior register(String key, ItemStack output, Color one, Color two, Object... inputs) {
		return register(key, new AssemblyRecipe(output, one, two, inputs));
	}

	public static IAssemblyBehavior register(String key, ItemStack output, Function<ItemStack, ItemStack> function, Color one, Color two, Object... inputs) {
		return register(key, new AssemblyRecipe(function.apply(output), one, two, inputs));
	}
}
