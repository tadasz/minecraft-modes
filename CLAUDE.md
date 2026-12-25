# Minecraft režimai

Minecraft Java 26.3, Fabric, Java 25. Kiekvienas režimas yra atskiras modas, atskiras serveris ir atskiras pasaulis.

| Režimas | Kodas | Portas | Aprašymas |
|---|---|---|---|
| survival | `mod/survival` | 25565 | paprastas žaidimas |
| raides | `mod/raides` | 25566 | `docs/modes/raides.md` |
| ldk | `mod/ldk` | 25567 | `docs/modes/ldk.md` |
| jura | `mod/jura` | 25568 | `docs/modes/jura.md` |
| ispanu | `mod/ispanu` | 25569 | `docs/modes/ispanu.md` |

## Komandos

- `scripts/gradle.sh :<režimas>:build` – kompiliuoja ir paleidžia gametest testus
- `scripts/deploy.sh <režimas>` – tas pats ir įdeda į serverį; `scripts/start.sh <režimas>` – paleidžia
- `PORT=25600 scripts/start.sh <režimas>` – kitas portas testams

## Taisyklės

- Vieno režimo darbas liečia tik `mod/<režimas>/` ir `docs/modes/<režimas>.md`. Priklausomybės: `mod/<režimas>/build.gradle` ir `server-mods.txt`. Bendrus failus (`mod/build.gradle`, `scripts/`, `versions.env`) keisk tik jei be to neįmanoma, ir pasakyk apie tai.
- Nuo 26.1 kodas neobfuskuotas, naudojami Mojang pavadinimai. Senos 1.21 pamokos dažnai netinka: API tikrink pačiame Minecraft ir Fabric API kode (`~/.gradle/caches`).
- 25565 porte gali žaisti žmonės. Neliesk pagrindinio aplanko `server/` ir stabdyk tik savo paleistus procesus.
- Logiką dengk gametest testais. Aiškiai pasakyk, ko be tikro žaidimo kliento patikrinti nepavyko.
- Repozitorija vieša. Kode, dokumentuose ir commit žinutėse negali būti asmeninių duomenų: žaidėjų vardų, amžiaus, mokyklos, el. pašto, IP adresų, kelių su vartotojo vardu, raktų. Asmeninės pastabos – tik `private/` (git ignoruoja).
- Commitink į savo šaką. Į `main` nesujunk ir nieko nepublikuok, kol vartotojas nepaprašė.
- Su vartotoju ir žaidėjams rodomuose tekstuose kalbėk lietuviškai.
