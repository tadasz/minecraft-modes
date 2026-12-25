# Ispanų kalba (`ispanu`)

Survival, kuriame ispaniški žodžiai duoda galių. Skirta lietuviškai kalbančiam pradedančiajam (A1).

## Sutarta su užsakovais

1. Žaidėjas mato daiktą (pvz., medį), įveda jo pavadinimą ispaniškai ir 30 sekundžių gauna daugiau to resurso.
2. Jei tai priešas, taip pat sustiprėja jo ginklas.
3. Naujas arba kartotinas žodis duoda **10×**, jau gerai mokamas – **3×**.
4. Artikelių nereikalauti, bet po truputį rodyti (`el árbol`).

## Pasiūlyta užsakovams, prieštaravimų nebuvo

- Kartojimas: po 10 minučių, kitą dieną, po 3 dienų, po savaitės; suklydus – greičiau.
- Užuominų vis mažiau: visas žodis perrašymui → `á____` → tik lietuviškas žodis. Sakiniai vėliau.
- Klaidos nebaudžiamos. `arbol` priimamas, bet parodoma `árbol`.
- Artikelis visada rodomas; parašius teisingai – nedidelė papildoma premija.
- Priešas 5 sekundėms sustingsta, kad žaidėjas spėtų parašyti.
- Žodžių knyga: kas išmokta, ką kartoti.
- Papildomas žodžių sąrašas, kurį lengva pildyti be programavimo.
- Pirmoje versijoje apie 100 žodžių: blokai, gyvūnai, priešai, maistas, įrankiai.
- Vėliau: bosas, žaidimas dviese, tarimo garsai, sakiniai.

## Kaip veikia pirma versija

1. Žaidėjas pažiūri į daiktą. Virš įrankių juostos atsiranda, pvz., `medis = el árbol  (10×)`.
2. Pokalbyje (T) parašo žodį. Atsakymas lieka privatus, kiti jo nemato. Pasaulio žodis, parašytas vienas be užuominos (pvz., `zombie`), taip pat nerodomas kitiems. Užuomina galioja 30 s ir nusisukus, todėl praėjusi karvė nesutrukdo.
3. Viršuje atsiranda juosta su daugikliu ir likusiomis sekundėmis.

| Padėtis | Ką rodo | Daugiklis |
|---|---|---|
| Naujas žodis | visą žodį perrašymui | 10× |
| Laikas kartoti, 1-as kartas | `el á _ _ _ _` | 10× |
| Laikas kartoti, vėliau | tik lietuvišką žodį | 10× |
| Kartoti dar anksti | tą pačią užuominą | 3×, tam pačiam žodžiui kas 5 min. |
| Atsakymas ką tik parodytas | visą žodį | 3× |

- **Kartojimas:** po 10 min., kitą dieną, po 3, 7, 16 ir 35 dienų. Diena prasideda 4 val. ryto, tad vakare išmoktą žodį jau galima kartoti kitą rytą.
- **Pagalba:** `?` arba `nežinau`. Pirma parodoma pirma raidė, paskui visas žodis. Klaida veikia taip pat. Parodžius visą žodį, jis grįžta po 10 min.
- **Priešai:** pirmą kartą pamatytas priešas sustingsta 5 s. Kitą galima sustingdyti po 45 s, tas pats antrą kartą nestingsta, smūgis iškart atsildo. Bonusas stiprina ginklą ir to priešo grobį.
- **Be grobio:** stalas, katė, duona rankoje ir pan. duoda patirties taškų. Jų klausiama tik tada, kai žodis naujas arba kartotinas.
- **Klausimai:** maždaug kas 4 min., kai saugu, klausiamas kartotinas arba mokyklos žodis. Neatsakius nieko nenutinka, po dviejų praleistų klausiama rečiau. Už mokyklos žodį – patirtis ir aukso grynuolis. Už pasaulio žodį 10× palaukia pirmo tinkamo bloko ar smūgio.
- **Atlaidumas:** nesvarbu didžiosios raidės, kirčiai, artikelis, daugiskaita; ilgesniame žodyje leidžiama viena ar dvi klaidelės. `n` vietoj `ñ` priimama, bet `ñ` parodoma raudonai. Kitas sąrašo žodis (`pala` vietoj `palo`) visada klaidingas.

