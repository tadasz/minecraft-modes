package lt.musumod.ispanu;

import java.util.ArrayList;
import java.util.List;

/**
 * Vienas mokomas zodis.
 *
 * @param article  el, la, los, las arba tuscia (pvz., "hola")
 * @param feminine moteriskoji gimine; svarbu zodziams kaip "el agua"
 * @param targets  Minecraft taikiniai, pvz., "kasti:#logs"; mokyklos zodziai ju neturi
 */
public record Word(String id, String article, boolean feminine, String spanish, String lithuanian,
		List<String> synonyms, List<String> targets, boolean school) {

	/** Taisyklinga forma su artikeliu: "el árbol". */
	public String full() {
		return article.isEmpty() ? spanish : article + " " + spanish;
	}

	public List<String> answers() {
		List<String> all = new ArrayList<>();
		all.add(spanish);
		all.addAll(synonyms);
		return all;
	}

	/** Ar uz zodi galima gauti daugiau grobio arba stipresni ginkla. */
	public boolean hasPower() {
		return targets.stream().anyMatch(t -> t.startsWith("kasti:") || t.startsWith("gyvunas:") || t.startsWith("priesas:"));
	}

	/** Pirma raide, likusios pasleptos: "el á _ _ _ _". */
	public String masked() {
		StringBuilder out = new StringBuilder();
		boolean first = true;
		for (char c : spanish.toCharArray()) {
			if (c == ' ') {
				out.append("  ");
				first = true;
			} else if (first) {
				out.append(c);
				first = false;
			} else {
				out.append(" _");
			}
		}
		return article.isEmpty() ? out.toString() : article + " " + out;
	}
}
