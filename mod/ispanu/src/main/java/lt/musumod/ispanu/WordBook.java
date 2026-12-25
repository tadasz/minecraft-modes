package lt.musumod.ispanu;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.dialog.ActionButton;
import net.minecraft.server.dialog.CommonButtonData;
import net.minecraft.server.dialog.CommonDialogData;
import net.minecraft.server.dialog.Dialog;
import net.minecraft.server.dialog.DialogAction;
import net.minecraft.server.dialog.MultiActionDialog;
import net.minecraft.server.dialog.action.StaticAction;
import net.minecraft.server.dialog.body.PlainMessage;

/** Zodziu knyga (dialogo langas) ir trumpa ataskaita suaugusiajam. */
public final class WordBook {
	public enum Page {
		SUVESTINE("suvestine", "Suvestinė"), KARTOTI("kartoti", "Kartoti dabar"), MOKU("moku", "Moku"),
		MOKAUSI("mokausi", "Mokausi"), SUNKUS("sunkus", "Sunkūs");

		public final String command;
		final String title;

		Page(String command, String title) {
			this.command = command;
			this.title = title;
		}
	}

	public record Summary(int total, int met, int learned, int due, int difficult) {
	}

	private WordBook() {
	}

	public static Summary summary(Learner learner, WordList words, long now) {
		return new Summary(words.all().size(),
				(int) words.all().stream().filter(w -> learner.progress(w).stage > 0).count(),
				(int) words.all().stream().filter(learner::learned).count(),
				(int) words.all().stream().filter(w -> learner.status(w, now) == Learner.Status.DUE).count(),
				(int) words.all().stream().filter(learner::difficult).count());
	}

	public static List<Word> words(Page page, Learner learner, WordList words, long now) {
		return words.all().stream().filter(w -> switch (page) {
			case SUVESTINE -> false;
			case KARTOTI -> learner.status(w, now) == Learner.Status.DUE;
			case MOKU -> learner.learned(w);
			case MOKAUSI -> learner.progress(w).stage > 0 && !learner.learned(w);
			case SUNKUS -> learner.difficult(w);
		}).sorted(Comparator.comparing(Word::lithuanian)).toList();
	}

	public static Component body(Page page, Learner learner, WordList words, long now) {
		if (page == Page.SUVESTINE) {
			Summary s = summary(learner, words, now);
			return Component.literal("Moku: " + s.learned() + "\nMokausi: " + (s.met() - s.learned()) + "\nKartoti dabar: " + s.due()
					+ "\nSunkūs: " + s.difficult() + "\nDar nematyti: " + (s.total() - s.met()));
		}
		List<Word> list = words(page, learner, words, now);
		if (list.isEmpty()) return Component.literal("Čia dar tuščia.").withStyle(ChatFormatting.GRAY);
		MutableComponent out = Component.empty();
		for (Word word : list) {
			if (!out.getSiblings().isEmpty()) out.append("\n");
			out.append(Component.literal(word.lithuanian()));
			// Kartotinu zodziu atsakymo nerodome, kad knyga netaptu nusirasinejimo lapeliu
			if (learner.status(word, now) != Learner.Status.DUE) out.append(" = ").append(Texts.spanish(word));
			else if (page != Page.KARTOTI) out.append(Component.literal(" – laikas kartoti").withStyle(ChatFormatting.YELLOW));
		}
		return out;
	}

	public static Dialog dialog(Page page, Learner learner, WordList words, long now) {
		List<ActionButton> buttons = new ArrayList<>();
		for (Page other : Page.values()) {
			if (other != page) buttons.add(button(other.title, "zodziai " + other.command));
		}
		buttons.add(button("Paklausk manęs", "klausk"));
		CommonDialogData common = new CommonDialogData(Component.literal("Žodžių knyga: " + page.title), Optional.empty(), true, false,
				DialogAction.CLOSE, List.of(new PlainMessage(body(page, learner, words, now), 300)), List.of());
		return new MultiActionDialog(common, buttons, Optional.of(new ActionButton(new CommonButtonData(Component.literal("Uždaryti"), 200), Optional.empty())), 2);
	}

	static Holder<Dialog> holder(Dialog dialog) {
		return Holder.direct(dialog);
	}

	private static ActionButton button(String label, String command) {
		return new ActionButton(new CommonButtonData(Component.literal(label), 150), Optional.of(new StaticAction(new ClickEvent.RunCommand(command))));
	}

	/** Kelios eilutes tevams ar mokytojui. */
	public static List<String> report(Learner learner, WordList words, long now) {
		Summary s = summary(learner, words, now);
		List<String> lines = new ArrayList<>();
		lines.add((learner.name.isEmpty() ? "Žaidėjas" : learner.name) + ": moka " + s.learned() + " iš " + s.total() + " žodžių, dar mokosi "
				+ (s.met() - s.learned()) + ", laikas kartoti " + s.due() + ".");
		int right = words.all().stream().mapToInt(w -> learner.progress(w).correct).sum();
		int lapses = words.all().stream().mapToInt(w -> learner.progress(w).lapses).sum();
		lines.add("  Teisingų atsakymų: " + right + ", kartų, kai žodžio neprisiminė: " + lapses + ".");
		List<Word> hard = words(Page.SUNKUS, learner, words, now);
		if (!hard.isEmpty()) lines.add("  Sunkiausi: " + String.join(", ", hard.stream().limit(10).map(w -> w.full() + " (" + w.lithuanian() + ")").toList()));
		return lines;
	}
}
