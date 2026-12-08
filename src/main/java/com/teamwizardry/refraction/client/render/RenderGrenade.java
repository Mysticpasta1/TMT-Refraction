package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.teamwizardry.refraction.common.entity.EntityGrenade;
import com.teamwizardry.refraction.init.ModItems;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.ThrownItemRenderState;
import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemDisplayContext;

import javax.annotation.Nonnull;

import static com.teamwizardry.refraction.common.entity.EntityGrenade.DATA_COLOR;

public class RenderGrenade extends EntityRenderer<EntityGrenade, RenderGrenade.State> {

	private final ItemModelResolver itemModelResolver;

	public static class State extends ThrownItemRenderState {
		public int color;
		public int life;
	}

	public RenderGrenade(EntityRendererProvider.Context ctx, Item item) {
		super(ctx);
		this.itemModelResolver = ctx.getItemModelResolver();
		this.shadowRadius = 0.15F;
		this.shadowStrength = 0.75F;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(@Nonnull EntityGrenade entity, @Nonnull State state, float partialTicks) {
		super.extractRenderState(entity, state, partialTicks);
		state.color = entity.getEntityData().get(DATA_COLOR);
		state.life = entity.life;
		this.itemModelResolver.updateForTopItem(state.item, ModItems.GRENADE.get().getDefaultInstance(),
				ItemDisplayContext.GROUND, entity.level(), null, entity.getId());
	}

	@Override
	public void submit(@Nonnull State state, @Nonnull PoseStack poseStack, @Nonnull SubmitNodeCollector collector,
					   @Nonnull CameraRenderState camera) {
		if (state.life > 0 && !state.item.isEmpty()) {
			poseStack.pushPose();
			poseStack.translate(0, 0.15, 0);
			state.item.submit(poseStack, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, state.outlineColor);
			poseStack.popPose();
		}
		super.submit(state, poseStack, collector, camera);
	}
}
