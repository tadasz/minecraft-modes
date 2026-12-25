package lt.musumod.ldk;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.phys.AABB;

/**
 * Gyvenvietes veikejas is ldk_turinys/veikejai.json.
 * Zaidime tai vanilla manekenas (mannequin), kurio isvaizda yra assets/ldk/textures/entity/ID.png.
 */
public final class Veikejas {
	/** Pagal sia zyme (entity tag) atpazistame savo veikejus tarp kitu manekenu. */
	private static final String ZYME = "ldk_veikejas_";
	private static final Map<String, Veikejas> VISI = ikelk();

	/** Lentele salia veikejo. Posukis: 0 - i pietus, 4 - i vakarus, 8 - i siaure, 12 - i rytus. */
	public record Lentele(int x, int z, int posukis, List<String> eilutes) {
	}

	public final String id;
	public final String vardas;
	public final String titulas;
	/** Vieta nuo gyvenvietes centro: x i rytus, z i pietus. */
	public final int x;
	public final int z;
	/** I kur ziuri: 0 - pietus, 90 - vakarus, 180 - siaure, 270 - rytus. */
	public final int kryptis;
	public final boolean prekiauja;
	public final Lentele lentele;

	private Veikejas(Irasas i) {
		id = i.tekstas("id");
		if (!id.matches("[a-z0-9_]+")) throw i.klaida("id gali būti tik mažosios raidės be lietuviškų ženklų, skaičiai ir _");
		vardas = i.tekstas("vardas");
		titulas = i.tekstas("titulas");
		int riba = Gyvenviete.SIENA - 1;
		x = i.skaicius("x", -riba, riba);
		z = i.skaicius("z", -riba, riba);
		kryptis = i.skaicius("kryptis", 0, 359);
		prekiauja = i.yra("prekiauja") && i.taipNe("prekiauja");
		Irasas l = i.vidinis("lentele");
		lentele = new Lentele(l.skaicius("x", -riba, riba), l.skaicius("z", -riba, riba), l.skaicius("posukis", 0, 15), l.tekstai("eilutes"));
		if (lentele.eilutes.size() > 4) throw i.klaida("lentelėje telpa tik 4 eilutės");
	}

	private static Map<String, Veikejas> ikelk() {
		Map<String, Veikejas> visi = new LinkedHashMap<>();
		for (Irasas i : Irasas.sarasas("veikejai.json")) {
			Veikejas v = new Veikejas(i);
			if (visi.put(v.id, v) != null) throw i.klaida("toks id jau yra");
		}
		return visi;
	}

	public static List<Veikejas> visi() {
		return List.copyOf(VISI.values());
	}

	/** Veikejas pagal id arba null. */
	public static Veikejas pagal(String id) {
		return VISI.get(id);
	}

	/** Kuris veikejas yra si esybe; null, jei tai ne musu veikejas. */
	public static Veikejas pagal(Entity entity) {
		if (!(entity instanceof Mannequin)) return null;
		for (Veikejas v : VISI.values()) if (entity.entityTags().contains(ZYME + v.id)) return v;
		return null;
	}

	public BlockPos vieta(BlockPos centras) {
		return centras.offset(x, 1, z);
	}

	public List<Mannequin> arti(ServerLevel level, BlockPos pos, double spindulys) {
		return level.getEntitiesOfClass(Mannequin.class, new AABB(pos).inflate(spindulys), m -> pagal(m) == this);
	}

	/** Manekeno savybiu Java metodai privatus, todel jas nurodome taip pat, kaip komanda /summon - per NBT. */
	public Entity pastatyk(ServerLevel level, BlockPos pos) {
		CompoundTag nbt = new CompoundTag();
		CompoundTag profilis = new CompoundTag();
		profilis.putString("texture", LdkMod.id("entity/" + id).toString());
		nbt.put("profile", profilis);
		nbt.putBoolean("immovable", true);
		nbt.putBoolean("Invulnerable", true);
		nbt.putBoolean("CustomNameVisible", true);
		nbt.store("CustomName", ComponentSerialization.CODEC, Tekstas.t(vardas, ChatFormatting.GOLD));
		nbt.store("description", ComponentSerialization.CODEC, Tekstas.t(titulas));
		ListTag zymes = new ListTag();
		zymes.add(StringTag.valueOf(ZYME + id));
		nbt.put("Tags", zymes);
		Entity entity = EntityType.loadEntityRecursive(EntityTypes.MANNEQUIN, nbt, level, EntitySpawnReason.COMMAND, e -> {
			e.snapTo(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, kryptis, 0);
			e.setYHeadRot(kryptis);
			e.setYBodyRot(kryptis);
			return e;
		});
		if (entity == null || !level.addFreshEntity(entity)) throw new IllegalStateException("Nepavyko pastatyti veikėjo " + id);
		return entity;
	}

	/** Pastato dingusius veikejus. Grazina, kiek pastate, arba -1, jei gyvenviete dar neikelta i atminti. */
	public static int atkurk(ServerLevel level, BlockPos centras) {
		if (!ikelta(level, centras)) return -1;
		int n = 0;
		for (Veikejas v : VISI.values()) {
			if (!v.arti(level, centras, Gyvenviete.SIENA + 8).isEmpty()) continue;
			v.pastatyk(level, v.vieta(centras));
			n++;
		}
		return n;
	}

	/** Pasalina visus gyvenvietes veikejus ir pastato is naujo, kad matytusi pakeistas vardas, vieta ar isvaizda. */
	public static int perstatyk(ServerLevel level, BlockPos centras) {
		if (!ikelta(level, centras)) return -1;
		level.getEntitiesOfClass(Mannequin.class, new AABB(centras).inflate(Gyvenviete.SIENA + 8),
			m -> m.entityTags().stream().anyMatch(t -> t.startsWith(ZYME))).forEach(Entity::discard);
		return atkurk(level, centras);
	}

	/** Esybes ikeliamos veliau uz blokus. Jei nepalauktume, senu veikeju dar nematytume ir pastatytume dvynius. */
	private static boolean ikelta(ServerLevel level, BlockPos centras) {
		int r = Gyvenviete.SIENA + 8;
		for (int x = -r; x <= r; x += 5) {
			for (int z = -r; z <= r; z += 5) {
				BlockPos p = centras.offset(x, 0, z);
				if (!level.isLoaded(p) || !level.areEntitiesLoaded(ChunkPos.containing(p).pack())) return false;
			}
		}
		return true;
	}
}
