package dev.rzan.client;

import net.minecraft.client.CloudStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.server.level.ParticleStatus;
import net.minecraft.network.chat.Component;

/** Auto FPS boost (steps video settings down/up in 4 levels) + FPS cap while the window is unfocused. */
public final class Boost {
	private static final int[] RENDER = { 99, 99, 99, 10, 6 }, SIM = { 99, 99, 8, 8, 5 };
	private static final double[] ENT = { 5.0, 0.75, 0.75, 0.5, 0.5 };
	private static final int[] PART = { 0, 1, 1, 2, 2 };
	private static int level = 0, ticks = 0, cooldown = 0, low = 0, high = 0, savedLimit = -1;
	private static int bRender, bSim, bBlend; private static double bEnt; private static ParticleStatus bPart; private static CloudStatus bCloud;
	private Boost() { }

	public static void tick(Minecraft mc) {
		Config c = Config.get();
		boolean wantCap = c.unfocusedLimit && !mc.isWindowActive();
		if (wantCap && savedLimit < 0) { savedLimit = mc.options.framerateLimit().get(); mc.options.framerateLimit().set(Math.min(savedLimit, 15)); }
		else if (!wantCap && savedLimit >= 0) { mc.options.framerateLimit().set(savedLimit); savedLimit = -1; }

		if (!c.autoBoost || mc.level == null || mc.screen != null || !mc.isWindowActive() || !FpsMeter.fresh()) return;
		if (cooldown > 0) { cooldown--; return; }
		if (++ticks < 40) return;
		ticks = 0;
		double a = FpsMeter.avg(4);
		if (a < c.targetFps * 0.85) { low++; high = 0; } else if (a > c.targetFps * 1.5) { high++; low = 0; } else { low = 0; high = 0; }
		if (low >= 2 && level < 4) set(mc, level + 1); else if (high >= 3 && level > 0) set(mc, level - 1);
	}

	public static void reset(Minecraft mc) { if (level > 0) set(mc, 0); low = high = 0; }
	public static void stopping(Minecraft mc) { if (level > 0) apply(mc.options, 0); if (savedLimit >= 0) mc.options.framerateLimit().set(savedLimit); }

	private static void set(Minecraft mc, int l) {
		Options o = mc.options;
		if (level == 0) { bRender = o.renderDistance().get(); bSim = o.simulationDistance().get(); bEnt = o.entityDistanceScaling().get(); bPart = o.particles().get(); bCloud = o.cloudStatus().get(); bBlend = o.biomeBlendRadius().get(); }
		level = l; apply(o, l); cooldown = 100; low = high = 0;
		if (mc.player != null) mc.player.displayClientMessage(Component.literal("Rzan boost level " + l + "/4"), true);
	}

	private static void apply(Options o, int l) {
		int r = l == 0 ? bRender : Math.max(2, Math.min(bRender, RENDER[l]));
		int s = l == 0 ? bSim : Math.max(5, Math.min(bSim, SIM[l]));
		double e = l == 0 ? bEnt : Math.min(bEnt, ENT[l]);
		ParticleStatus[] ps = ParticleStatus.values();
		ParticleStatus p = l == 0 ? bPart : ps[Math.min(Math.max(bPart.ordinal(), PART[l]), ps.length - 1)];
		CloudStatus cl = l >= 2 ? CloudStatus.OFF : bCloud;
		int bl = l >= 2 ? Math.min(bBlend, 1) : bBlend;
		if (l == 0) { cl = bCloud; bl = bBlend; }
		if (o.renderDistance().get() != r) o.renderDistance().set(r);
		if (o.simulationDistance().get() != s) o.simulationDistance().set(s);
		if (Math.abs(o.entityDistanceScaling().get() - e) > 0.001) o.entityDistanceScaling().set(e);
		if (o.particles().get() != p) o.particles().set(p);
		if (o.cloudStatus().get() != cl) o.cloudStatus().set(cl);
		if (o.biomeBlendRadius().get() != bl) o.biomeBlendRadius().set(bl);
	}
}
