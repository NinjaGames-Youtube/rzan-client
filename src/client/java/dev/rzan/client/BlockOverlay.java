package dev.rzan.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderContext;
import net.fabricmc.fabric.api.client.rendering.v1.world.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.util.ARGB;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

/** Translucent blue fill on the block you are looking at. */
public final class BlockOverlay {
	private BlockOverlay() { }

	public static void register() {
		WorldRenderEvents.BEFORE_TRANSLUCENT.register(BlockOverlay::render);
	}

	private static void render(WorldRenderContext ctx) {
		if (!Config.get().blockOverlay) return;
		Minecraft mc = Minecraft.getInstance();
		if (!(mc.hitResult instanceof BlockHitResult hit) || hit.getType() == HitResult.Type.MISS) return;
		Vec3 cam = ctx.worldState().cameraRenderState.pos;
		PoseStack ps = ctx.matrices();
		ps.pushPose();
		ps.translate(-cam.x, -cam.y, -cam.z);
		AABB box = new AABB(hit.getBlockPos()).inflate(0.002);
		box(ps.last().pose(), ctx.consumers().getBuffer(RenderTypes.debugFilledBox()), box, ARGB.colorFromFloat(0.35f, 0.19f, 0.5f, 1.0f));
		ps.popPose();
	}

	private static void box(Matrix4f m, VertexConsumer v, AABB b, int c) {
		float x0 = (float) b.minX, y0 = (float) b.minY, z0 = (float) b.minZ, x1 = (float) b.maxX, y1 = (float) b.maxY, z1 = (float) b.maxZ;
		q(m, v, c, x0, y0, z0, x1, y0, z0, x1, y1, z0, x0, y1, z0);
		q(m, v, c, x1, y0, z1, x0, y0, z1, x0, y1, z1, x1, y1, z1);
		q(m, v, c, x0, y0, z1, x0, y0, z0, x0, y1, z0, x0, y1, z1);
		q(m, v, c, x1, y0, z0, x1, y0, z1, x1, y1, z1, x1, y1, z0);
		q(m, v, c, x0, y1, z0, x1, y1, z0, x1, y1, z1, x0, y1, z1);
		q(m, v, c, x0, y0, z1, x1, y0, z1, x1, y0, z0, x0, y0, z0);
	}

	private static void q(Matrix4f m, VertexConsumer v, int c, float... p) {
		for (int i = 0; i < 12; i += 3) v.addVertex(m, p[i], p[i + 1], p[i + 2]).setColor(c);
	}
}
