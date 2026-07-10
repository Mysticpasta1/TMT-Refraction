package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.common.entity.EntityGrenade;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;

import javax.annotation.Nonnull;
import java.awt.*;

import static com.teamwizardry.refraction.common.entity.EntityGrenade.DATA_COLOR;

public class RenderGrenade extends EntityRenderer<EntityGrenade> {

	private final ItemRenderer itemRenderer;

	public RenderGrenade(EntityRendererProvider.Context ctx, net.minecraft.world.item.Item item) {
		super(ctx);
		this.itemRenderer = ctx.getItemRenderer();
		this.shadowRadius = 0.15F;
		this.shadowStrength = 0.75F;
	}

	@Override
	public void render(@Nonnull EntityGrenade entity, float entityYaw, float partialTicks, PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
		super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
		Color color = new Color(entity.getEntityData().get(DATA_COLOR), true);

		if (entity.life <= 0) {
			// TODO: Star render (needs proper matrix state)
		}

		// Render the item (grenade)
		if (entity.life > 0) {
			poseStack.pushPose();
			poseStack.translate(0, 0.15, 0);
			itemRenderer.renderStatic(ModItems.GRENADE.get().getDefaultInstance(), ItemDisplayContext.GROUND, packedLight, OverlayTexture.NO_OVERLAY, poseStack, buffer, entity.level(), entity.getId());
			poseStack.popPose();
		}
	}

	@Override
	public ResourceLocation getTextureLocation(@Nonnull EntityGrenade entity) {
		return null;
	}
}
