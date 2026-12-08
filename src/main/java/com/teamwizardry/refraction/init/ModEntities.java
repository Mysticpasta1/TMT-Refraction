package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import com.teamwizardry.refraction.common.entity.EntityGrenade;
import com.teamwizardry.refraction.common.entity.EntityLaserPointer;
import com.teamwizardry.refraction.common.entity.EntityPlasma;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Created by TheCodeWarrior
 *
 * <p>Entity types are registered through a {@link DeferredRegister}. Renderers are bound
 * client-side via {@code EntityRenderersEvent} in the client milestone.</p>
 */
public final class ModEntities {

	public static final DeferredRegister<EntityType<?>> ENTITIES =
			DeferredRegister.create(Registries.ENTITY_TYPE, Constants.MOD_ID);

	public static final DeferredHolder<EntityType<?>, EntityType<EntityLaserPointer>> LASER_POINTER =
			ENTITIES.register("laser_pointer", () -> EntityType.Builder.<EntityLaserPointer>of(EntityLaserPointer::new, MobCategory.MISC)
					.sized(0.1F, 0.1F).clientTrackingRange(32).updateInterval(1).build(key("laser_pointer")));

	public static final DeferredHolder<EntityType<?>, EntityType<EntityPlasma>> PLASMA =
			ENTITIES.register("plasma", () -> EntityType.Builder.<EntityPlasma>of(EntityPlasma::new, MobCategory.MISC)
					.sized(0.1F, 0.1F).clientTrackingRange(128).updateInterval(1).build(key("plasma")));

	public static final DeferredHolder<EntityType<?>, EntityType<EntityGrenade>> GRENADE =
			ENTITIES.register("grenade", () -> EntityType.Builder.<EntityGrenade>of(EntityGrenade::new, MobCategory.MISC)
					.sized(0.25F, 0.25F).clientTrackingRange(32).updateInterval(1).build(key("grenade")));

	private static ResourceKey<EntityType<?>> key(String name) {
		return ResourceKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath(Constants.MOD_ID, name));
	}

	private ModEntities() {
	}
}
