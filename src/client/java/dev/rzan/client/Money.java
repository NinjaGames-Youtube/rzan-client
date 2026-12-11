package dev.rzan.client;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class Money {
	private static Pattern pattern; private static String patternSrc = "";
	private Money() { }

	/** Called for every incoming chat/system message. */
	public static void onMessage(String text) {
		Config c = Config.get();
		if (!c.moneyTracker) return;
		try {
			if (pattern == null || !patternSrc.equals(c.moneyRegex)) { pattern = Pattern.compile(c.moneyRegex); patternSrc = c.moneyRegex; }
			Matcher m = pattern.matcher(text);
			if (m.find()) {
				double v = parse(m.group(2));
				if (v > 0) { c.rollDay(); c.moneyToday += v; c.paymentsToday++; Config.save(); }
			}
		} catch (Exception ignored) { }
	}

	public static double parse(String s) {
		s = s.replace(",", "").toLowerCase(Locale.ROOT);
		double mul = 1;
		if (s.endsWith("k")) { mul = 1e3; s = s.substring(0, s.length() - 1); }
		else if (s.endsWith("m")) { mul = 1e6; s = s.substring(0, s.length() - 1); }
		else if (s.endsWith("b")) { mul = 1e9; s = s.substring(0, s.length() - 1); }
		return Double.parseDouble(s) * mul;
	}

	public static String format(double v) {
		if (v >= 1e9) return String.format(Locale.ROOT, "%.2fB", v / 1e9);
		if (v >= 1e6) return String.format(Locale.ROOT, "%.2fM", v / 1e6);
		if (v >= 1e3) return String.format(Locale.ROOT, "%.1fK", v / 1e3);
		return String.format(Locale.ROOT, "%.0f", v);
	}
}
