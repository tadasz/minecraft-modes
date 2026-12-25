# Juros parko vadovas pradedančiajam

Šis vadovas skirtas tam, kas nori pats ką nors pakeisti ar pataisyti, net jei dar nėra programavęs. Žaidimo taisyklės surašytos [docs/modes/jura.md](../modes/jura.md).

## 1. Kaip tai veikia

**Modas** yra Minecraft papildymas, parašytas Java kalba. Mūsų modas veikia dviejose vietose:

- **Serveris** sprendžia, kas vyksta: kur dinozauras eina, ką puola, kiek žaidėjas išgyveno.
- **Klientas** (žaidėjo Minecraft) tik parodo: modelį, spalvas, animaciją, garsą.

Todėl tas pats `jura-0.1.0.jar` turi būti ir serveryje, ir pas abu žaidėjus. Pakeitei modą – failą keisk visur.

Viena medžioklė kode atrodo taip:

1. `HuntDirector` kas tiką (20 kartų per sekundę) prideda žaidėjui išgyvento laiko.
2. Atėjus laikui jis parenka bangą ir už 28–44 blokų sukuria dinozaurus.
3. Dinozauras alkanas (`Dinosaur.isDangerous()`), todėl renkasi auką.
4. Žaidėjui mirus `SurvivalData` užrašo rekordą.

## 2. Kuris failas ką daro

Java kodas yra `mod/jura/src/main/java/lt/musumod/jura/`:

| Failas | Ką daro |
|---|---|
| **`JuraSettings.java`** | **Visi lengvai keičiami skaičiai. Pradėk čia** |
| `JuraContent.java` | Užregistruoja blokus, daiktus, dinozaurus, garsus |
| `entity/Dinosaur.java` | Bendra visiems: alkis, šėrimas, būsena, animacijos |
| `entity/Tyrannosaurus.java`, `Velociraptor.java`, `Triceratops.java` | Kuo kiekviena rūšis ypatinga |
| `entity/EatDroppedFoodGoal.java` | Eina prie numesto maisto ir jį suėda |
| `entity/Enclosure.java` | Patikrina, ar vieta aptverta |
| `game/HuntDirector.java` | Bangos, laikas, kas stovi nejudėdamas |
| `game/SurvivalData.java` | Išsaugo laiką ir rekordus |
| `game/ParkStation.java` | Pastato stotį ir parašo dienoraštį |
| `game/JuraCommand.java` | Komandos `/jura ...` |
| `block/` | DNR analizatorius ir inkubatorius |

Kitur `mod/jura/`:

| Vieta | Kas ten |
|---|---|
| `src/client/` | Tik žaidėjui: kaip piešiamas dinozauras. Serveris šito neturi |
| `src/main/resources/assets/jura/lang/` | Tekstai. Keisk **abu** failus: `lt_lt.json` ir `en_us.json` |
| `src/main/resources/assets/jura/geckolib/` | Modeliai (`models`) ir animacijos (`animations`) |
| `src/main/resources/assets/jura/textures/`, `sounds/` | Paveikslėliai ir garsai |
| `src/main/resources/data/jura/` | Receptai (`recipe`), grobis (`loot_table`), pasiekimai (`advancement`), kas ką ėda ir kas ką laužia (`tags`), klodai pasaulyje (`worldgen`) |
| `assets-src/generate_assets.py` | Programa, kuri nupiešė modelius ir tekstūras |
| `src/gametest/` | Automatiniai testai |

## 3. Ko reikia

