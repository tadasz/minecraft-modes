# Ispanų kalbos režimo vadovas

Čia parašyta, kaip pačiam pakeisti ispanų kalbos režimą. Jei dar nesi nieko keitęs, pirma atlik [bendro vadovo](README.md) pasiruošimą.

Taisyklės ir visos komandos aprašytos [docs/modes/ispanu.md](../modes/ispanu.md).

## Kaip režimas veikia

1. Žaidėjas pažiūri į medį. Kodas sužino, kad tai žodis `el árbol`.
2. Ekrane atsiranda užuomina. Naujas žodis rodomas visas, vėliau tik pirma raidė, dar vėliau tik „medis“.
3. Žaidėjas pokalbyje parašo atsakymą. Kodas jį patikrina ir neparodo kitiems.
4. 30 sekundžių iš medžių iškrenta 10 kartų daugiau rąstų.
5. Įrašoma, kada tą žodį kartoti: po 10 minučių, rytoj, po 3 dienų ir t. t.

## Kur kas yra

Dažniausiai užteks šių dviejų failų:

| Failas | Kam |
|---|---|
| `mod/ispanu/src/main/java/lt/musumod/ispanu/Settings.java` | **visi skaičiai:** daugikliai, laikai, taškai |
| `mod/ispanu/src/main/resources/ispanu/zodziai.txt` | **visi pasaulio žodžiai** |

Kiti Java failai yra tame pačiame aplanke kaip `Settings.java`:

| Failas | Ką daro |
|---|---|
| `Texts.java` | tekstai, kuriuos mato žaidėjas |
| `AnswerCheck.java` | tikrina atsakymą, atleidžia mažas klaidas |
| `Learner.java` | sprendžia, kada kartoti ir kokią užuominą rodyti |
| `Look.java` | nustato, į ką žaidėjas žiūri |
| `Game.java` | sujungia viską: užuominas, bonusus, klausimus, priešų sustingdymą |
| `WordBook.java` | žodžių knyga ir pažangos ataskaita |
| `ModeCommands.java` | komandos `/zodziai`, `/klausk`, `/ispanu` |
| `WordList.java`, `Word.java` | perskaito žodžių failus |
| `Targets.java` | suriša žodį su Minecraft blokais, gyvūnais ir daiktais |
| `PlacedBlocks.java` | atsimena padėtus blokus, kad jų nebūtų galima dauginti |
| `ProgressStore.java`, `Session.java` | išsaugota pažanga ir laikina žaidėjo būsena |
| `IspanuMod.java` | pradžia: prijungia režimą prie Minecraft įvykių |
| `mixin/` | maži pakeitimai pačiame Minecraft. Pradėk ne nuo jų |

Testai: `mod/ispanu/src/gametest/java/lt/musumod/ispanu/test/`.

## Pabandyk pakeisti

Daryk po vieną. Po kiekvieno paleisk testus (žr. žemiau).

### 1. Didesnis daugiklis

`Settings.java` surask `BIG_MULTIPLIER = 10` ir pakeisk į `20`. Dabar naujas žodis duoda 20 kartų daugiau.

### 2. Ilgesnis bonusas

`Settings.java` surask `BONUS_TIME = 30 * SECOND` ir pakeisk į `60 * SECOND`. Laikas turi likti trumpesnis už `SMALL_BONUS_EVERY`.

### 3. Daugiau laiko prieš priešą

Jei nespėji parašyti, `Settings.java` pakeisk `FREEZE_TIME = 5 * SECOND` į `8 * SECOND`.

### 4. Naujas pasaulio žodis

Faile `zodziai.txt` pridėk eilutę prie „Namai“:

```
la | campana | varpas | | matyti:bell
```

Stulpeliai: artikelis, ispaniškai, lietuviškai, kiti tinkami atsakymai, Minecraft daiktas. Tarp jų – `|`, jų visada turi būti keturi. Jei kitų atsakymų nėra, palik tuščią vietą.

