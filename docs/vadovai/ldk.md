# LDK ir grybavimo režimas: kaip pačiam keisti

Pirmiausia pasiruošk pagal [bendrą vadovą](README.md): ten parašyta, kaip atsidaryti projektą ir paleisti testus.
Čia – tik apie LDK režimą. Daugumai pakeitimų programuoti nereikia: užtenka pataisyti tekstinį failą.

## Kaip veikia režimas

1. Žaidėjas atsiranda gyvenvietėje. Ji pastatoma pati, kai pasaulis paleidžiamas pirmą kartą.
2. Miške jis renka grybus ir uogas.
3. Turguje parduoda juos už grašius ir perka daiktus.
4. Istorijos veikėjai iš eilės duoda užduotis: **pasakojimas → darbas → klausimas → dovana**.

Žaidėjai modo nesidiegia. Paveikslėlius jiems prisijungiant atsiunčia pats serveris (tai vadinama *resource packu*).

## Kur kas yra

### Turinys – keisk drąsiai

Aplankas `mod/ldk/src/main/resources/ldk_turinys/`:

| Failas | Kas jame |
|---|---|
| `gerybes.json` | Grybai ir uogos: pavadinimas, kaina, nuodingumas, kur auga |
| `prekes.json` | Ką galima nusipirkti turguje |
| `uzduotys.json` | Istorijos pasakojimai, darbai, klausimai, dovanos |
| `veikejai.json` | Veikėjų vardai, vietos ir lentelės |
| `nustatymai.json` | Skaičiai: prizai, kaip greitai ataugia grybai |

Paveikslėliai – `mod/ldk/src/main/resources/assets/ldk/textures/`:

| Aplankas | Kas jame |
|---|---|
| `item/` | Daiktai rankoje, 16×16 taškų |
| `block/` | Uogų krūmeliai miške, 16×16. Grybams nereikia: naudojamas tas pats paveikslėlis iš `item/` |
| `entity/` | Veikėjų išvaizda, 64×64, kaip įprastas žaidėjo skinas |

### Kodas

Aplankas `mod/ldk/src/main/java/lt/musumod/ldk/`:

| Failas | Už ką atsako |
|---|---|
| `LdkMod` | Pradžia: viską įjungia, pasitinka žaidėją |
| `Gyvenviete` | Pastatai |
| `Turinys` | Sukuria daiktus ir augalus |
| `Dygimas`, `GerybiuFeature` | Kaip gėrybės ataugia ir atsiranda naujame miške |
| `GerybesBlokas`, `Rinkinys` | Skynimas ir rinkinys |
| `Turgus`, `Pinigai` | Prekyba, daiktų davimas ir paėmimas |
| `Istorija` | Užduočių eiga |
| `Dialogai` | Langai su tekstu ir mygtukais |
| `Komandos` | `/ldk` komandos |
| `Duomenys`, `Zaidejas` | Kas išsaugoma |
| `Irasas`, `Gerybe`, `Uzduotis`, `Veikejas`, `Nustatymai` | Perskaito JSON failus ir patikrina klaidas |

Testai: `mod/ldk/src/gametest/`. Taisyklės ir istorijos šaltiniai: [docs/modes/ldk.md](../modes/ldk.md).

## JSON per minutę

JSON failas – tai įrašai su pavadintais laukais:

```text
{
  "pavadinimas": "Baravykas",
  "svoris": 8,
  "uoga": false
}
```

- Tekstas rašomas tarp `"kabučių"`, o skaičiai ir `true` / `false` – be jų.
- Tarp laukų ir tarp įrašų reikia kablelio. **Po paskutinio kablelio nėra.**
- Nauja eilutė tekste rašoma `\n`.

## Išbandyk: 6 pakeitimai

