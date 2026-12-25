# LDK ir grybavimas (`ldk`)

Vienas pasaulis: žaidi Lietuvos Didžiosios Kunigaikštystės laikais, renki grybus ir uogas ir mokaisi Lietuvos istorijos.

## Sutarta su užsakovais

- LDK ir grybavimo režimai sujungti į vieną.
- Grybavimas: eini per mišką ir renki įvairius grybus ir uogas.
- LDK: žaidi ir mokaisi Lietuvos istorijos iš LDK laikų.

Nori ką nors pakeisti? [Vadovas pradedančiajam](../vadovai/ldk.md).

## Kas veikia (pirma versija)

- **Pradžia.** Pirmą kartą paleidus serverį, artimiausiame miške pastatoma medinės sienos juosiama gyvenvietė: menė, plytinis bokštas, turgus, Jogailos palapinė, tvenkinys, du namai su lovomis. Čia ir pradinis taškas. Žaidėjas gauna Gamtininko knygą, kompasą (rodo į gyvenvietę) ir duonos.
- **Grybavimas.** 8 gėrybės: baravykas, voveraitė, raudonviršis, raudonoji musmirė (nuodinga), žalsvoji musmirė (labai nuodinga), mėlynės, bruknės, spanguolės (pelkėse ir senose taigose). Skinama dešiniu klavišu arba nulaužiant. Pirmas derlius sudygsta su pasauliu, vėliau ataugama netoli žaidėjų, per lietų – tris kartus dažniau.
- **Rinkinys.** Gamtininko knyga arba `/ldk rinkinys`. Už visas 8 rūšis – 16 grašių.
- **Turgus.** Ona (išgalvota) įprastame prekybos lange superka gėrybes už grašius ir parduoda duoną, deglus, ryšulį (bundle), geležinius įrankius, skydą, balną. Nuodingų grybų nesuperka.
- **Istorija.** Keturios užduotys iš eilės: pasakojimas, darbas, klausimas, atlygis. Atsakius iš pirmo karto – 3 grašiais daugiau; suklydus gaunama užuomina ir galima bandyti vėl. Kiekvieno žaidėjo pažanga atskira.

| Veikėjas | Tema | Darbas | Dovana |
|---|---|---|---|
| Mindaugas | krikštas 1251, karūna 1253 | 3 baravykai | karūnos kopija |
| Gediminas | laiškai, Vilnius 1323, geležinio vilko **legenda** | turguje uždirbti 6 grašius | knyga apie laiškus |
| Vytautas | Astravos sutartis 1392, Trakai | rasti 5 rūšis | skydas |
| Jogaila | Žalgirio mūšis 1410 | 10 uogų | kalavijas |

Įspėjimas, kad žaidimo grybai nėra vadovas tikram miškui, rodomas prisijungus, ant kiekvieno grybo, Gamtininko knygoje ir lentelėje prie vartų.

Komandos: `/ldk` (pagalba ir dabartinė užduotis), `/ldk rinkinys`. Administratoriui: `/ldk busena`, `/ldk atkurti` (iš naujo pastato veikėjus). `/ldk priimti`, `pasakojimas`, `klausimas`, `atsakyti <1–3>` kviečia dialogų mygtukai.

## Kaip tai padaryta

