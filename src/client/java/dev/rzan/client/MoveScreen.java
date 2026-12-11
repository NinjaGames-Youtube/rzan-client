package dev.rzan.client;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/** Hold left mouse on the FPS or money box and drag it. */
public class MoveScreen extends Screen {
	private int dragging = 0, gx, gy; // 0 none, 1 fps, 2 money
	public MoveScreen() { super(Component.literal("Move HUD")); }

	@Override
	protected void init() {
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 50, height - 40, 100, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float d) {
		super.render(g, mx, my, d);
		Config c = Config.get();
		String fs = Hud.fpsText(), ms = Hud.moneyText();
		int[] fz = Hud.size(font, fs), mz = Hud.size(font, ms);
		if (minecraft.mouseHandler.isLeftPressed()) {
			if (dragging == 0) {
				if (mx >= c.fpsX && mx <= c.fpsX + fz[0] && my >= c.fpsY && my <= c.fpsY + fz[1]) { dragging = 1; gx = mx - c.fpsX; gy = my - c.fpsY; }
				else if (mx >= c.moneyX && mx <= c.moneyX + mz[0] && my >= c.moneyY && my <= c.moneyY + mz[1]) { dragging = 2; gx = mx - c.moneyX; gy = my - c.moneyY; }
			}
			if (dragging == 1) { c.fpsX = Mth.clamp(mx - gx, 0, width - fz[0]); c.fpsY = Mth.clamp(my - gy, 0, height - fz[1]); }
			if (dragging == 2) { c.moneyX = Mth.clamp(mx - gx, 0, width - mz[0]); c.moneyY = Mth.clamp(my - gy, 0, height - mz[1]); }
		} else dragging = 0;
		Hud.box(g, font, fs, c.fpsX, c.fpsY, 0xFF8CC8FF, true);
		Hud.box(g, font, ms, c.moneyX, c.moneyY, 0xFFFFFFFF, true);
		String hint = "Drag the boxes, then press Done.";
		g.drawString(font, hint, (width - font.width(hint)) / 2, 20, 0xFFFFFFFF, true);
	}

	@Override public boolean isPauseScreen() { return false; }
	@Override public void onClose() { Config.save(); super.onClose(); }
}
