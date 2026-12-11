package dev.rzan.client;

import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import java.util.Locale;

public final class Hud {
	private static final int BG = 0xB0070A12, ACCENT = 0xFF3080FF;
	private Hud() { }

	public static String fpsText() { return "FPS " + FpsMeter.fps() + "  |  " + String.format(Locale.ROOT, "%.1f ms", FpsMeter.ms()); }

	public static String moneyText() {
		Config c = Config.get(); c.rollDay();
		return "Today: $" + Money.format(c.moneyToday) + "  (" + c.paymentsToday + " payments)";
	}

	public static int[] size(Font f, String s) { return new int[] { f.width(s) + 10, f.lineHeight + 6 }; }

	public static void box(GuiGraphics g, Font f, String s, int x, int y, int color, boolean outline) {
		int w = f.width(s) + 10, h = f.lineHeight + 6;
		g.fill(x, y, x + w, y + h, BG);
		g.fill(x, y, x + 2, y + h, ACCENT);
		if (outline) {
			g.fill(x - 1, y - 1, x + w + 1, y, ACCENT); g.fill(x - 1, y + h, x + w + 1, y + h + 1, ACCENT);
			g.fill(x - 1, y, x, y + h, ACCENT); g.fill(x + w, y, x + w + 1, y + h, ACCENT);
		}
		g.drawString(f, s, x + 6, y + 3, color, true);
	}
}