- Vanilla klientas, modo diegtis nereikia. [Polymer](https://modrinth.com/mod/polymer) 0.18.8+26.3 (LGPLv3) naujus daiktus ir augalus klientui parodo kaip vanilla su mūsų modeliais. Versija nurodyta dviejose vietose: `mod/ldk/build.gradle` ir `mod/ldk/server-mods.txt`.
- **Resource packas** siunčiamas prisijungiant tuo pačiu žaidimo portu ir tuo adresu, kurį žaidėjas įvedė, tad vietiniame tinkle nieko papildomai atidaryti nereikia. Polymer tai pagal nutylėjimą išjungia, todėl modas pirmą kartą sukuria `config/polymer/auto-host.json`. Packas neprivalomas: atsisakęs žaidėjas prisijungia, bet gauna įspėjimą ir mato netinkamus vaizdus.
- Veikėjai – vanilla manekenai (`mannequin`) su išvaizda iš resource packo. Dingę atkuriami automatiškai, kai šalia yra žaidėjas.
- Augalams naudojamos visos 8 prieinamos Polymer `PLANT` (sodinukų) būsenos; devintai rūšiai būtų imamos `BIOME_PLANT` (15).
- Duomenys: `world/data/ldk/duomenys.dat`. Ištrynus vien šį failą, gyvenvietė būtų statoma iš naujo.
- Turinys – gėrybės, prekės, užduotys, veikėjai, skaičiai – yra JSON failuose `mod/ldk/src/main/resources/ldk_turinys/`. Klaidas `Irasas` praneša lietuviškai paleidžiant serverį.
- Modelių JSON pagal `gerybes.json` sukuria `Turinys.modeliai()`; naujai gėrybei užtenka įrašo ir PNG.
- Naujame miške gėrybes sodina `GerybiuFeature` (vienas būrelis maždaug 4 gabaluose), vėliau – `Dygimas`.
- Visos tekstūros nupieštos šiam projektui (`mod/ldk/tools/teksturos.py`), svetimų paveikslėlių nėra. Joms galioja viso projekto licencija. Polymer į repozitoriją neįdėtas: jį atsisiunčia skriptai.

## Istorijos šaltiniai

Tikrinta 2026-12-25. VLE – Visuotinė lietuvių enciklopedija.

| Teiginys | Šaltinis |
|---|---|
| Mindaugas: krikštas 1251, karūnavimas 1253 (Inocentas IV, Morta), vienintelis karalius, nužudytas 1263 | [VLE: Mindaugas](https://www.vle.lt/straipsnis/mindaugas/), [Mindaugo krikštas](https://www.vle.lt/straipsnis/mindaugo-krikstas/) |
| Gediminas valdė 1316–1341, kvietė pirklius ir amatininkus | [VLE: Gediminas](https://www.vle.lt/straipsnis/gediminas/) |
| 1323-01-25 laiške pirmą kartą paminėtas Vilnius; išliko 6 laiškų nuorašai; lotynų kalba | [VLE: Gedimino laiškai](https://www.vle.lt/straipsnis/gedimino-laiskai/) |
| Geležinis vilkas ir Lizdeika – **legenda** | [VLE: Lizdeika](https://www.vle.lt/straipsnis/lizdeika/) |
| Vytautas: Astravos sutartis 1392, neįvykusi karūnacija ir mirtis Trakuose 1430 | [VLE: Vytautas Didysis](https://www.vle.lt/straipsnis/vytautas-didysis/), [Astravos sutartis](https://www.vle.lt/straipsnis/astravos-sutartis/) |
| Vytautas užbaigė Trakų Salos pilį | [Lituanistika: Trakų salos pilis](https://www.lituanistika.lt/content/58304) |
| Žalgirio mūšis 1410-07-15: eiga, vadai, Ulricho von Jungingeno žūtis | [VLE: Žalgirio mūšis](https://www.vle.lt/straipsnis/zalgirio-musis/) |
| Torunės taika: Žemaitija grąžinta iki Vytauto ir Jogailos gyvos galvos | [VLE: Torunės taika](https://www.vle.lt/straipsnis/torunes-taika/) |
| Prahos grašiai XIV–XV a. cirkuliavo LDK | [VLE: Lietuvos pinigai](https://www.vle.lt/straipsnis/lietuvos-pinigai/) |

- VLE Vytauto straipsnyje Torunės taika datuota 1410, bet Žalgirio mūšio straipsnyje ir kitur – 1411-02-01. Žaidime naudojama 1411.
- Salos pilies statybos pradžios šaltiniai datuoja skirtingai, todėl žaidime datos nėra.
- Veikėjų kalba, išvaizda, darbai ir dovanos išgalvoti; faktai – tik pasakojimuose ir atsakymuose. Pastatai nėra tikrų pilių kopijos.
- Grybų aprašymai bendro pobūdžio ir su mikologijos šaltiniais atskirai netikrinti.

## Ką patikrinti su tikru klientu

Testai dengia rinkimą, nuodus, prekybą, visą užduočių grandinę, duomenų išlikimą, dygimą ir gyvenvietę. Tikras vanilla klientas prie serverio jau prisijungė ir žaidė be serverio klaidų, bet vaizdas dar neaprašytas. Reikia patikrinti:

- ar resource packas įsijungia ir ar gerai atrodo grybai, daiktai bei veikėjų išvaizda;
- ar patogūs dialogai: teksto plotis, mygtukai, ar nerodomas papildomas komandos patvirtinimas;
- prekybos langas (ar pasiūlymą įjungia tik tinkama prekė), ar skinant nemirga augalas;
- grybo valgymas iš rankos ir apsinuodijimas;
- ar vienas paspaudimas ant veikėjo atveria vieną langą;
- ar pirmą kartą atsiduriama gyvenvietėje prie vartų ir ar be reikalo nerodomas resource packo įspėjimas;
- ar tikri medžių sodinukai neatrodo kaip grybai (Polymer pasiskolina jų antrąją augimo stadiją);
- ar gyvenvietės pakraštyje neliko pusiau nukirstų medžių;
- ar gėrybių ne per daug ir ne per mažai, ar tinka kainos.

## Pasiūlyta, dar nepatvirtinta

- Daugiau temų: Kęstutis ir Algirdas, Barbora Radvilaitė, Lietuvos Statutas, Liublino unija.
- Virimas: grybų sriuba, džiovinti grybai, uogienė.
- Tikra Trakų salos pilis kaip kelionės tikslas.
