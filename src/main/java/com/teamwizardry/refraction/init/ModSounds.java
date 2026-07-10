package com.teamwizardry.refraction.init;

import com.teamwizardry.refraction.api.Constants;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

import java.util.ArrayList;
import java.util.List;

/**
 * Created by Saad on 8/15/2016.
 *
 * <p>1.20.1 port: {@code GameRegistry}/{@code new SoundEvent().setRegistryName} ->
 * {@link DeferredRegister} of {@link SoundEvent#createVariableRangeEvent}. The
 * {@code light_bridges}/{@code electrical_hums} {@link SoundEvent} lists are filled by
 * {@link #init()} once registration has completed (called from common setup).</p>
 */
public final class ModSounds {

	public static final DeferredRegister<SoundEvent> SOUND_EVENTS =
			DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, Constants.MOD_ID);

	public static final RegistryObject<SoundEvent> CRACKLE = register("crackle");

	private static final List<RegistryObject<SoundEvent>> LIGHT_BRIDGE_OBJS = new ArrayList<>();
	private static final List<RegistryObject<SoundEvent>> ELECTRICAL_HUM_OBJS = new ArrayList<>();

	public static final ArrayList<SoundEvent> light_bridges = new ArrayList<>();
	public static final ArrayList<SoundEvent> electrical_hums = new ArrayList<>();

	static {
		for (int i = 1; i <= 20; i++) LIGHT_BRIDGE_OBJS.add(register(String.format("light_bridge_%02d", i)));
		for (int i = 1; i <= 16; i++) ELECTRICAL_HUM_OBJS.add(register(String.format("electrical_hum_%02d", i)));
	}

	/** Resolves the {@link RegistryObject}s into the plain {@link SoundEvent} lists. Call after registration. */
	public static void init() {
		if (!light_bridges.isEmpty()) return;
		LIGHT_BRIDGE_OBJS.forEach(o -> light_bridges.add(o.get()));
		ELECTRICAL_HUM_OBJS.forEach(o -> electrical_hums.add(o.get()));
	}

	private static RegistryObject<SoundEvent> register(String name) {
		return SOUND_EVENTS.register(name, () -> SoundEvent.createVariableRangeEvent(new ResourceLocation(Constants.MOD_ID, name)));
	}

	private ModSounds() {
	}
}
