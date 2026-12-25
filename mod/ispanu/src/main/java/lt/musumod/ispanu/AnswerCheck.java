package lt.musumod.ispanu;

import java.text.Normalizer;
import java.util.List;
import java.util.Locale;

/** Atlaidus atsakymo tikrinimas. Nepriklauso nuo Minecraft. */
public final class AnswerCheck {
	public enum Match { EXACT, ACCENT, ENYE, TYPO, CLOSE, WRONG }

	public enum ArticleUse { NONE, RIGHT, WRONG }

	/** @param answer atpazinta forma is saraso: pats zodis arba jo sinonimas */
	public record Result(Match match, ArticleUse article, boolean synonym, String answer) {
		/** CLOSE reiskia "beveik, bandyk dar", todel tai dar ne teisingas atsakymas. */
		public boolean accepted() {
			return match.ordinal() <= Match.TYPO.ordinal();
		}
	}

	private static final List<String> ALL_ARTICLES = List.of("el", "la", "los", "las", "un", "una", "unos", "unas");

	private AnswerCheck() {
	}

	/** Vienodi tarpai ir raides kompozicija; didziosios raides lieka. */
	public static String clean(String text) {
		return Normalizer.normalize(text, Normalizer.Form.NFC).replaceAll("[¡!¿?.,;:\"“”„]", " ").strip().replaceAll("\\s+", " ");
	}

	public static String normalize(String text) {
		return clean(text).toLowerCase(Locale.ROOT);
	}

	public static String stripArticle(String text) {
		int space = text.indexOf(' ');
		return space > 0 && ALL_ARTICLES.contains(text.substring(0, space).toLowerCase(Locale.ROOT)) ? text.substring(space + 1) : text;
	}

	/** Nuima kircius, bet palieka ñ: "árbol" -> "arbol", "araña" -> "araña". */
	public static String fold(String text) {
		String kept = Normalizer.normalize(text, Normalizer.Form.NFC).replace('ñ', '\u0001');
		return Normalizer.normalize(kept, Normalizer.Form.NFD).replaceAll("\\p{M}+", "").replace('\u0001', 'ñ');
	}

	public static Result check(Word word, String input, WordList list) {
		String typed = normalize(input);
		String bare = stripArticle(typed);
		String article = bare.length() == typed.length() ? "" : typed.substring(0, typed.indexOf(' '));

		Match best = Match.WRONG;
		boolean synonym = false;
		String matched = word.spanish();
		for (String answer : word.answers()) {
			Match match = compare(normalize(answer), bare);
			if (match.ordinal() < best.ordinal()) {
				best = match;
				synonym = !answer.equals(word.spanish());
				matched = answer;
			}
		}
		// "pato" nera "gato" su klaida: tikras kitas zodis visada klaidingas
		if (best == Match.TYPO || best == Match.CLOSE) {
			Word other = list.findExact(bare).orElse(null);
			if (other != null && other != word) best = Match.WRONG;
		}
		return new Result(best, articleUse(word, article, synonym), synonym, matched);
	}

	private static Match compare(String answer, String typed) {
		if (typed.isEmpty()) return Match.WRONG;
		if (typed.equals(answer)) return Match.EXACT;
		String a = fold(answer);
		String t = fold(typed);
		if (t.equals(a)) return Match.ACCENT;
		if (t.replace('ñ', 'n').equals(a.replace('ñ', 'n'))) return Match.ENYE;
		if (t.equals(a + "s") || t.equals(a + "es")) return Match.TYPO; // daugiskaita
		int distance = distance(a, t);
		int allowed = a.length() <= 3 ? 0 : a.length() <= 7 ? 1 : 2;
		if (distance <= allowed) return Match.TYPO;
		return distance <= Math.max(1, a.length() / 3) ? Match.CLOSE : Match.WRONG;
	}

	private static ArticleUse articleUse(Word word, String typed, boolean synonym) {
		if (typed.isEmpty() || word.article().isEmpty() || synonym) return ArticleUse.NONE;
		boolean right = switch (typed) {
			case "un" -> word.article().equals("el");
			case "una" -> word.feminine() && !word.article().equals("las");
			case "unos" -> word.article().equals("los");
			case "unas" -> word.article().equals("las");
			default -> typed.equals(word.article());
		};
		return right ? ArticleUse.RIGHT : ArticleUse.WRONG;
	}

	/** Damerau-Levenshtein: praleista, prideta, pakeista arba sukeista raide. */
	static int distance(String a, String b) {
		int[][] d = new int[a.length() + 1][b.length() + 1];
		for (int i = 0; i <= a.length(); i++) d[i][0] = i;
		for (int j = 0; j <= b.length(); j++) d[0][j] = j;
		for (int i = 1; i <= a.length(); i++) {
			for (int j = 1; j <= b.length(); j++) {
				int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
				d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
				if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
					d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
				}
			}
		}
		return d[a.length()][b.length()];
	}
}
