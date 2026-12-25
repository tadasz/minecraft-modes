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

## Techninės pastabos

- Chunko kopija turi išlikti ir serveriui nulūžus per tas 20 s (saugoti diske, atkurti paleidžiant).
- Pagalvoti: du žaidėjai tame pačiame chunke; skysčiai, nutekėję į gretimus chunkus; krintantys blokai; kitų blokų su turiniu (krosnių, statinių) daiktai neturi pasidauginti ar dingti; dviejų blokų dydžio blokai (durys, lovos); žaidėjo per 20 s pastatyti blokai ir iš likusių blokų iškasti ištekliai (dublikavimas).
- Neaišku, ar „skrynios“ apima statines ir kitas talpyklas. Numatyta: visi blokai su daiktais viduje nedingsta.
- Reikia komandų žaidimui pradėti ir sustabdyti, taip pat laikų nustatymų.
