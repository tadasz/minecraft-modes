package lt.musumod.ispanu;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** Zodziu taikiniai, isversti i Minecraft blokus, gyvius ir daiktus. Kuriama, kai jau ikeltos zymos (tags). */
public final class Targets {
	private final Map<Block, Word> mined = new HashMap<>();
	private final Map<Block, Word> seen = new HashMap<>();
	private final Map<EntityType<?>, Word> animals = new HashMap<>();
	private final Map<EntityType<?>, Word> met = new HashMap<>();
	private final Map<EntityType<?>, Word> tamed = new HashMap<>();
	private final Map<EntityType<?>, Word> enemies = new HashMap<>();
	private final Map<Item, Word> held = new HashMap<>();
	private final List<String> problems = new ArrayList<>();

	public Targets(WordList words) {
		for (Word word : words.all()) {
			for (String target : word.targets()) add(word, target);
		}
	}

	public List<String> problems() {
		return problems;
	}

	private void add(Word word, String target) {
		int colon = target.indexOf(':');
		String kind = colon < 0 ? "" : target.substring(0, colon);
		String id = target.substring(colon + 1);
		switch (kind) {
			case "kasti" -> {
				for (Block block : resolve(BuiltInRegistries.BLOCK, id, target)) {
					// Skrynios ir kiti talpinantys blokai niekada nedauginami, net jei kas nors ju irasytu i faila
					if (block.defaultBlockState().hasBlockEntity()) problems.add(target + ": šio bloko dauginti negalima");
					else put(mined, block, word, target);
				}
			}
			case "matyti" -> resolve(BuiltInRegistries.BLOCK, id, target).forEach(b -> put(seen, b, word, target));
			case "gyvunas" -> resolve(BuiltInRegistries.ENTITY_TYPE, id, target).forEach(e -> put(animals, e, word, target));
			case "sutikti" -> resolve(BuiltInRegistries.ENTITY_TYPE, id, target).forEach(e -> put(met, e, word, target));
			case "prijaukintas" -> resolve(BuiltInRegistries.ENTITY_TYPE, id, target).forEach(e -> put(tamed, e, word, target));
			case "priesas" -> resolve(BuiltInRegistries.ENTITY_TYPE, id, target).forEach(e -> put(enemies, e, word, target));
			case "laikyti" -> resolve(BuiltInRegistries.ITEM, id, target).forEach(i -> put(held, i, word, target));
			default -> problems.add(target + ": nežinoma taikinio rūšis");
		}
	}

	private <T> void put(Map<T, Word> map, T key, Word word, String target) {
		Word old = map.putIfAbsent(key, word);
		if (old != null && old != word) problems.add(target + ": jau priklauso žodžiui " + old.spanish());
	}

	private <T> List<T> resolve(Registry<T> registry, String id, String target) {
		List<T> found = new ArrayList<>();
		Identifier key = Identifier.tryParse(id.startsWith("#") ? id.substring(1) : id);
		if (key != null && id.startsWith("#")) {
			for (Holder<T> holder : registry.getTagOrEmpty(TagKey.create(registry.key(), key))) found.add(holder.value());
		} else if (key != null) {
			registry.getOptional(key).ifPresent(found::add);
		}
		if (found.isEmpty()) problems.add(target + ": tokio dalyko Minecraft nėra");
		return found;
	}

	public Word mined(Block block) {
		return mined.get(block);
	}

	public Word block(Block block) {
		Word word = mined.get(block);
		return word != null ? word : seen.get(block);
	}

	public Word enemy(Entity entity) {
		return enemies.get(entity.getType());
	}

	/** Gyvunas arba priesas, kurio grobis dauginamas. */
	public Word looted(Entity entity) {
		Word word = animals.get(entity.getType());
		return word != null ? word : enemies.get(entity.getType());
	}

	public Word entity(Entity entity) {
		if (entity instanceof TamableAnimal pet && pet.isTame() && tamed.containsKey(entity.getType())) return tamed.get(entity.getType());
		Word word = looted(entity);
		return word != null ? word : met.get(entity.getType());
	}

	public Word item(Item item) {
		return held.get(item);
	}
}
