# Mūsų Minecraft serveris

Minecraft Java 26.3 + Fabric. Žaidėjai gali jungtis su įprastu Minecraft 26.3, kol nepridedame modų, kurių reikia ir klientui.
- **Nori ką nors pakeisti ar pataisyti?** Pradėk čia: [vadovas](docs/vadovai/README.md)
- **Žaisti per internetą:** [instrukcija](docs/vadovai/internetas.md)
- **Kas įmanoma ir ką daro kiti:** [tyrimas](docs/RESEARCH.md)

Režimai dar kuriami: kol kas čia yra jų karkasas ir taisyklės.

`scripts/` skriptai skirti Mac su Apple procesoriumi. Kituose kompiuteriuose naudok Gradle, kaip parašyta vadove.

## Pirmas paleidimas

1. Perskaityk [Minecraft EULA](https://aka.ms/MinecraftEULA). Jei sutinki, faile `server/eula.txt` pakeisk `eula=false` į `eula=true`.
2. Paleisk `scripts/start.sh`.
3. Serverio konsolėje: `whitelist add <vardas>`, o sau dar ir `op <vardas>`.
4. Minecraft paleidyklėje pasirink versiją **26.3** (Installations → New installation). Numatytoji 26.4.1 neprisijungs.
5. Tame pačiame kompiuteryje junkis prie `localhost`, namų tinkle prie serverio kompiuterio IP adreso.
6. Sustabdyti: konsolėje `stop`.

## Režimai

Kiekvienas režimas yra atskiras serveris su savo pasauliu. Gali veikti keli vienu metu; prisijungiant prie adreso pridedamas portas.

| Režimas | Paleisti | Adresas |
|---|---|---|
| Survival | `scripts/start.sh` | `<IP>` |
| [Raidžių ratas](docs/modes/raides.md) | `scripts/start.sh raides` | `<IP>:25566` |
| [LDK ir grybavimas](docs/modes/ldk.md) | `scripts/start.sh ldk` | `<IP>:25567` |
| [Juros parkas](docs/modes/jura.md) | `scripts/start.sh jura` | `<IP>:25568` |
| [Ispanų kalba](docs/modes/ispanu.md) | `scripts/start.sh ispanu` | `<IP>:25569` |

Prieš pirmą paleidimą ir po kodo pakeitimų: `scripts/deploy.sh <režimas>`.
Naujas režimas perima survival serverio whitelist ir EULA sutikimą.

## Komandos

| Komanda | Ką daro |
|---|---|
| `scripts/deploy.sh <režimas>` | Paruošia serverį, sukompiliuoja modą, paleidžia testus, įdeda į serverį |
| `scripts/start.sh <režimas>` | Paleidžia serverį (iki 4 GB; daugiau: `MEM=8G`) |
| `scripts/backup.sh <režimas>` | Pasaulio kopija į `backups/` (serveris turi būti sustabdytas) |
| `scripts/setup.sh <režimas>` | Tik atsiunčia Java 25, Fabric serverį ir modus |
| `scripts/gradle.sh <užduotis>` | Gradle su projekto Java 25 |

Be režimo pavadinimo visos komandos, išskyrus `gradle.sh`, veikia su survival.

## Kur kas yra

- `mod/<režimas>/` – to režimo kodas, testai ir modų sąrašas (`server-mods.txt`)
- `server/` – survival serveris; `servers/<režimas>/` – kiti (į git nepatenka)
- `versions.env` – Minecraft, Fabric ir Java versijos

Java 25 guli `tools/`, sisteminė Java nepakeista. IntelliJ IDEA atidaryk `mod/` ir nurodyk Gradle JVM `tools/jdk`.
Licencija dar nepasirinkta, todėl visos teisės saugomos. Projekto pagrindas – [Fabric šablonas](https://github.com/FabricMC/fabric-example-mod) (CC0).

Tai neoficialus projektas, nesusijęs su Mojang ar Microsoft. Minecraft failų čia nėra: juos skriptai atsisiunčia iš oficialių šaltinių.
