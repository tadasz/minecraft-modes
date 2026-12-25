package lt.musumod.raides;

import java.util.ArrayList;
import java.util.List;

/** Sukimosi grafikas: kuriuo tiku kuri raidė matoma. Greitis lėtėja, paskutinė raidė – iškritusi. */
public final class Wheel {
	private final List<Integer> stepTicks = new ArrayList<>();
	private final char target;

	public Wheel(char target, int spinTicks) {
		this.target = target;
		int tick = 0;
		while (tick < spinTicks) {
			this.stepTicks.add(tick);
			// Kuo arčiau pabaigos, tuo ilgiau rodoma viena raidė: iš pradžių 1 tiką, gale apie 1 + LETEJIMAS.
			double progress = (double)tick / spinTicks;
			tick += 1 + (int)(Nustatymai.LETEJIMAS * progress * progress);
		}

		this.stepTicks.add(spinTicks);
	}

	/** Raidė, kuri šiuo tiku pasirodo, arba 0, jei šiuo tiku niekas nesikeičia. */
	public char letterAt(int tick) {
		int step = this.stepTicks.indexOf(tick);
		return step < 0 ? 0 : offset(this.target, step - (this.stepTicks.size() - 1));
	}

	/** Raidė per „by“ vietų toliau; po Z vėl eina A. */
	public static char offset(char letter, int by) {
		return (char)('A' + Math.floorMod(letter - 'A' + by, 26));
	}
}