- Teksto redaktoriaus. Patogiausi: [IntelliJ IDEA Community](https://www.jetbrains.com/idea/download/) arba [VS Code](https://code.visualstudio.com/).
- [Git](https://git-scm.com/) projektui atsisiųsti ir pakeitimams išsaugoti.
- **Mac su Apple procesoriumi:** Java nereikia, ją pirmą kartą atsiunčia `scripts/deploy.sh`.
- **Windows, Linux ar senesnis Mac:** mūsų `scripts/` pritaikyti tik naujam Mac. Įsidiek [Java 25 (Temurin)](https://adoptium.net/), atsidaryk aplanką `mod` ir vietoj `scripts/gradle.sh` rašyk `gradlew.bat` (Windows) arba `./gradlew` (Linux, Mac). Pavyzdys: `gradlew.bat :jura:build`. Šio kelio dar nebandėme.

Prieš keisdamas pasidaryk savo šaką, kad visada galėtum grįžti:

```bash
git switch -c mano-bandymas
```

Kas pakeista, rodo `git diff`. Vieno failo pakeitimus **negrįžtamai** atšaukia `git restore <failas>`.

## 4. Kaip išbandyti

Kiekvieną kartą tas pats ratas:

1. Pakeisk failą ir išsaugok.
2. Sukompiliuok, patikrink testais ir įdėk į serverį:

```bash
scripts/deploy.sh jura
```

3. Jei pabaigoje matai `BUILD SUCCESSFUL`, paleisk serverį (`stop` jo konsolėje sustabdo):

```bash
scripts/start.sh jura
```

4. Jei keitei išvaizdą, tekstą, dinozaurą ar bloką, nukopijuok naują `servers/jura/mods/jura-0.1.0.jar` į savo Minecraft aplanką `mods` ir paleisk Minecraft iš naujo.

Žaidime administratoriui padeda:

- `/summon jura:tyrannosaurus` – iškviečia. Kiti: `jura:velociraptor`, `jura:triceratops`.
- `/summon jura:velociraptor ~ ~ ~ {Raised:1b,Food:100}` – sotus augintinis.
- `/jura banga raptoriai` – iškart siunčia bangą. Kitos: `banda`, `tiranozauras`.
- `/time set midnight`, `/gamemode creative` ir `/gamemode survival`.

Tik testai, be serverio:

```bash
scripts/gradle.sh :jura:runGameTest
```

Modelių nuotraukos be savo Minecraft: ši komanda trumpam atidaro žaidimo langą, o paveikslėliai atsiranda `mod/jura/build/run/clientCheck/screenshots`.

```bash
scripts/gradle.sh :jura:runClientCheck -x downloadAssets
```

## 5. Šeši maži pakeitimai pradžiai

Daryk po vieną ir po kiekvieno išbandyk.

### 1. Stipresnis tiranozauras

`JuraSettings.java`:

```java
public static final double REX_HEALTH = 140.0;
```

Vietoj `140.0` įrašyk `200.0`. Pasikeis tik **naujai** atsiradę tiranozaurai: senieji gyvybes jau turi išsaugotas.

### 2. Lėtesni raptoriai

Ten pat `RAPTOR_SPEED = 0.33` pakeisk į `0.28`. Keisk po truputį: 0.05 jau labai jaučiasi.

### 3. Kitos spalvos raptorius

Atsidaryk `mod/jura/assets-src/generate_assets.py`. Pačioje pradžioje yra `COLORS`. Spalva – trys skaičiai nuo 0 iki 255: raudona, žalia, mėlyna. Raudonam raptoriui `"velociraptor"` eilutėje vietoj `"base": (74, 104, 98)` įrašyk `"base": (150, 50, 40)`. Tada (reikia Python 3):

```bash
python3 mod/jura/assets-src/generate_assets.py
```

Programa iš naujo nupieš visas tekstūras. Tada – įprastas `deploy.sh`, o naują jar reikia ir klientui.

### 4. Dažnesnės bangos

`JuraSettings.java`: `WAVE_TICKS = 90 * SECOND` pakeisk į `45 * SECOND`. Jei nori, kad ir pradžioje nebūtų ramu, sumažink `GRACE_TICKS`.

### 5. Kitas tekstas

`lang/lt_lt.json` ir `lang/en_us.json` susirask `jura.hunt.rex` ir parašyk savo sakinį. Keisk tik tekstą po dvitaškio. Kabutės ir kablelis eilutės gale turi likti. Ženklai `%s` – vietos, kur žaidimas įrašo vardą ar skaičių, jų neištrink.

### 6. Pigesnė plieninė tvora

`src/main/resources/data/jura/recipe/steel_fence.json`: `"count": 8` pakeisk į `16`. `I` ir `B` piešinyje (`pattern`) paaiškinti skiltyje `key`.

**Pakeitei taisyklę? Pataisyk ir tekstus.** Dienoraštis (`jura.diary.*` tekstų failuose) ir `docs/modes/jura.md` skaičių patys neatsinaujina.

## 6. Kaip keičiami modeliai

Dinozauras sudarytas iš trijų failų tuo pačiu pavadinimu:

- `geckolib/models/entity/velociraptor.geo.json` – kubai ir „kaulai“;
- `textures/entity/velociraptor.png` – kubų spalvos;
- `geckolib/animations/entity/velociraptor.animation.json` – judesiai.

Yra du būdai. **Vienam dinozaurui rinkis vieną**, nes generatorius perrašo tai, ką nupiešei ranka.

**A. Su nemokama programa [Blockbench](https://www.blockbench.net/)** (lengviau pradėti)

1. File → Open Model → pasirink `.geo.json`.
2. Tekstūrą įkelk skiltyje Textures, animacijas – skirtuke Animate.
3. Pakeitęs išsaugok į tuos pačius failus tais pačiais formatais (Bedrock geometrija ir animacijos).
4. Generatoriaus gale, eilutėje `tyrannosaurus(), velociraptor(), triceratops()`, ištrink savo dinozauro funkciją, o jei keitei animaciją – ir jo `biped(...)` arba `quadruped(...)`. Tada generatorius tavo darbo nebelies.

**B. Per `generate_assets.py`.** Funkcijoje `velociraptor()` viena `m.cube(kaulas, (x, y, z), (plotis, aukštis, ilgis), oda)` eilutė yra vienas kubas. 16 vienetų = 1 blokas. Dinozauras žiūri į -Z, +Y yra aukštyn.

Kaulų pavadinimų (`head`, `leg_left`, `tail1` ir kt.) nekeisk: pagal juos veikia animacijos, o `head` dar ir suka galvą. Animacijos turi likti `idle`, `walk`, `run`, `attack`, `roar`. Jei dinozauras gerokai padidėjo, `JuraContent.java` pakeisk ir `sized(plotis, aukštis)` – tai jo kūnas, į kurį pataiko smūgiai, matuojamas blokais.

**Garsai** yra mono `.ogg` (Vorbis) failai. Stereo garsas netiktų: jis visur skambėtų vienodai garsiai. Generatoriaus sukurtus garsus į `.ogg` paverčia `encode_sounds.py` – komanda parašyta jo viduje.

**Svetimų failų nedėk**, jei licencija neleidžia jų platinti viešai. „Radau internete“ nereiškia „galima naudoti“. Tinka CC0, o kitoms laisvoms licencijoms autorių ir licenciją surašyk `docs/modes/jura.md`. Filmų pavadinimai, logotipai ir garsai netinka.

## 7. Dažnos bėdos

| Kas matosi | Ką daryti |
|---|---|
| `error: ';' expected` ar kita `error:` eilutė | Prieš ją parašytas failas ir eilutės numeris. Dažniausiai trūksta `;`, kabučių arba skliausto toje ar ankstesnėje eilutėje |
| `incompatible types: possible lossy conversion` | Skaičius ne to tipo. Kur parašyta `int`, kablelinių skaičių rašyti negalima; kur `float`, gale reikia `F` |
| `required tests failed` | Aukščiau ieškok `failed at` – ten testo pavadinimas ir lietuviškas paaiškinimas. Arba atsirado klaida, arba tyčia pakeitei taisyklę ir reikia pakeisti testą `JuraGameTest.java` |
| Serveris nepasileidžia po `.json` pakeitimo | Dažniausiai trūksta arba yra per daug kablelio. Įklijuok failą į JSON tikrintuvą arba atšauk: `git restore <failas>` |
| Dinozauras ar blokas violetinis-juodas | Nerasta tekstūra: patikrink failo pavadinimą ir vietą. Vardai – tik mažosios raidės, skaičiai ir `_` |
| Vietoj teksto rodo `jura.hunt.rex` | Tokio rakto nėra kalbos faile arba sugadintas visas `.json` |
| Pakeitei, bet žaidime niekas nepasikeitė | Ar paleidai `deploy.sh`? Ar iš naujo paleidai serverį? Ar pakeitei jar savo Minecraft `mods`? Gyvybės ir greitis galioja tik naujiems dinozaurams |
| Prisijungti nepavyksta, rašo apie modus ar registrus | Kliento ir serverio modai nesutampa. Abiem reikia tų pačių trijų failų iš `servers/jura/mods` |
| `Address already in use` arba `Failed to bind to port` | Toks serveris jau veikia. Jo konsolėje parašyk `stop` arba leisk kitu portu: `PORT=25600 scripts/start.sh jura` |
| Dinozaurai nepuola | Ar sunkumas ne `peaceful`? Ar žaidi `survival`? Ar praėjo pirmos 5 min.? Gal jis sotus: paspausk jį tuščia ranka |
| Stotis neatsirado | Ji statoma vieną kartą, naujam pasauliui. Vieta parašyta serverio žurnale: „Parko stotis pastatyta“ |
| Serveris nulūžo | Atsidaryk naujausią failą `servers/jura/crash-reports/`. Pirmoji eilutė su `lt.musumod.jura` rodo mūsų kodo vietą |

Prieš didesnį bandymą sustabdyk serverį ir pasidaryk pasaulio kopiją: `scripts/backup.sh jura`.

## 8. Kai jau drąsiau

- **Nauja elgsena** aprašoma tikslais (`Goal`): dinozauras vykdo svarbiausią galimą. `registerGoals()` mažesnis skaičius reiškia svarbiau.
- **Naujas dinozauras:** nukopijuok panašiausią klasę, užregistruok ją `JuraContent.java` (rūšis, savybės, DNR, kiaušinis) ir `JuraClient.java`, sukurk tris modelio failus, tekstus ir grobį.
- **Parašyk testą** kiekvienai rastai klaidai: pirma įsitikink, kad jis klaidą pagauna, tik tada taisyk. Taip rasta klaida, kai suėdęs mėsą dinozauras nulauždavo serverį.
- Senos pamokos (Minecraft 1.21 ir ankstesnių) dažnai netinka: daug pavadinimų pasikeitė. Žiūrėk [Fabric dokumentaciją](https://docs.fabricmc.net/) ir [GeckoLib wiki](https://github.com/bernie-g/geckolib/wiki).
- Į projektą, tekstus ir paveikslėlius nedėk asmeninių duomenų: vardų, adresų, slaptažodžių. Kodas viešas.
