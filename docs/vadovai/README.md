# Kaip pačiam taisyti ir tobulinti

Nieko baisaus nesugadinsi: visos senos versijos lieka git istorijoje. Keisk po vieną dalyką ir iškart išbandyk.

## Kaip viskas sudėta

Vienas režimas = vienas aplankas `mod/` viduje.

| Failas | Kas tai |
|---|---|
| `mod/<režimas>/src/main/java/` | Kodas (Java) |
| `mod/<režimas>/src/main/resources/` | Tekstai, duomenys, paveikslėliai |
| `mod/<režimas>/src/gametest/` | Testai: patys patikrina, ar niekas nesugedo |
| `docs/modes/<režimas>.md` | Taisyklės: kaip režimas turi veikti |
| `docs/vadovai/<režimas>.md` | To režimo vadovas (atsiras, kai režimas bus baigtas) |

## Pasiruošimas (vieną kartą)

1. Įsidiek [IntelliJ IDEA](https://www.jetbrains.com/idea/download/). Užtenka nemokamos versijos.
2. Atsisiųsk projektą: GitHub puslapyje **Code → Download ZIP** ir išskleisk.
3. IntelliJ atidaryk aplanką **`mod`** (ne visą projektą).
4. **Settings → Build Tools → Gradle → Gradle JVM**: pasirink Java 25. Jei jos nėra, spausk **Download JDK** ir pasirink 25.
5. Palauk, kol apačioje baigsis įkėlimas. Pirmą kartą tai trunka kelias minutes.

## Pirmas pakeitimas

1. Atidaryk `mod/survival/src/main/java/lt/musumod/MusuMod.java`.
2. Surask `"Labas, "` ir pakeisk, pavyzdžiui, į `"Sveikas, "`.
3. IntelliJ apačioje atidaryk **Terminal** ir paleisk testus:

   Mac arba Linux:
   ```bash
   ./gradlew :survival:build
   ```
   Windows:
   ```bat
   .\gradlew.bat :survival:build
   ```
4. `BUILD SUCCESSFUL` reiškia, kad viskas gerai.

## Kaip išbandyti žaidime

Vietoj `survival` gali rašyti bet kurį režimą: `raides`, `ldk`, `jura`, `ispanu`. Windows vietoj `./gradlew` rašyk `.\gradlew.bat`.

**Greičiausias būdas** – paleisti Minecraft su modu ir susikurti pasaulį:

```bash
./gradlew :survival:runClient
```

**Bandomasis serveris:**

```bash
./gradlew :survival:runServer
```

Pirmą kartą jis sustos ir paprašys perskaityti [Minecraft EULA](https://aka.ms/MinecraftEULA). Jei sutinki, faile `mod/survival/run/eula.txt` įrašyk `eula=true` ir paleisk dar kartą.

**Tikrasis serveris** (Mac su Apple procesoriumi, iš projekto aplanko):

```bash
scripts/deploy.sh survival
```

Tada konsolėje įrašyk `stop` ir vėl paleisk `scripts/start.sh survival`. Prieš didelius pakeitimus pasidaryk pasaulio kopiją: `scripts/backup.sh survival`.

## Jei neveikia

| Matai | Ką daryti |
|---|---|
| `error: ';' expected` | Trūksta kabliataškio toje arba ankstesnėje eilutėje. Skaičius prieš klaidą yra eilutės numeris |
| `cannot find symbol` | Neteisingai parašytas pavadinimas. Didžiosios ir mažosios raidės skiriasi |
| `requires at least JVM runtime version 25` | Pasirinkta ne ta Java. Žr. pasiruošimo 4 žingsnį |
| `GAME TESTS ... failed` | Kodas veikia, bet elgiasi kitaip, nei tikisi testas. Perskaityk testo pavadinimą |
| `Outdated client` / `Outdated server` | Minecraft paleidyklėje reikia 26.3 versijos |
| `You are not whitelisted` | Serverio konsolėje: `whitelist add Vardas` |
| Serveris nulūžo | Žiūrėk `crash-reports` ir `logs/latest.log` serverio aplanke. Ieškok pirmos eilutės su `Caused by` |

Nieko nepadeda? Atšauk paskutinį pakeitimą (Ctrl+Z, Mac: Cmd+Z) ir pabandyk mažesnį.

## Kaip paprašyti AI pagalbos

Nukopijuok klaidą ir failą, kurį keitei, ir parašyk, ko norėjai. Svarbu pridėti: „Minecraft 26.3, Fabric, Mojang pavadinimai“. Kitaip gausi seną kodą, kuris neveiks.

## Kaip pasidalinti pakeitimu

- **Be GitHub paskyros:** atsiųsk pakeistą failą projekto savininkui.
- **Su paskyra** (GitHub leidžia nuo 13 metų): pasidaryk **Fork**, pakeisk ir spausk **Contribute → Open pull request**. Actions skiltyje matysi, ar testai praėjo.

Projektas viešas. Nerašyk vardų, žaidėjų vardų, mokyklos, adresų, slaptažodžių ar IP adresų.

## Kur mokytis

- [Fabric dokumentacija](https://docs.fabricmc.net/develop/)
- [Minecraft Wiki](https://minecraft.wiki/)
- Senesnės nei 26.1 versijos pamokos dažnai nebetinka.
