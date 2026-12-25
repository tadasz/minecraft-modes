# Raidžių ratas: kaip pačiam keisti

Pirmiausia pasiruošk pagal [bendrą vadovą](README.md): ten parašyta, kaip atsidaryti projektą.
Čia – tik apie Raidžių rato režimą. Lengviausi pakeitimai daromi viename faile.

## Kaip veikia režimas

1. **Laukimas.** Žaidėjai ieško deimantų. Laimi tas, kas pirmas surenka 15.
2. **Ratas.** Kas 3 minutes ekrane sukasi raidės ir sustoja ties viena.
3. **Atskaita.** Žaidėjai turi 10 sekundžių atsistoti ant bloko, kurio angliškas pavadinimas prasideda ta raide.
4. **Blokai dingsta.** Kiekvieno žaidėjo *chunke* lieka tik tinkami blokai, skrynios ir kitos talpyklos.
5. **Viskas grįžta** po 20 sekundžių. Nukritę žaidėjai iškeliami į paviršių.

Žodynėlis:

- **Chunkas** – pasaulio stulpelis: 16 × 16 blokų pločio, nuo pačios apačios iki viršaus. Jo ribas parodo F3+G.
- **Tikas** – vienas serverio žingsnis. Per sekundę jų būna 20.
- **Mixin** – mažas mūsų kodo gabaliukas, įterptas į paties Minecraft kodą.

Visos taisyklės: [docs/modes/raides.md](../modes/raides.md).

## Kur kas yra

Aplankas `mod/raides/src/main/java/lt/musumod/raides/`:

| Failas | Už ką atsako | Sunkumas |
|---|---|---|
| **`Nustatymai`** | Laikai, tikslas, raidės, spalvos, garsai, tekstai. **Pradėk čia** | lengva |
| `LetterRule` | Kuris blokas lieka iškritus raidei | lengva |
| `Wheel` | Kaip ratas sukasi ir lėtėja | lengva |
| `Game` | Raundo eiga, deimantų skaičiavimas, pergalė, užrašai | vidutinė |
| `RaidesCommand` | Komandos `/raides ...` | vidutinė |
| `Config` | Nustatymai, pakeisti komanda `/raides set` | vidutinė |
| `SurfaceLift` | Kur iškelti nukritusį žaidėją | vidutinė |
| `RaidesMod` | Pradžia: viską prijungia prie serverio | vidutinė |
| `VanishEngine` | Blokų dingimas, kopija diske, atkūrimas | sunku |
| `ChunkSnapshot` | Kas įrašoma į chunko kopiją | sunku |
| `BulkEdit` | Greitas daugybės blokų keitimas | sunku |
| `HarvestedBlocks` | Atsimena jau iškastus blokus, kad deimantų niekas nepadvigubintų | sunku |
| `mixin/` | Smėlis nekrenta, vanduo neišbėga iš chunko ir pan. | sunku |

Testai: `mod/raides/src/gametest/java/lt/musumod/raides/test/RaidesGameTest.java`.

Sunkius failus skaityk drąsiai, bet keisk atsargiai: klaida gali sugadinti pasaulį. Bandyk tik bandomajame pasaulyje.

## Išbandyk: 6 pakeitimai

