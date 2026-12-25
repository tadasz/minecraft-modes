package lt.musumod.ispanu;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Pasaulio ir mokyklos zodziai. Failu formatas aprasytas paciuose failuose. */
public final class WordList {
	private static final List<String> ARTICLES = List.of("el", "la", "los", "las");

	private final Map<String, Word> byId = new LinkedHashMap<>();
	private final Map<String, Word> byAnswer = new LinkedHashMap<>();
	private final List<String> problems = new ArrayList<>();

	public static WordList parse(String worldText, String schoolText) {
		WordList list = new WordList();
		list.eachLine(worldText, "zodziai.txt", list::parseWorld);
		list.eachLine(schoolText, "mokyklos-zodziai.txt", list::parseSchool);
		return list;
	}

	public Collection<Word> all() {
		return byId.values();
	}

	public Word get(String id) {
		return byId.get(id);
	}

	/** Klaidos eilutese, lietuviskai, suaugusiajam. */
	public List<String> problems() {
		return problems;
	}

	/** Zodis, kurio tikslus (kirciai nesvarbus) atsakymas yra sis tekstas. */
	public Optional<Word> findExact(String input) {
		return Optional.ofNullable(byAnswer.get(AnswerCheck.fold(AnswerCheck.stripArticle(AnswerCheck.normalize(input)))));
	}

	private interface LineParser {
		String parse(String line);
	}

	private void eachLine(String text, String file, LineParser parser) {
		int number = 0;
		for (String raw : text.replace("\uFEFF", "").split("\\R", -1)) {
			number++;
			String line = raw.strip();
			if (line.isEmpty() || line.startsWith("#")) continue;
			String error = parser.parse(line);
			if (error != null) problems.add(file + ", " + number + " eilutė: " + error + " („" + line + "“)");
		}
	}

	private String parseWorld(String line) {
		String[] p = line.split("\\|", -1);
		if (p.length != 5) return "reikia 5 stulpelių, atskirtų |";
		String article = p[0].strip();
		boolean feminine = article.equals("la") || article.equals("las") || article.endsWith("(f)");
		article = article.replace("(f)", "").strip();
		List<String> targets = split(p[4], ",").stream().filter(t -> !t.equals("-")).toList();
		return add(article, feminine, p[1].strip(), p[2].strip(), split(p[3], ","), targets, false);
	}

	private String parseSchool(String line) {
		String[] sides = line.split("\\s*=\\s*|\\s+[-–—]\\s+|\\t+", 2);
		if (sides.length != 2 || sides[0].isBlank() || sides[1].isBlank()) return "reikia rašyti: ispaniškai = lietuviškai";
		List<String> forms = split(sides[0], "/");
		if (forms.isEmpty()) return "nėra ispaniško žodžio";
		String first = AnswerCheck.clean(forms.getFirst());
		String article = ARTICLES.stream().filter(a -> first.toLowerCase().startsWith(a + " ")).findFirst().orElse("");
		String spanish = first.substring(article.isEmpty() ? 0 : article.length() + 1);
		List<String> synonyms = forms.stream().skip(1).map(AnswerCheck::clean).map(AnswerCheck::stripArticle).toList();
		return add(article, article.equals("la") || article.equals("las"), spanish, sides[1].strip(), synonyms, List.of(), true);
	}

	private String add(String article, boolean feminine, String spanish, String lithuanian, List<String> synonyms, List<String> targets, boolean school) {
		if (spanish.isBlank() || lithuanian.isBlank()) return "trūksta žodžio arba vertimo";
		if (!article.isEmpty() && !ARTICLES.contains(article)) return "nežinomas artikelis";
		String id = AnswerCheck.fold(AnswerCheck.normalize(spanish));
		if (id.isEmpty()) return "ispaniškame žodyje nėra raidžių";
		Word clash = byId.get(id);
		if (clash != null) return "toks žodis jau yra: " + clash.full() + " = " + clash.lithuanian();
		Word word = new Word(id, article, feminine, spanish, lithuanian, List.copyOf(synonyms), List.copyOf(targets), school);
		byId.put(id, word);
		byAnswer.put(id, word);
		// Sinonimai gali sutapti (papa – bulvė, papá – tėtis): atsakymas visada lyginamas su klausiamu žodžiu
		for (String s : synonyms) byAnswer.putIfAbsent(AnswerCheck.fold(AnswerCheck.normalize(s)), word);
		return null;
	}

	private static List<String> split(String text, String separator) {
		return Arrays.stream(text.split(separator)).map(String::strip).filter(s -> !s.isEmpty()).toList();
	}
}
