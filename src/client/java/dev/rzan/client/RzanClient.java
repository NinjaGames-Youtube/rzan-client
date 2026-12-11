package dev.rzan.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class RzanClient implements ClientModInitializer {
	public static final String ID = "rzanclient";
	private static KeyMapping menuKey, freelookKey, moneyKey, moveKey;
	private static long moneyShownUntil = 0;

	@Override
	public void onInitializeClient() {
		KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
		menuKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.rzanclient.menu", InputConstants.Type.KEYSYM, InputConstants.KEY_RSHIFT, cat));
		freelookKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.rzanclient.freelook", InputConstants.Type.KEYSYM, InputConstants.KEY_LALT, cat));
		moneyKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.rzanclient.money", InputConstants.Type.KEYSYM, InputConstants.KEY_J, cat));
		moveKey = KeyBindingHelper.registerKeyBinding(new KeyMapping("key.rzanclient.move", InputConstants.Type.KEYSYM, InputConstants.KEY_UNKNOWN, cat));

		HudElementRegistry.attachElementBefore(VanillaHudElements.CHAT, Identifier.fromNamespaceAndPath(ID, "hud"), (g, dt) -> {
			Minecraft mc = Minecraft.getInstance();
			FpsMeter.frame();
			if (mc.screen instanceof MoveScreen) return;
			Config c = Config.get();
			if (c.fpsCounter) Hud.box(g, mc.font, Hud.fpsText(), c.fpsX, c.fpsY, FpsMeter.fps() >= c.targetFps ? 0xFF8CC8FF : (FpsMeter.fps() >= 60 ? 0xFFFFFFFF : 0xFFFF6B6B), false);
			if (c.moneyTracker && (c.moneyAlwaysShown || System.currentTimeMillis() < moneyShownUntil))
				Hud.box(g, mc.font, Hud.moneyText(), c.moneyX, c.moneyY, 0xFFFFFFFF, false);
		});

		BlockOverlay.register();
		ChatGrid.register();
		net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(ID).ifPresent(mc -> net.fabricmc.fabric.api.resource.v1.ResourceLoader.registerBuiltinPack(
			Identifier.fromNamespaceAndPath(ID, "rzan"), mc, net.minecraft.network.chat.Component.literal("Rzan Client"), net.fabricmc.fabric.api.resource.v1.pack.PackActivationType.NORMAL));

		ClientReceiveMessageEvents.GAME.register((msg, overlay) -> { if (!overlay) Money.onMessage(msg.getString()); });

		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			while (menuKey.consumeClick()) mc.setScreen(new MenuScreen());
			while (moveKey.consumeClick()) mc.setScreen(new MoveScreen());
			while (moneyKey.consumeClick()) moneyShownUntil = System.currentTimeMillis() + 6000;
			Freelook.update(mc, freelookKey.isDown());
			Boost.tick(mc);
		});
		ClientLifecycleEvents.CLIENT_STOPPING.register(Boost::stopping);
	}
}
