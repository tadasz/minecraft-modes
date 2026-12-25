package lt.musumod.ispanu;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.LongSupplier;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.world.entity.Mob;

/** Laikina vieno zaidejo busena. Islaikoma po mirties ir persijungimo, bet ne po serverio perkrovimo. */
public final class Session {
	/** Rodoma uzuomina arba klausimas. */
	public static final class Prompt {
		public final Word word;
		public final boolean question;
		public long expires;
		/** Atsakymas jau parodytas, todel teisingas irasas bus tik perrasymas. */
		public boolean revealed;

		Prompt(Word word, boolean question) {
			this.word = word;
			this.question = question;
		}
	}

	public static final class Bonus {
		public final int multiplier;
		public final long ends;
		final ServerBossEvent bar;

		Bonus(int multiplier, long ends, ServerBossEvent bar) {
			this.multiplier = multiplier;
			this.ends = ends;
			this.bar = bar;
		}
	}

	record Frozen(Mob mob, long until) {
	}

	public final UUID player;
	public final Learner learner;
	/** Testai gali pakeisti laikrodi vienam zaidejui. */
	public LongSupplier clock = System::currentTimeMillis;

	public final Map<String, Prompt> prompts = new LinkedHashMap<>();
	public final Map<String, Bonus> bonuses = new LinkedHashMap<>();
	Prompt shown;
	Word lookedAt;
	int lookTicks;
	Frozen frozen;
	long nextFreeze;
	long nextQuestion;
	long lastHurt;
	int ignoredQuestions;

	Session(UUID player, Learner learner) {
		this.player = player;
		this.learner = learner;
	}

	public long now() {
		return clock.getAsLong();
	}

	public boolean isFrozen(Mob mob) {
		return frozen != null && frozen.mob() == mob;
	}
}
