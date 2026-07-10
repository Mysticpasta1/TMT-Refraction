package com.teamwizardry.refraction.client.core;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;

import javax.annotation.Nonnull;

public class ModelReflectiveArmorHolder extends HumanoidModel<LivingEntity> {

	private final EquipmentSlot slot;

	public ModelReflectiveArmorHolder(ModelPart root, EquipmentSlot slot) {
		super(root);
		this.slot = slot;
	}

	@Override
	public void setupAnim(@Nonnull LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks, float netHeadYaw, float headPitch) {
		super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

		head.visible = slot == EquipmentSlot.HEAD;
		hat.visible = false;
		body.visible = slot == EquipmentSlot.CHEST;
		rightArm.visible = slot == EquipmentSlot.CHEST;
		leftArm.visible = slot == EquipmentSlot.CHEST;
		rightLeg.visible = slot == EquipmentSlot.LEGS;
		leftLeg.visible = slot == EquipmentSlot.LEGS;
	}
}
