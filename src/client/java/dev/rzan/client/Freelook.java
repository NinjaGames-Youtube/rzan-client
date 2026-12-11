package dev.rzan.client;

import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Hold the freelook key: the camera turns freely while the player keeps facing the same way. */
public final class Freelook {
	public static boolean active = false;
	public static float yaw, pitch;
	private static CameraType saved;
	private Freelook() { }

	public static void update(Minecraft mc, boolean keyDown) {
		boolean want = keyDown && Config.get().freelook && mc.player != null && mc.screen == null;
		if (want && !active) {
			active = true; yaw = mc.player.getYRot(); pitch = mc.player.getXRot();
			saved = mc.options.getCameraType();
			if (saved.isFirstPerson()) mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
		} else if (!want && active) {
			active = false;
			if (saved != null) mc.options.setCameraType(saved);
		}
	}

	public static void turn(double dx, double dy) {
		yaw += (float) dx * 0.15f;
		pitch = Mth.clamp(pitch + (float) dy * 0.15f, -90f, 90f);
	}
}
