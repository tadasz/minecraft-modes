# Raidžių ratas (`raides`)

Survival lenktynės: laimi tas, kas pirmas suranda 15 deimantų. Vanilla klientas, žaidėjams nieko diegtis nereikia.

## Sutarta su užsakovais

1. Kas 3 minutes ekrane sukasi anglų abėcėlės raidės (A–Z) ir sustoja ties viena. Visos raidės vienodai tikėtinos, taip pat ir X. Visiems žaidėjams iškrinta ta pati raidė.
2. Kai ratas sustoja, žaidėjai turi **10 sekundžių** susirasti saugų bloką. Perbėgti į kitą chunką leidžiama.
3. Po 10 s chunke, kuriame tuo metu stovi kiekvienas žaidėjas, dingsta visi blokai virš jo ir po juo, kurių pavadinimas **neprasideda** ta raide. Pvz., iškritus I geležis (Iron) lieka, iškritus A – dingsta.
4. Lyginama pilno angliško pavadinimo pirma raidė, be išimčių: „Deepslate Iron Ore“ yra D, ne I.
5. Bedrock irgi dingsta, jei neatitinka raidės. Galima iškristi į void, mirti ir viską prarasti. Kritimo žala įprasta.
6. Skrynios nedingsta.
7. Vanduo ir lava dingimo metu bėga laisvai.
8. Po **20 sekundžių** chunkas grįžta tiksliai toks, koks buvo: visi blokai, jų būsenos ir turinys. Skysčiai, subėgę į duobę, dingsta.
9. Jei žaidėjas grįžimo metu yra duobėje, jis perkeliamas ant žemės paviršiaus, kad neuždustų. Nukritusiam į void nepadedama.

## Paleidimas ir komandos

Kaip pačiam keisti režimą: [vadovas](../vadovai/raides.md).

`scripts/deploy.sh raides`, tada `scripts/start.sh raides` (portas 25566). Geriausia pradėti naujame pasaulyje.

| Komanda | Kas gali | Ką daro |
|---|---|---|
| `/raides`, `/raides status` | visi | būsena ir deimantų rezultatai |
| `/raides start` | operatoriai | pradeda žaidimą, pirmas ratas po 3 min |
| `/raides stop` | operatoriai | sustabdo; dingę chunkai grįžta iškart |
| `/raides ratas` | operatoriai | suka ratą dabar |
| `/raides raide D` | operatoriai | suka ratą dabar, iškrinta nurodyta raidė |
| `/raides raide D <x> <z>` | operatoriai | tas pats, bet dingsta ir chunkas ties nurodytomis koordinatėmis (galima bandyti be žaidėjų) |
| `/raides set <nustatymas> <skaičius>` | operatoriai | `period` 180, `spin` 5, `countdown` 10, `gone` 20 (sekundės), `diamonds` 15 |
| `/raides set pradiniai` | operatoriai | grąžina pradines reikšmes |

`ratas` ir `raide` veikia ir nepradėjus žaidimo. Pradinės reikšmės yra `Nustatymai.java`; į `config/raides.json` rašoma tik tai, kas pakeista komanda. `period` skaičiuojamas nuo rato pradžios iki kito rato pradžios.

## Pasirinkimai

**Raidės**

- „Block of Iron“ yra B, „Block of Diamond“ – B, nes lyginamas pilnas pavadinimas. Vanduo (Water) – W, lava – L.
- Užpiltas vandeniu blokas vertinamas pagal bloko, ne vandens pavadinimą.

**Kas nedingsta**

- Visi blokai, kuriuose gali būti daiktų, net jei tušti: skrynios, Ender skrynios, statinės, krosnys, piltuvai, shulker dėžės, lentynos, laužai, lecternai ir pan. Jų turinys lieka gyvas: kas per 20 s paimta ar įdėta, taip ir lieka.
- Per 20 s sugriauta skrynia grįžta tuščia (daiktai jau iškrito).

**Deimantai ir dublikavimas**

