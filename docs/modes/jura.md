# Juros parkas (`jura`)

Apleistas parkas, dinozaurai laisvėje. **Tikslas – išgyventi kuo ilgiau, kol jie jus medžioja.** Portas 25568.

Nori ką nors pakeisti pats? [Vadovas pradedančiajam](../vadovai/jura.md).

## Sutarta su užsakovais

- „Jurassic Park“ tipo režimas.
- 2026-12-25: „Žaidimo tikslas yra kuo ilgiau išgyventi, o dinozaurai jus medžioja. Turėtų būti paremta kažkiek filmu.“
- Filmo tik nuotaika: sugedęs parkas, pabėgę plėšrūnai, gaujomis medžiojantys raptoriai. Pavadinimo, logotipų, veikėjų ir garsų iš filmo nenaudojame.

## Kaip žaidžiama

1. Prie pradžios taško stovi apgriuvusi stotis: DNR analizatorius, inkubatorius ant magmos, statinė su atsargomis ir dienoraščiu (taisyklės), šalia – pralaužtas aptvaras.
2. Pirmos 5 min. kiekvieno bandymo ramios. Paskui kas 1,5 min. gali ateiti banga. Dieną – triceratopsų banda arba raptoriai, naktį – raptorių gauja, nuo antros išgyventos paros (20 min. = 1 para) – ir tiranozauras. Kuo ilgiau gyveni, tuo daugiau.
3. Šone rodoma, kiek minučių išgyventa. Mirus laikas prasideda iš naujo, rekordas lieka. Skaičiuojamas tik prisijungus praleistas laikas.

| Dinozauras | Gyvybės / žala | Elgsena |
|---|---|---|
| Tiranozauras | 140 / 14 | Mato tik judantį žaidėją (nejudėk 2 sek., bet ne arčiau kaip 4 blokai). Vydamasis pralaužia lentas, stiklą, skaldą. Alkanas ėda ir kitus dinozaurus |
| Velociraptorius | 22 / 3 | Puola gauja, šaukia kitus, atidaro medines duris, peršoka vieno bloko tvorą. Vienas sveiko žmogaus vengia |
| Triceratopsas | 70 / 9 | Taikus, ganosi; užpultas gina visą bandą |

Plėšrūnai alksta. Alkani medžioja, sotūs nurimsta: numesta mėsa juos nukreipia. Vienas gabalas – 25 iš 100 sotumo, pavojinga žemiau 30.

**Savi dinozaurai:** fosilijų klodas (akmenyje, -32…96 aukštis) → fosilija → DNR analizatorius (10 sek.; 35 % triceratopsas, 25 % raptorius, 15 % tiranozauras, 25 % nepavyksta) → DNR + kiaušinis inkubatoriuje, po kuriuo magma, laužas ar lava (2 min.) → jauniklis, užaugantis per 20 min., šeriamas greičiau.

- Sotus ir aptvertas augintinis žmonių nepuola, o laukinius plėšrūnus puola.
- Alkanas arba ilgiau nei minutę neaptvertas (atviri vartai skaitosi) suaugęs plėšrūnas puola ir savus. Pavadys gelbsti.
- Alkanas tiranozauras išlaužia medinę tvorą, raptorius peršoka vieno bloko tvorą. Plieninės tvoros nelaužia niekas; nuo raptorių statyk 2 blokų aukščio. Aptvaras – iki 1024 blokų ploto.
- Tuščia ranka paspaudus dinozaurą ar įrenginį rodoma būsena.

Komandos: `/jura rekordai`, `/jura laikas`; administratoriui `/jura banga banda|raptoriai|tiranozauras` ir `/summon jura:tyrannosaurus` (`velociraptor`, `triceratops`). Taikiame (peaceful) sunkume bangos neateina. `mob_griefing false` išjungia sienų laužymą.

## Ką įsidiegti žaidėjui

Modas būtinas **abiem** žaidėjams: su paprastu Minecraft prisijungti nepavyks.

