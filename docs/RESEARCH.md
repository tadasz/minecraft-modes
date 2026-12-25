# Minecraft serverio modinimas: kas įmanoma ir ką daro kiti

Duomenys: 2026-12-25. Skaičiai iš Modrinth API; CurseForge neįtrauktas.

## Ką reikia nuspręsti

1. **Ar žaidėjai diegsis modus?** Jei ne, liekame prie serverio pusės modų. Jei taip, galima beveik viskas.
2. **Ar norite Create, Cobblemon ar Origins?** Jei taip, reikia 1.21.1, ir ne visi trys dera kartu (žr. toliau). Tai nuspręskite pirmiausia.
3. **Java ar Bedrock?** Telefonai ir konsolės naudoja Bedrock. Jiems reikia Geyser, o klientiniai Java modai jiems neveiks.
4. **Kiek žmonių ir ar serveris turi veikti visą parą?** Nuo to priklauso, kur jį laikyti.

## Versija

| Versija | Fabric modų | NeoForge modų | Paper pluginų | Pastaba |
|---|---|---|---|---|
| 26.4.1 | 4 704 | 2 925 | 860 | Išleista 12-17; Paper dar beta |
| **26.3** | **12 675** | 7 429 | 4 730 | **Paruošta dabar.** Paper stabilus |
| 1.21.1 | 21 343 | 23 832 | 14 278 | Yra Create, Cobblemon, Origins |
| 1.20.1 | 18 697 | 5 475 | 7 316 | 26 510 Forge modų; daug senų modpackų |

Modrinth duomenimis, Create, Cobblemon ir Origins naujausia palaikoma versija iš tikrintų yra 1.21.1:

- Create: tik NeoForge
- Cobblemon: Fabric ir NeoForge
- Origins: tik Fabric (beta)

Taigi Create + Cobblemon galima NeoForge serveryje, o Create + Origins vienoje 1.21.1 platformoje oficialiai nesutampa.
 Modai tarp 1.21 ir 26 serijų nepersikelia: juos reikia perkompiliuoti, dažnai ir perrašyti.

Nuo 26.1 Minecraft kodas nebeobfuskuotas, tad jį skaityti ir modinti lengviau. Senos (1.21 ir ankstesnės) pamokos dažnai nebetinka.

## Trys keliai

| | Fabric 26.3 (paruošta) | NeoForge 1.21.1 | Paper 26.3 |
|---|---|---|---|
| Ką žaidėjas diegiasi | Nieko, kol modai tik serverio pusės | Tą patį modpacką kaip serveris | Nieko |
| Tinka | Savo mechanikoms, vanilla+ | Dideliems turinio modams | Pluginams, mini žaidimams, daug žaidėjų |
| Riba | Nėra Create, Cobblemon ar Origins | Nėra Origins; sunkesnis serveris, visų modai turi sutapti | Nauji blokai ir daiktai tik per apėjimus |

## Ką galime pasidaryti patys

| Idėja | Sudėtingumas | Klientui reikia modo? |
|---|---|---|
| Komandos, žinutės, taisyklės, teleportai | Lengva | Ne |
| Receptai, grobis, pasiekimai (datapack) | Lengva | Ne |
| Mobų stiprumas, bosų kovos, įvykiai | Vidutinė | Ne |
| Ekonomika, užduotys, klasės, lygiai | Vidutinė | Ne |
| Pasaulio generavimas, biomai, struktūros | Vidutinė | Ne, jei naudojami vanilla blokai |
| Nauji daiktai ir blokai per Polymer | Vidutinė | Ne, bet savoms tekstūroms reikia resource packo |
| Nauji mobai su savo modeliais ir animacijomis | Sunku | Paprastai taip |
| Nauji ekranai, šešėliai, klavišai | Sunku | Taip |
| Nauja dimensija su sava mechanika | Sunku | Priklauso nuo turinio |

[Polymer](https://modrinth.com/mod/polymer) leidžia serverio modui turėti naują turinį vanilla klientams, bet svetimų modų automatiškai nekonvertuoja. [Filament](https://modrinth.com/mod/filament) leidžia daiktus ir blokus aprašyti JSON failais, be kodo.

## Ką daro kiti

Atsisiuntimai rodo populiarumą apskritai, ne vien serveriuose.

- **Vanilla+**: tas pats žaidimas, tik turtingesnis. Terralith (26 mln.), Dungeons and Taverns (23 mln.), Towns and Towers (20 mln.), Tectonic (19 mln.). Visi yra 26.3 ir veikia serverio pusėje.
- **Pokémon**: Cobblemon (38 mln.), modpackai Cobblemon Official (12 mln.) ir COBBLEVERSE (8 mln.). 1.21.1.
- **Mechanizmai ir gamyklos**: Create (29 mln.). 1.21.1.
- **RPG su istorija ir užduotimis**: Prominence II, Homestead, Aged.
- **Išgyvenimas ir siaubas**: Zombie Invade 100 Days (16 mln.), Cave Horror Project.
- **Socialiniai ir mini žaidimai**: Harpy Express (žmogžudystė traukinyje), Lucky Block Challenge, BlockFront (šaudyklė).

## Naudingi modai mūsų 26.3 serveriui

Neįdiegti, nes tai jūsų pasirinkimas. Visi turi 26.3 Fabric versiją.

| Modas | Kam |
|---|---|
| Lithium, FerriteCore | Našumas |
| spark | Rasti, kas lėtina serverį |
| Chunky | Iš anksto sugeneruoti pasaulį |
| LuckPerms | Teisės |
| WorldEdit | Greita statyba |
| BlueMap | 3D žemėlapis naršyklėje |
| Simple Voice Chat | Balsas pagal atstumą (beta; modo reikia ir žaidėjui) |
| Geyser | Bedrock žaidėjai (beta) |

## Kur laikyti serverį

| Būdas | Tinka | Trūkumas |
|---|---|---|
| Savas kompiuteris | Kūrimui, žaidimui namuose | Veikia tik kai įjungtas |
| Savas kompiuteris + [Tailscale](https://tailscale.com/docs/solutions/set-up-minecraft) | Keliems draugams, privatu | Kiekvienas diegiasi Tailscale |
| Savas kompiuteris + [playit.gg](https://playit.gg/) | Draugams užtenka adreso | Srautas eina per trečią šalį |
| VPS arba Minecraft hostingas | Visą parą | Mokama; VPS reikia prižiūrėti |

Routerio portų atidaryti nerekomenduoju. `online-mode` ir `whitelist` palikite įjungtus.

## Rekomendacija

Pradėti nuo Fabric 26.3 ir savo serverio modo. Greitai matysis rezultatas, o draugams nieko nereikės diegtis. Jei norisi Create ar Cobblemon, versiją keiskime iškart, prieš statant pasaulį ir rašant daug kodo.

## Šaltiniai ir ribos

- [Modrinth API](https://docs.modrinth.com/), [Fabric 26.3](https://fabricmc.net/2026/09/15/263.html), [Fabric 26.1](https://fabricmc.net/2026/03/14/261.html), [NeoForge 26.1](https://neoforged.net/news/26.1release/), [Paper](https://docs.papermc.io/paper/getting-started)
- Jei serveris bus viešas ar mokamas, perskaitykite [Mojang naudojimo taisykles](https://www.minecraft.net/en-us/usage-guidelines). Jų puslapis tyrimo metu neatsidarė, todėl taisyklių čia neperpasakoju.
- Hostingo kainų netikrinau.
