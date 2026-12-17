# Ulepszenia 2.3.1

Plugin Paper 1.21.4 (Java 21): ulepszanie sprzętu z kategoriami, szansami 50/75/100%, podglądem poziomów,
edytorem w GUI, placeholderami PlaceholderAPI i opcjonalną grafiką menu z paczki zasobów.
Wymaga Vault + pluginu ekonomii. PlaceholderAPI jest opcjonalne.

```
mvn clean package   ->  target/Ulepszenia-2.3.1.jar
```

## Instalacja (ważne)
1. Skasuj stary folder `plugins/Ulepszenia` (nowe dane: poziomy 11-16, itemmodel mieczy).
2. Wgraj jar, zrestartuj serwer.
3. Paczka zasobów (`Ulepszenia-ResourcePack.zip`, SHA1 `9bfc6c762f8ef24d96231f0a9a1345ed39366c43`), jedna z opcji:
   - wklej folder `assets/ulepszenia` do istniejącej paczki serwera (bez konfliktów), albo
   - wrzuć zip pod bezpośredni link, wpisz w `config.yml` `paczka.url`, `paczka.sha1`, `paczka.wyslij-przy-wejsciu: true`
     (plugin wyśle ją obok innej paczki serwera).
4. `/au testpack` - daje miecze i otwiera menu z grafiką tylko dla Ciebie (sprawdza, czy paczka działa).
5. Gdy działa: `/au grafika on`.

Test samej paczki w grze (klient 1.21.4+): `/give @s netherite_sword[item_model="ulepszenia:miecz_ares"]` = czerwony miecz.

## Gracz
- `/ulepsz` – menu. **LPM** = wybór szansy (50/75/100%), **PPM** = podgląd poziomów (od slotu 10).

## Admin (`/au`, uprawnienie `ulepszenia.admin`)
`/au pomoc` – wszystkie komendy, `/au edytor` – edytor w GUI.

## Placeholdery (PlaceholderAPI)
| Placeholder | Znaczenie |
|---|---|
| `%ulepszenia_miecz%` | poziom miecza (też `siekiera`, `lopata`, `elytra`, `helm`, `napiersnik`, `spodnie`, `buty`) |
| `%ulepszenia_set%` | poziom seta (najniższy z noszonych części, 0 gdy brakuje części) |
| `%ulepszenia_set_czesci%` | ile części seta jest ulepszonych (0-4) |
| `%ulepszenia_miecz_nazwa%` | nazwa poziomu z gradientem (np. Miecz Aresa) |
| `%ulepszenia_miecz_nazwa_plain%` | to samo bez kolorów |
| `%ulepszenia_miecz_max%` | maksymalny poziom kategorii |

Przykład do tabu/nametaga: `⚔%ulepszenia_miecz% 🛡%ulepszenia_set%`.
