package dev.rzan.client;

import net.minecraft.client.Minecraft;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackRepository;

import java.util.ArrayList;
import java.util.List;

/** Turns the bundled Rzan resource pack on or off and reloads resources. */
public final class PackToggle {
	private PackToggle() { }

	public static void apply(Minecraft mc, boolean on) {
		PackRepository repo = mc.getResourcePackRepository();
		repo.reload();
		String id = null;
		for (Pack p : repo.getAvailablePacks()) {
			if (p.getId().contains("rzan")) { id = p.getId(); break; }
		}
		if (id == null) return;
		List<String> selected = new ArrayList<>(repo.getSelectedIds());
		selected.remove(id);
		if (on) selected.add(id);
		repo.setSelected(selected);
		mc.options.updateResourcePacks(repo);
	}
}