1. [fabricmc.net/use/installer](https://fabricmc.net/use/installer/): Minecraft **26.3**, Loader **0.20.1** arba naujesnis, „Install“.
2. Minecraft paleidyklėje pasirink „fabric-loader-26.3“ ir kartą paleisk, kad atsirastų aplankas `mods` (Windows: `%appdata%\.minecraft\mods`, Mac: `~/Library/Application Support/minecraft/mods`).
3. Į `mods` įdėk tris failus iš serverio aplanko `servers/jura/mods/` (atsiranda po `scripts/deploy.sh jura`; draugui nusiųsk juos patys): `fabric-api-0.170.0+26.3.jar`, `geckolib-fabric-26.3-5.5.7.jar`, `jura-0.1.0.jar`.
4. Paleisk ir junkis prie `<IP>:25568`.

Atnaujinus modą serveryje, `jura-*.jar` reikia pakeisti ir abiem žaidėjams. Su šiais modais prie paprasto survival serverio jungtis turėtų pavykti, bet tai nebandyta.

## Atvaizdavimo sprendimas: GeckoLib

Palyginta 2026-12-25, visos versijos skirtos 26.3 Fabric.

| | GeckoLib 5.5.7 (MIT) | Polymer 0.18.8 + Blockbench Import Library 2.2.2 |
|---|---|---|
| Kokybė | Tikri modeliai: sklandžios animacijos, galva seka taikinį, žala ir mirtis rodoma kaip įprasta | Modelis sudėtas iš „display“ objektų: judesys priklauso nuo tinklo, žalos ir mirties efektus tenka imituoti |
| Darbas | Modeliai ir blokai registruojami įprastai | Kiekvienam blokui, daiktui ir tekstui reikia pakaitalo paprastam klientui, dar ir resource packo platinimo |
| Draugui | Fabric + 3 failai, vieną kartą | Tik sutikti su resource packu |

Pasirinkta GeckoLib: dinozaurai yra režimo esmė, žaidėjai įspėti, kad modo tikriausiai reikės, o diegimas vienkartinis. Antro varianto nebandėme, įvertintas pagal dokumentaciją ir veikimo principą.

## Techninės pastabos

- Keičiami skaičiai (gyvybės, žala, greitis, alkis, bangos, DNR tikimybės) – `JuraSettings.java`, spalvos – `COLORS` faile `generate_assets.py`.
- Kliento kodas tik `src/client`; serveris paleidžiamas be jo. Priklausomybė GeckoLib yra ir `build.gradle`, ir `server-mods.txt` – versijos turi sutapti.
- `game/HuntDirector` – bangos, laikas, judesio sekimas; `entity/Dinosaur` – alkis ir pavojingumas; `entity/Enclosure` – ar aptverta; `game/ParkStation` – stotis (statoma vieną kartą naujame pasaulyje).
- Modeliai, tekstūros, animacijos ir garsai originalūs, sugeneruoti `mod/jura/assets-src/generate_assets.py` (licencija – kaip viso projekto, žr. README). Išorinių išteklių nėra. Rankinius pakeitimus sugeneruotuose failuose generatorius perrašytų.
- `en_us.json` tyčia lietuviškas: angliškas klientas kitaip matytų vertimo raktus.
- Modelių apžiūra tikrame kliente: `scripts/gradle.sh :jura:runClientCheck -x downloadAssets`. Trumpam atidaro langą, nuotraukos – `mod/jura/build/run/clientCheck/screenshots`. `:jura:build` jos neleidžia.

## Būsena (2026-12-25)

Patikrinta: 26 gametest testai; tikras serveris (paleidimas, stotis, fosilijos pasaulyje, iškvietimas, pagreitinta žaidimo para su visais dinozaurais be klaidų, stotis ir augintiniai po perkrovimo); tikrame 26.3 kliente – trijų rūšių modeliai, tekstūros, riaumojimas, galvos sukimas, blokai, daiktai, stotis ir visa medžioklė nuo bangos iki mirties ir rekordo.

Dar nepatikrinta: ar rekordai lieka po serverio perkrovimo, kaip skamba garsai, ar ėjimo ir bėgimo animacijos atrodo natūraliai, žaidimas dviese per tinklą, sunkumas ir balansas ilgesniame žaidime.