`matyti` reiškia, kad už žodį gauni patirties. `kasti` – kad blokas dauginamas, `priesas` – kad stiprėja ginklas. Visos rūšys paaiškintos failo viršuje. Anglišką Minecraft pavadinimą (`bell`) rasi [Minecraft Wiki](https://minecraft.wiki/) arba žaidime paspaudęs F3+H.

Žodį ir artikelį pasitikrink [ispanų kalbos žodyne](https://dle.rae.es/).

### 5. Kitas tinkamas atsakymas

Tame pačiame faile ketvirtame stulpelyje pridėk žodį. Pavyzdžiui, kad katei tiktų ir `minino`:

```
el | gato | katė | minino | sutikti:cat, sutikti:ocelot
```

Pakeisk esamą eilutę, nerašyk antros.

### 6. Kitas tekstas

`Texts.java` surask `"¡Hola! Čia ispaniški žodžiai duoda galių."` ir parašyk savo pasveikinimą. Kabutes palik. Pasveikinimą žaidėjas mato tik pirmą kartą prisijungęs, todėl bandyk naujame pasaulyje.

Nerandi teksto? Paspausk **Ctrl+Shift+F** (Mac: **Cmd+Shift+F**) ir ieškok visame projekte.

### Mokyklos žodžiai – be programavimo

Jų failas yra serverio aplanke:

- tikras serveris: `servers/ispanu/config/ispanu/mokyklos-zodziai.txt`
- paleidus iš IntelliJ: `mod/ispanu/run/config/ispanu/mokyklos-zodziai.txt`

Pridėk eilutę `el perro grande = didelis šuo`, išsaugok ir serveryje parašyk `/ispanu perkrauti`. Iš naujo paleisti nereikia. Tavo žodžių failas asmeninis, todėl jo į git nedėk.

## Kaip išbandyti

Komandas leisk iš aplanko `mod`. Windows vietoj `./gradlew` rašyk `.\gradlew.bat`.

1. Testai:

   ```bash
   ./gradlew :ispanu:build
   ```

   Turi parašyti `All ... required tests passed` ir `BUILD SUCCESSFUL`. Testai reikšmes ima iš `Settings.java`, todėl pakeisti skaičiai jų negadina.

2. Žaidimas:

   ```bash
   ./gradlew :ispanu:runClient
   ```

   Susikurk naują pasaulį su **Survival**. Creative režime blokai nieko nemeta, todėl bonuso nesimatys.

3. Greitas patikrinimas žaidime:
   - pažiūrėk į medį ir palauk pusę sekundės, kol atsiras užuomina;
   - paspausk T ir parašyk `arbol` be kirčio: turi priimti ir parodyti `el árbol`;
   - nukirsk medžio rąstą: turi iškristi daug;
   - padėk rąstą ir vėl nukirsk: turi iškristi vienas;
   - paspausk G: turi atsidaryti meniu su žodžių knyga.

## Jei neveikia

| Matai | Ką daryti |
|---|---|
| `reikia 5 stulpelių` | Žodžio eilutėje trūksta arba per daug `\|` |
| `tokio dalyko Minecraft nėra` | Neteisingas angliškas pavadinimas po `matyti:`, `kasti:` ir pan. |
| `toks žodis jau yra` | Žodis jau įrašytas. Papildyk seną eilutę |
| `jau priklauso žodžiui` | Tą patį daiktą jau turi kitas žodis |
| `šio bloko dauginti negalima` | Bloke gali būti daiktų (pvz., skrynia). Vietoj `kasti` rašyk `matyti` |
| `ne UTF-8 koduote` | Mokyklos žodžių failą išsaugok pasirinkęs UTF-8 |
| Užuomina neatsiranda | Žodis neseniai atsakytas: palauk 5 minutes. Jei bonusas dar galioja, jos irgi nebus |
| Bonusas yra, bet iškrenta vienas blokas | Bloką padėjo žaidėjas, žaidi Creative arba netinka įrankis |
| Atsakymas matomas visiems | Užuomina jau pasibaigė, o rašybos klaida neleido atpažinti žodžio |
| `/ispanu` komandos nėra | Ji skirta administratoriui: serverio konsolėje `op Vardas` |
| Nori pradėti mokytis iš naujo | Sustabdyk serverį ir perkelk savo failą iš `world/ispanu/` į kitą vietą |

Klaida žodžių faile parodo failą ir eilutės numerį. Ieškok jos testų išvestyje arba serverio `logs/latest.log`.

## Ko geriau nekeisti

- `Learner.Progress` laukų pavadinimų (`stage`, `due` ir kitų): pagal juos įrašyta visų žaidėjų pažanga.
- Žodžio ispaniškos formos: pakeitus ją, žodis pradedamas mokytis iš naujo. Lietuvišką vertimą keisti galima.
- `PlacedBlocks.java` ir `mixin/`, kol nesupranti, ką jie daro: kitaip blokus bus galima dauginti be galo.

## Idėjos toliau

- Daugiau žodžių apie tai, ką dažnai matai.
- Kita dovana už mokyklos žodį (`Game.java`, ieškok `GOLD_NUGGET`).
- Bosas, kurį galima nugalėti tik žodžiais.
