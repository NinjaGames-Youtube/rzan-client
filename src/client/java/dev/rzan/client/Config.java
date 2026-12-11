package dev.rzan.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;

public class Config {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
	private static Config inst;

	public boolean freelook = true;
	public boolean fpsCounter = true;
	public int fpsX = 4, fpsY = 4;
	public boolean autoBoost = false;
	public int targetFps = 90;
	public boolean unfocusedLimit = true;
	public boolean blockOverlay = true;
	public boolean blueSky = true;
	public boolean chatGrid = true;
	public boolean texturePack = false;
	public boolean moneyTracker = true;
	public boolean moneyAlwaysShown = false;
	public int moneyX = 4, moneyY = 24;
	public String moneyRegex = "(?i)(\\w+) (?:has )?(?:paid|sent) you \\$([\\d,.]+[kmb]?)";
	public String moneyDay = "";
	public double moneyToday = 0;
	public int paymentsToday = 0;

	private static Path path() { return FabricLoader.getInstance().getConfigDir().resolve("rzanclient.json"); }

	public static Config get() {
		if (inst == null) {
			try { if (Files.exists(path())) inst = GSON.fromJson(Files.readString(path()), Config.class); } catch (Exception ignored) { }
			if (inst == null) inst = new Config();
		}
		return inst;
	}

	public static void save() {
		try { Files.writeString(path(), GSON.toJson(get())); } catch (Exception ignored) { }
	}

	/** Resets the daily total when the date changes. */
	public void rollDay() {
		String today = LocalDate.now().toString();
		if (!today.equals(moneyDay)) { moneyDay = today; moneyToday = 0; paymentsToday = 0; }
	}
}
