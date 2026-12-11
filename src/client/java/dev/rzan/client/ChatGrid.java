package dev.rzan.client;

import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.resources.Identifier;

/** Faint blue grid lines behind the chat while the chat box is open. */
public final class ChatGrid {
	private ChatGrid() { }

	public static void register() {
		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(RzanClient.ID, "chat_grid"), (g, dt) -> {
			Minecraft mc = Minecraft.getInstance();
			if (!Config.get().chatGrid || !(mc.screen instanceof ChatScreen)) return;
			double scale = mc.options.chatScale().get();
			int w = (int) ((Math.floor(mc.options.chatWidth().get() * 280 + 40)) * scale);
			int h = (int) ((Math.floor(mc.options.chatHeightFocused().get() * 160 + 20)) * scale);
			int bottom = g.guiHeight() - 40, top = bottom - h, left = 0, right = left + w;
			int cell = Math.max(6, (int) (9 * scale));
			int line = 0x30509CFF;
			g.fill(left, top, right, bottom, 0x60060A14);
			for (int x = left; x <= right; x += cell) g.fill(x, top, x + 1, bottom, line);
			for (int y = bottom; y >= top; y -= cell) g.fill(left, y, right, y + 1, line);
		});
	}
}