Daryk po vieną ir po kiekvieno paleisk testus (žr. [žemiau](#kaip-išbandyti)). 1–5 pakeitimai yra faile `Nustatymai.java`: surask eilutę, kuri prasideda taip pat, ir pakeisk tai, kas po `=`.

### 1. Trumpesnis žaidimas

```java
public static final int KAS_KIEK_RATAS = 60;
public static final int TIKSLAS = 5;
```

Dabar ratas sukasi kas minutę, o laimėti užtenka 5 deimantų.

Pabandyti galima ir nekeičiant kodo, tiesiai žaidime: `/raides set period 60` ir `/raides set diamonds 5`.

### 2. Kitos spalvos ir garsai

```java
public static final ChatFormatting SPALVA_SUKANTIS = ChatFormatting.LIGHT_PURPLE;
public static final Holder<SoundEvent> GARSAS_DINGO = garsas(SoundEvents.ENDERMAN_TELEPORT);
```

Parašyk `ChatFormatting.` arba `SoundEvents.` ir IntelliJ pati parodys visą sąrašą.
Jei prie garso matai klaidą apie `Holder`, pridėk arba nuimk `garsas(...)`.

### 3. Savi tekstai

```java
public static final String TEKSTAS_DINGO = "Bėk! Liko %s s";
```

`%s` palik: į tą vietą kodas įrašo skaičių, raidę arba vardą.

### 4. Išimk sunkias raides

Raide X beveik joks blokas neprasideda, todėl per X raundą krenta visi. Jei per žiauru, ištrink ją:

```java
public static final String RAIDES = "ABCDEFGHIJKLMNOPQRSTUVWYZ";
```

Jei raidę parašysi du kartus, ji iškris dvigubai dažniau.

### 5. Rink ne deimantus

Trys eilutės turi sutapti – daiktas, jo blokas ir žodis tekstuose:

```java
public static final Item RENKAMAS_DAIKTAS = Items.EMERALD;
public static final Item RENKAMAS_BLOKAS = Items.EMERALD_BLOCK;
public static final String KO = "smaragdų";
```

### 6. Sunkesnis: bedrock niekada nedingsta

Dabar galima iškristi pro pasaulio apačią. Kad to nebūtų, faile `LetterRule.java` pakeisk metodą `matches`:

```java
public static boolean matches(Block block, char letter) {
	return block == Blocks.BEDROCK || letterOf(block) == letter;
}
```

Viršuje, prie kitų `import`, pridėk:

```java
import net.minecraft.world.level.block.Blocks;
```

Paleisk testus. **Vienas nepraeis**: `removes_by_letter_including_bedrock`. Taip ir turi būti: jis saugo seną taisyklę, o tu ją pakeitei. Testų faile surask metodą `removesByLetterIncludingBedrock`, o jame šią eilutę:

```java
arena.expect(3, -64, 3, Blocks.AIR);
```

`Blocks.AIR` pakeisk į `Blocks.BEDROCK` ir paleisk dar kartą. Taisyklę pataisyk ir `docs/modes/raides.md`.

## Kaip išbandyti

Viską leisk iš aplanko `mod` (IntelliJ apačioje: **Terminal**). Windows vietoj `./gradlew` rašyk `.\gradlew.bat`.

**1. Testai.** Trunka apie minutę, pirmą kartą ilgiau:

```bash
./gradlew :raides:build
```

**2. Žaidime:**

```bash
./gradlew :raides:runClient
```

Susikurk naują pasaulį su įjungtomis komandomis (**Allow Commands: ON**) ir rašyk:

| Komanda | Kam |
|---|---|
| `/raides raide G` | Iškart suka ratą, iškrinta G. Laukti 3 minučių nereikia |
| `/raides start` | Tikras žaidimas su deimantų skaičiavimu |
| `/raides status` | Kas dabar vyksta |
| `/raides stop` | Sustabdo ir iškart sugrąžina blokus |

Gera pirma raidė – G: ant žolės (Grass Block) stovėti saugu.
Bloko pavadinimą sužinosi inventoriuje užvedęs pelę ant daikto, kai žaidimo kalba yra anglų.

**3. Tikras serveris** – pagal [bendrą vadovą](README.md#kaip-išbandyti-žaidime), režimo vardas `raides`.

### Kaip parašyti savo testą

Testas pasistato mažą vietą, ką nors padaro ir patikrina. Įterpk šį į `RaidesGameTest.java`, pavyzdžiui, prieš `@GameTest`, esantį virš `diamondsAreCountedInInventory`:

```java
@GameTest
public void goldStaysOnG(GameTestHelper helper) throws IOException {
	Arena arena = new Arena(helper, 30);
	arena.set(3, 0, 3, Blocks.GOLD_ORE);
	arena.vanish('G');
	arena.expect(3, 0, 3, Blocks.GOLD_ORE);
	arena.restore();
	helper.succeed();
}
```

Skaičius `30` – testo vieta. Kiekvienam testui duok vis kitą, kad jie vienas kitam netrukdytų.

## Dažnos problemos

| Kas nutiko | Kodėl ir ką daryti |
|---|---|
| Pakeičiau laiką `Nustatymai.java`, o žaidime senas | Komanda `/raides set` yra stipresnė už kodą. Parašyk `/raides set pradiniai`. Tikrame serveryje dar reikia iš naujo įdėti modą ir paleisti serverį |
| Įrašiau `KAS_KIEK_RATAS = 10`, bet ratas sukasi rečiau | Raundas turi tilpti tarp ratų: sukimasis + atskaita + laikas be blokų + 1 s. Sutrumpink ir juos |
| Tarp komandų nėra `/raides start` | Reikia operatoriaus teisių: serverio konsolėje `op Vardas`. Savo pasaulyje – įjungtų komandų |
| „Raundas jau vyksta“ | Palauk, kol blokai grįš, arba `/raides stop` |
| Surinkau 15 deimantų, bet nelaimėjau | Neskaičiuojami: kūrybos režimas, deimantai skrynioje, rūdos blokai ir deimantai, kuriuos turėjai prieš `/raides start` |
| Rūda nieko nedavė | Ją kažkas jau iškasė, kol blokų nebuvo. Atkurta rūda yra tuščia, kad niekas nelaimėtų kasdamas tą pačią |
| Geležies blokas dingo iškritus I | Jo pavadinimas – „Block of Iron“, taigi B |
| Serveris nulūžo, kol blokų nebuvo | Paleisk iš naujo: blokai atsistatys patys. Loge bus „Po nuluzimo atkurta“ |
| `required tests failed` | Šalia parašyta, kuris testas nepraėjo ir ko jis tikėjosi. Jei taisyklę pakeitei tyčia, pataisyk ir testą |

Kitos klaidos – [bendrame vadove](README.md#jei-neveikia).

## Idėjos toliau

- Pranešti visiems, kai kas nors surenka pusę deimantų (`Game.checkDiamonds`).
- Parodyti, ant kokio bloko dabar stovi žaidėjas (`Game.tickCountdown`).
- Kartais išsukti dvi raides iš karto (`Game.spin` ir `LetterRule.matches`).