- Skaičiuojami deimantai žaidėjo inventoriuje; deimantų blokas = 9. Mirus ir juos praradus, rezultatas sumažėja. Deimantai skryniose ir deimantų rūdos blokai nesiskaito.
- Deimantai, turėti paspaudus `start`, nesiskaito. Kūrybos režimo žaidėjai laimėti negali.
- Per 20 s likusius blokus kasti galima, ir grobis yra tikras (D raunde – ir deimantų rūda). Atkurtas toks blokas atrodo kaip buvęs, bet pažymimas „jau iškastu“: antrą kartą nieko neduoda ir stūmokliu nejuda. Todėl ta pati rūda dukart neužskaitoma. Žymos išlieka perkrovus serverį.
- Per 20 s duobėje pastatyti blokai dingsta. Jei tai buvo skrynia, jos turinys iškrinta chunko paviršiuje.

**Skysčiai ir fizika**

- Iš gretimų chunkų vanduo ir lava į duobę bėga laisvai. Iš dingusio chunko į nepaliestus gretimus neišteka, todėl aplinkui nieko neužlieja.
- Dingusiame chunke likęs smėlis, žvyras ir pan. kabo ore, nekrenta: „saugus“ blokas lieka saugus.
- Durys, lovos, fakelai grįžta be iškritusių daiktų. Paveikslai ir rėmeliai palaukia, kol grįš siena.
- Mobams nepadedama: jie krenta ir gali uždusti.

**Žaidėjai**

- Dingsta visų prisijungusių žaidėjų chunkai, išskyrus stebėtojus ir mirusius. Du žaidėjai viename chunke – viena kopija.
- Grįžtant blokams iškeliamas tas, kas yra žemiau paviršiaus. Kas visas 20 s išstovėjo savo vietoje ant likusio bloko (pvz., oloje), paliekamas ten.
- Keliama į artimiausią saugią to paties chunko vietą, vengiant lavos ir medžių viršūnių. Netheryje – į laisvą vietą po lubomis.
- Jei žaidėjas atsijungė duobėje ir prisijungia jau atkurtoje žemėje, taip pat iškeliamas.
- Kol serveryje nėra žaidėjų, laikas iki rato nebėga.

## Kaip veikia

- `VanishEngine` prieš šalindamas įrašo viso chunko kopiją į `world/raides/dinge_chunkai/`. Kopija ištrinama tik tada, kai atkurtas chunkas įrašytas į pasaulį. Po nulūžimo chunkai atkuriami paleidžiant, tvarkingai stabdant – prieš išsaugant.
- `BulkEdit` keičia blokus tiesiai sekcijose, o klientams siunčia visą chunką. Keičiant po vieną bloką serveris sustodavo iki 0,3 s.
- Mixinai (`mixin/`) stabdo blokų tikus dingusiame chunke, laiko skysčius jo ribose ir saugo „jau iškastus“ blokus.

Išmatuota (M1 Pro, 2026-12-25; tikas = 50 ms):

| Kas | Laikas |
|---|---|
| Pilnas chunkas, 98 304 blokai: dingimas | 6–12 ms |
| Pilnas chunkas: atkūrimas | 25–40 ms |
| Tikras pasaulis, ~32 500 blokų: dingimas / atkūrimas | 38–120 / 17–23 ms |
| Vandenynas, vanduo bėga į duobę | vidutiniškai 2 ms per tiką, P99 27 ms |

Pats pirmas raundas po paleidimo lėtesnis (iki ~100 ms chunkui), todėl galimas vienas trumpas trūktelėjimas. Skaičiai – vienam chunkui; keli chunkai sumuojasi.

## Dar nepatikrinta tikru klientu

- Kaip atrodo ratas, garsai, laiko juosta ir ar viso chunko persiuntimas nemirkteli.
- Ar šviesa po dingimo ir atkūrimo kliente teisinga.
- Ar krentant ir iškeliant žaidėjo „netampo“.
