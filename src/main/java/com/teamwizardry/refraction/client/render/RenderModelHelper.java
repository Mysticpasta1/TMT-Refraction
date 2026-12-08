package com.teamwizardry.refraction.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.QuadInstance;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.ARGB;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix4fc;

import java.util.List;

/**
 * Small adapter between the 26.4 submit-node based renderers and the old immediate-mode code.
 *
 * <p>26.4 block entity renderers no longer receive a {@code MultiBufferSource}; they submit
 * geometry to a {@link SubmitNodeCollector}. This helper collects the baked parts of a standalone
 * block model and submits their quads as custom geometry, optionally with a global alpha multiplier
 * (used by the builder preview ghosts).</p>
 */
public final class RenderModelHelper {

	private RenderModelHelper() {
	}

	/** Collects all parts of a block state model, level-aware when a level is available. */
	public static List<BlockStateModelPart> collectParts(BlockStateModel model, BlockState state,
														 BlockAndTintGetter level, BlockPos pos, long seed) {
		List<BlockStateModelPart> parts = new java.util.ArrayList<>();
		model.collectParts(level, pos, state, RandomSource.create(seed), parts);
		return parts;
	}

	public static List<BlockStateModelPart> collectParts(BlockStateModel model, BlockState state) {
		return collectParts(model, state, BlockAndTintGetter.EMPTY, BlockPos.ZERO, 42L);
	}

	public static void submitParts(PoseStack poseStack, SubmitNodeCollector collector, List<BlockStateModelPart> parts,
								   RenderType renderType, int light, int overlay, float alpha) {
		if (parts.isEmpty()) return;
		collector.submitCustomGeometry(poseStack, renderType,
				(sourcePose, buffer) -> putParts(parts, sourcePose, buffer, light, overlay, alpha));
	}

	public static void submitPart(PoseStack poseStack, SubmitNodeCollector collector, BlockStateModelPart part,
								  RenderType renderType, int light, int overlay, float alpha) {
		submitParts(poseStack, collector, List.of(part), renderType, light, overlay, alpha);
	}

	public static void submitModel(PoseStack poseStack, SubmitNodeCollector collector, BlockStateModel model,
								   BlockState state, BlockAndTintGetter level, BlockPos pos, RenderType renderType,
								   int light, int overlay, float alpha) {
		submitParts(poseStack, collector, collectParts(model, state, level, pos, 42L), renderType, light, overlay, alpha);
	}

	public static void putParts(List<BlockStateModelPart> parts, PoseStack.Pose pose, VertexConsumer buffer,
								int light, int overlay, float alpha) {
		QuadInstance instance = new QuadInstance();
		instance.setLightCoords(light);
		instance.setOverlayCoords(overlay);
		instance.setColor(-1);

		VertexConsumer faded = alpha >= 0.999F ? buffer : new FadingVertexConsumer(buffer, alpha);
		for (BlockStateModelPart part : parts) {
			putPart(part, pose, faded, instance);
		}
	}

	public static void putPart(BlockStateModelPart part, PoseStack.Pose pose, VertexConsumer buffer,
							   QuadInstance instance) {
		for (Direction direction : Direction.values()) {
			for (BakedQuad quad : part.getQuads(direction)) {
				buffer.putBakedQuad(pose, quad, instance);
			}
		}
		for (BakedQuad quad : part.getQuads(null)) {
			buffer.putBakedQuad(pose, quad, instance);
		}
	}

	/**
	 * Wraps a vertex consumer and scales the alpha channel of every emitted vertex. The old
	 * previews got their ghost look by wrapping the buffer source this way; the submit-node
	 * pipeline has no buffer source, so the wrapper is applied to the quad writer instead.
	 */
	public static final class FadingVertexConsumer implements VertexConsumer {
		private final VertexConsumer parent;
		private final float alpha;

		public FadingVertexConsumer(VertexConsumer parent, float alpha) {
			this.parent = parent;
			this.alpha = alpha;
		}

		@Override
		public VertexConsumer addVertex(float x, float y, float z) {
			parent.addVertex(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setColor(int r, int g, int b, int a) {
			parent.setColor(r, g, b, Math.max(0, Math.min(255, (int) (a * alpha))));
			return this;
		}

		@Override
		public VertexConsumer setColor(int color) {
			parent.setColor(ARGB.multiplyAlpha(color, alpha));
			return this;
		}

		@Override
		public VertexConsumer setUv(float u, float v) {
			parent.setUv(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv1(int u, int v) {
			parent.setUv1(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv2(int u, int v) {
			parent.setUv2(u, v);
			return this;
		}

		@Override
		public VertexConsumer setUv3(float u, float v) {
			parent.setUv3(u, v);
			return this;
		}

		@Override
		public VertexConsumer setNormal(float x, float y, float z) {
			parent.setNormal(x, y, z);
			return this;
		}

		@Override
		public VertexConsumer setLineWidth(float width) {
			parent.setLineWidth(width);
			return this;
		}
	}

	/** Convenience for callers that still hold a raw matrix instead of a pose. */
	public static VertexConsumer addVertex(VertexConsumer consumer, Matrix4fc matrix, float x, float y, float z) {
		return consumer.addVertex(matrix, x, y, z);
	}
}
