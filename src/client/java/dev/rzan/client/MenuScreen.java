package dev.rzan.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Toggle menu. Each button flips one module and saves. */
public class MenuScreen extends Screen {
	public MenuScreen() { super(Component.literal("Rzan Client")); }

	private Button toggle(int y, String name, java.util.function.Supplier<Boolean> get, java.util.function.Consumer<Boolean> set) {
		Button[] ref = new Button[1];
		ref[0] = Button.builder(label(name, get.get()), b -> { set.accept(!get.get()); Config.save(); b.setMessage(label(name, get.get())); })
			.bounds(width / 2 - 100, y, 200, 20).build();
		return addRenderableWidget(ref[0]);
	}

	private static Component label(String n, boolean on) { return Component.literal(n + ": " + (on ? "§9ON" : "§7OFF")); }

	@Override
	protected void init() {
		Config c = Config.get();
		int y = Math.max(20, height / 2 - 150);
		toggle(y, "Freelook", () -> c.freelook, v -> c.freelook = v);
		toggle(y += 24, "FPS counter", () -> c.fpsCounter, v -> c.fpsCounter = v);
		toggle(y += 24, "Auto FPS boost", () -> c.autoBoost, v -> { c.autoBoost = v; if (!v) Boost.reset(Minecraft.getInstance()); });
		toggle(y += 24, "Unfocused FPS cap", () -> c.unfocusedLimit, v -> c.unfocusedLimit = v);
		toggle(y += 24, "Block overlay", () -> c.blockOverlay, v -> c.blockOverlay = v);
		toggle(y += 24, "Blue sky", () -> c.blueSky, v -> c.blueSky = v);
		toggle(y += 24, "Chat grid", () -> c.chatGrid, v -> c.chatGrid = v);
		toggle(y += 24, "Rzan texture pack", () -> c.texturePack, v -> { c.texturePack = v; PackToggle.apply(Minecraft.getInstance(), v); });
		toggle(y += 24, "Money tracker", () -> c.moneyTracker, v -> c.moneyTracker = v);
		toggle(y += 24, "Money always on screen", () -> c.moneyAlwaysShown, v -> c.moneyAlwaysShown = v);
		addRenderableWidget(Button.builder(Component.literal("Move HUD elements"), b -> minecraft.setScreen(new MoveScreen())).bounds(width / 2 - 100, y += 28, 200, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Reset today's profit"), b -> { c.moneyToday = 0; c.paymentsToday = 0; Config.save(); }).bounds(width / 2 - 100, y += 24, 200, 20).build());
		addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose()).bounds(width / 2 - 100, y += 28, 200, 20).build());
	}

	@Override
	public void render(GuiGraphics g, int mx, int my, float d) {
		super.render(g, mx, my, d);
		g.drawCenteredString(font, "Rzan Client", width / 2, Math.max(6, height / 2 - 170), 0xFF3080FF);
	}

	@Override public void onClose() { Config.save(); super.onClose(); }
}
