package dev.rzan.client;

public final class FpsMeter {
	private static final int[] HIST = new int[12];
	private static long start = System.nanoTime(), lastSample = 0;
	private static int frames = 0, fps = 0, pos = 0, count = 0;
	private static double ms = 0;
	private FpsMeter() { }

	public static void frame() {
		long now = System.nanoTime();
		frames++;
		long el = now - start;
		if (el >= 500_000_000L) {
			fps = (int) Math.round(frames * 1e9 / el);
			ms = el / 1e6 / frames;
			HIST[pos] = fps; pos = (pos + 1) % HIST.length; if (count < HIST.length) count++;
			frames = 0; start = now; lastSample = now;
		}
	}
	public static int fps() { return fps; }
	public static double ms() { return ms; }
	public static boolean fresh() { return lastSample != 0 && System.nanoTime() - lastSample < 1_500_000_000L; }
	public static double avg(int n) {
		int c = Math.min(n, count); if (c == 0) return 0;
		double s = 0; for (int i = 1; i <= c; i++) s += HIST[(pos - i + HIST.length * 2) % HIST.length];
		return s / c;
	}
}
