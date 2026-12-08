package com.teamwizardry.refraction.client.core;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.world.entity.EquipmentSlot;

import javax.annotation.Nonnull;

public class ModelReflectiveArmorHolder extends HumanoidModel<HumanoidRenderState> {

	private final EquipmentSlot slot;

	public ModelReflectiveArmorHolder(ModelPart root, EquipmentSlot slot) {
		super(root);
		this.slot = slot;
	}

	@Override
	public void setupAnim(@Nonnull HumanoidRenderState state) {
		super.setupAnim(state);

		head.visible = slot == EquipmentSlot.HEAD;
		hat.visible = false;
		body.visible = slot == EquipmentSlot.CHEST;
		rightArm.visible = slot == EquipmentSlot.CHEST;
		leftArm.visible = slot == EquipmentSlot.CHEST;
		rightLeg.visible = slot == EquipmentSlot.LEGS;
		leftLeg.visible = slot == EquipmentSlot.LEGS;
	}
}
