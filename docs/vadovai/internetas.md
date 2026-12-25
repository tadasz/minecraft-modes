# Kaip prisijungti per internetą

Paprasčiausia – [playit.gg](https://playit.gg/). Nereikia keisti routerio, o žaidėjams nieko papildomai diegti nereikia.

1. Paleisk serverį, pvz. `scripts/start.sh survival`.
2. Tame pačiame kompiuteryje įsidiek playit iš [oficialaus puslapio](https://playit.gg/download) ir paleisk.
3. Atidaryk programos parodytą nuorodą ir susiek kompiuterį su savo paskyra.
4. Skiltyje **Tunnels** pasirink kompiuterį ir **Minecraft Java**, patikrink portą, spausk **Create tunnel**.
5. Nukopijuok gautą adresą ir duok draugams. Jį jie įrašo Minecraft: **Multiplayer → Add Server**.

Kiekvienam režimui reikia atskiro tunelio:

| Režimas | Portas |
|---|---|
| survival | 25565 |
| raides | 25566 |
| ldk | 25567 |
| jura | 25568 |
| ispanu | 25569 |

Kompiuteris, serveris ir playit turi veikti, kol žaidžiate.

## Saugumas

- **Neišjunk whitelist.** Leisk tik pažįstamus: konsolėje `whitelist add Vardas`.
- `online-mode` turi likti `true`, kitaip kiti galėtų apsimesti tavo draugais.
- `op` duok tik tiems, kuriais visiškai pasitiki.
- Adreso neskelbk viešai ir nedėk į šią repozitoriją.
- Prieš kviesdamas daugiau žmonių pasidaryk kopiją: `scripts/backup.sh survival`.

## Jei reikia visiems ir visą parą

Tada geriau nuomotas serveris, kuriame galima įdėti savo Fabric modus. Jei serveris bus atviras nepažįstamiems, reikės apsaugos nuo griovimo, atsarginių kopijų ir prižiūrėtojų.