Daryk po vieną ir po kiekvieno paleisk testus (žr. [žemiau](#kaip-išbandyti)).

### 1. Pakeisk kainą

`gerybes.json`, įrašas `voveraite`: `"uz_grasi": 4` reiškia, kad už 4 voveraites gauni 1 grašį. Parašyk `3` – voveraitės pabrangs. `0` reiškia, kad turgus jų neperka.

### 2. Pridėk prekę turguje

`prekes.json` failo pradžioje, iškart po `[`, įterpk:

```json
{
  "daiktas": "minecraft:lantern",
  "kiekis": 1,
  "kaina": 3
},
```

Daiktų pavadinimus rasi [Minecraft Wiki](https://minecraft.wiki/): lauke *Identifier*, pavyzdžiui, `lantern`.

### 3. Tegul grybų dygsta daugiau

`nustatymai.json`:

- `dygimo_bandymai` – kiek kartų bandoma sudyginti (šalia kiekvieno žaidėjo). Pakeisk iš `4` į `8`.
- `dygimo_bandymai_lyjant` – tas pats, kai lyja.
- `dygimas_kas_sekundziu` – kas kiek sekundžių bandoma.
- `daugiausia_gerybiu_arti` – kad miške nebūtų per tankiai.

### 4. Sukurk naują grybą

Pavyzdys – kazlėkas. Reikia įrašo ir paveikslėlio.

1. `gerybes.json` failo pradžioje, iškart po `[`, įterpk:

```json
{
  "id": "kazlekas",
  "pavadinimas": "Kazlėkas",
  "lotyniskai": "Suillus luteus",
  "uoga": false,
  "nuodingumas": 0,
  "uz_grasi": 3,
  "derlius": [1, 2],
  "svoris": 8,
  "aprasymas": "Ruda, drėgna ir glitni kepurėlė. Auga po pušimis.",
  "biomai": ["#minecraft:is_forest", "#minecraft:is_taiga"]
},
```

2. Nupiešk 16×16 PNG paveikslėlį permatomu fonu ir išsaugok kaip `textures/item/kazlekas.png`. Tiks bet kuri pikselių piešimo programa, pavyzdžiui, [Piskel](https://www.piskelapp.com/). Kol nenupiešei, gali nukopijuoti `raudonvirsis.png` ir pervadinti.

Ką reiškia laukai:

| Laukas | Reikšmė |
|---|---|
| `id` | Vidinis vardas: tik mažosios raidės be ą, č, ę…, be tarpų. Paveikslėlis vadinasi taip pat |
| `nuodingumas` | 0 – valgomas, 1 – nuodingas, 2 – labai nuodingas |
| `derlius` | Mažiausiai ir daugiausiai vienetų nuskynus |
| `svoris` | Kuo didesnis, tuo dažniau dygsta |
| `biomai` | Kur auga. Su `#` – visa biomų grupė |

Uogai rašyk `"uoga": true` ir pridėk antrą paveikslėlį – krūmelį `textures/block/<id>.png`.
Iš viso telpa 23 rūšys.

### 5. Pridėk istorijos užduotį

`uzduotys.json`: užduotys atliekamos tokia eile, kokia surašytos. Šią įterpk po `mindaugas` įrašo, prieš `gediminas`:

```json
{
  "id": "mindaugo_karuna",
  "veikejas": "mindaugas",
  "pasakojimas": "Mano ir karalienės Mortos karūnos buvo sukurtos Rygoje. Jas parūpino Livonijos magistras Andreasas von Stirlandas.",
  "priedas": "Metraštininkas priduria: jis kartu su Kulmo vyskupu Heinrichu ir atliko karūnavimo apeigas.",
  "darbas": {
    "tekstas": "Atnešk 8 mėlynes arba bruknes karalienės stalui.",
    "tipas": "atnesk",
    "kas": ["melyne", "brukne"],
    "kiek": 8
  },
  "klausimas": "Kur buvo sukurtos Mindaugo ir Mortos karūnos?",
  "atsakymai": ["Vilniuje", "Rygoje", "Krokuvoje"],
  "teisingas": 2,
  "uzuomina": "Tai miestas prie Dauguvos upės.",
  "patvirtinimas": "Taip! Karūnos sukurtos Rygoje.",
  "grasiai": 5,
  "dovana": {
    "daiktas": "minecraft:gold_ingot",
    "pavadinimas": "Karūnos auksas"
  }
},
```

- `teisingas` – teisingo atsakymo numeris, skaičiuojant nuo 1.
- `tipas` gali būti:
  - `atnesk` – atiduoti gėrybių (`kas` – tinkamų sąrašas);
  - `uzdirbk` – uždirbti grašių turguje;
  - `rask_rusiu` – rasti skirtingų gėrybių.
- Jei `priedas` prasideda žodžiu `LEGENDA`, žaidime jis bus violetinis.

**Istorija turi būti tikra.** Faktą pasitikrink patikimame šaltinyje, pavyzdžiui, [Visuotinėje lietuvių enciklopedijoje](https://www.vle.lt/), ir šaltinį įrašyk į [docs/modes/ldk.md](../modes/ldk.md). Šio pavyzdžio šaltinis – [VLE: Mindaugas](https://www.vle.lt/straipsnis/mindaugas/).

### 6. Pakeisk veikėją arba pastatą

**Veikėją** – `veikejai.json`: `x` ir `z` yra vieta nuo gyvenvietės centro (`x` didėja į rytus, `z` – į pietus). `kryptis`: 0 – žiūri į pietus, 90 – į vakarus, 180 – į šiaurę, 270 – į rytus. Išvaizda – `textures/entity/<id>.png`.
Kad pasikeistų jau esamame pasaulyje, nueik į gyvenvietę ir serverio konsolėje įrašyk `ldk atkurti`.

**Pastatą** – `Gyvenviete.java`. Pavyzdžiui, metode `turgus()` pakeisk `Blocks.WOOL.yellow()` į `Blocks.WOOL.green()` ir turgaus stogas bus žaliai baltas. `s(x, y, z, blokas)` padeda vieną bloką, `y = 0` yra žemė.
Pastatai ir lentelės statomi tik **naujame pasaulyje**: žr. „Kaip pradėti naują pasaulį“.

## Kaip išbandyti

**1. Testai.** IntelliJ skiltyje **Terminal** (aplanke `mod`):

```bash
./gradlew :ldk:build
```

Windows: `.\gradlew.bat :ldk:build`. Jei matai `BUILD SUCCESSFUL`, viskas gerai. Testai patys nuskina kiekvieną gėrybę, parduoda ją ir atlieka visas užduotis, todėl tikrina ir tavo naują turinį.

**2. Žaidime.** Paleisk bandomąjį serverį:

```bash
./gradlew :ldk:runServer
```

Pirmą kartą jis sustos dėl EULA (žr. [bendrą vadovą](README.md)). Tada:

1. Faile `mod/ldk/run/server.properties` įrašyk `server-port=25600`, kad nesusikirstų su kitu serveriu.
2. Paleisk įprastą Minecraft 26.3 be modų ir junkis prie `localhost:25600`.
3. Sutik įkelti serverio tekstūras.

**3. Tikrame serveryje** (Mac, iš projekto aplanko): `scripts/deploy.sh ldk`, tada serverio konsolėje `stop` ir vėl `scripts/start.sh ldk`.

Naudingos komandos serverio konsolėje (žaidime reikia `op` teisių ir `/` priekyje):

| Komanda | Ką daro |
|---|---|
| `give @a ldk:grasis 20` | Duoda grašių |
| `give @a ldk:baravykas 3` | Duoda baravykų |
| `weather rain` | Lietus: gėrybių dygsta daugiau |
| `ldk busena` | Parodo, kur gyvenvietė ir kiek joje veikėjų |
| `ldk atkurti` | Iš naujo pastato veikėjus |

### Kaip pradėti naują pasaulį

1. Sustabdyk serverį (`stop`).
2. Pasidaryk kopiją: `scripts/backup.sh ldk`.
3. **Pervadink** aplanką `servers/ldk/world` (bandomojo serverio – `mod/ldk/run/world`), pavyzdžiui, į `world-senas`. Netrink, kol neįsitikinai, kad jo nebereikia: ten visa žaidėjų pažanga.
4. Paleisk serverį. Bus sukurtas naujas pasaulis su nauja gyvenviete.

## Jei neveikia

Klaidos ieškok terminale arba `logs/latest.log`, prie žodžių `Caused by`. Turinio klaidos parašytos lietuviškai: kuris failas, įrašas ir laukas.

| Matai | Ką daryti |
|---|---|
| `JSON klaida, patikrink kablelius ir kabutes` | Klaidoje nurodyta eilutė (`line`). Klaida dažniausiai toje arba ankstesnėje eilutėje: trūksta kablelio arba kabutės |
| `gal yra nereikalingas kablelis?` | Ištrink kablelį po paskutinio sąrašo įrašo |
| `trūksta lauko „…“` | Pridėk tą lauką arba pataisyk jo pavadinimą |
| `Nerastas paveikslėlis …` | Nėra PNG failo arba jo pavadinimas nesutampa su `id` |
| `nėra daikto „…“` | Neteisingas daikto pavadinimas. Turi būti, pavyzdžiui, `minecraft:shield` |
| Testas: `nera biomo …` | Neteisingas biomo pavadinimas |
| Testas: `miske auga tik … rusys` | Užduotis prašo rasti daugiau rūšių, nei auga miške prie gyvenvietės |
| Violetiniai ir juodi langeliai | Neįkeltos tekstūros. Serverių sąraše: **Edit → Server Resource Packs: Enabled**, tada prisijunk iš naujo |
| Pakeitei paveikslėlį, bet matai seną | Paleisk serverį ir prisijunk iš naujo |
| Pakeitei pastatą, bet niekas nepasikeitė | Pastatai statomi tik naujame pasaulyje |
| Dingo veikėjas | Pabūk gyvenvietėje kelias sekundes: jis grįš pats. Jei ne – `ldk atkurti` |
| Nauja užduotis nepasirodo | Ji eina iš eilės. Jei baigei visas, naują gausi iškart; jei ne – baik ankstesnes |

Dar daugiau patarimų: [bendras vadovas](README.md#jei-neveikia).

## Ko geriau nekeisti

- **`id` laukų**, jei pasaulyje jau žaista: pakeitus gėrybės `id`, dings jau surinkti daiktai, o užduoties – jos atlikimo žyma.
- **Įspėjimo, kad žaidimo grybai nėra vadovas tikram miškui.** Aprašymuose nerašyk patarimų, kaip atpažinti valgomą grybą: žaidimas to mokyti negali.
- **`tools/teksturos.py`** paleisk tik jei nori atkurti pradinius paveikslėlius: jis perrašo tuos, kuriuos pats piešia.