### Apsaugos

- Žaidėjo padėtas blokas nedauginamas, net jei jį pastumia stūmoklis, jis nukrinta ar yra nužievinamas. Medis iš pasodinto sodinuko tikras. Derlius dauginamas tik prinokęs.
- Skrynios, statinės ir visi blokai su turiniu nedauginami. Gyvūno balnas ar priešo ginklas taip pat.
- Per anksti kartojamas žodis tvarkaraščio nekeičia, o 3× duoda ne dažniau kaip kas 5 min.

### Komandos

| Komanda | Kam | Ką daro |
|---|---|---|
| `/zodziai` arba klavišas G | visiems | žodžių knyga: suvestinė, kartoti, moku, mokausi, sunkūs |
| `/zodziai tekstu` | visiems | ta pati knyga pokalbyje, jei langas neatsidaro |
| `/klausk` | visiems | iškart užduoda klausimą, jei yra ką kartoti |
| `/ispanu ataskaita [vardas]` | administratoriui ir konsolei | trumpa pažangos ataskaita, ir neprisijungusių žaidėjų |
| `/ispanu perkrauti` | administratoriui ir konsolei | perskaito mokyklos žodžius, parodo klaidingas eilutes |

### Mokyklos žodžiai

Failas atsiranda pirmą kartą paleidus serverį: `servers/ispanu/config/ispanu/mokyklos-zodziai.txt`. Jį galima keisti bet kuria teksto programa:

```
# Šeima
la hermana = sesuo
el móvil / el celular = mobilusis telefonas
hola = labas
```

Po pakeitimo – `/ispanu perkrauti`. Pradžioje ten įrašomi pavyzdžiai, juos galima ištrinti. Šio failo į git nedėk: į projektą įtrauktas tik pavyzdys `mokyklos-zodziai-pavyzdys.txt`. Pakeitus tik vertimą, pažanga lieka.

### Failai

- Visi keičiami skaičiai (daugikliai, laikai, taškai): `Settings.java`. Kaip keisti: [vadovas](../vadovai/ispanu.md).
- Pasaulio žodžiai su taikiniais: `mod/ispanu/src/main/resources/ispanu/zodziai.txt`. Pakeitus reikia iš naujo įdiegti. Neteisingas taikinys sustabdo testus.
- Pažanga: `world/ispanu/<žaidėjo UUID>.json`, įrašoma iškart po atsakymo. Patenka į `scripts/backup.sh` kopiją.
- Žodžiai, giminė ir vertimai 2026-12-25 sutikrinti su Wiktionary. Išimtis – `kirtiklis`: ispaniškas `pico` patikrintas, bet lietuviško žodžio žodynuose neradome, jis paimtas iš žaidimų vertimų. „Creeper“ vadinamas `el monstruo`, „enderman“ – `el gigante`: tai mūsų pasirinkti kasdieniai žodžiai, ne oficialūs pavadinimai.

### Ką patikrinti gali tik tikras žaidėjas

- Ar užuomina įskaitoma, ar ji netrukdo statant, ar matosi rašant pokalbyje.
- Ar 5 s užtenka parašyti priešo žodį ir ar 10× ginklas nedaro kovų per lengvų.
- Ar klausimai kas 4 min. neerzina.
- Ar klavišas G atidaro meniu ir ar knygos langas patogus.

## Techninės pastabos

- Vanilla klientas, žaidėjams nieko diegtis nereikia.
- Vadovėlių tekstų ir žodynų nekopijuoti. Asmeniniai žodžių sąrašai į git nededami.
- Ispanijos ispanų kalba, kiti variantai priimami kaip sinonimai.
