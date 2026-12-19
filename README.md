# Ulepszenia 2.6.1

Plugin Paper 1.21.4 (Java 21): ulepszanie sprzętu z kategoriami (poziomy ★11–★25), edytorem w GUI,
placeholderami PlaceholderAPI i opcjonalną grafiką menu z paczki zasobów. Wymaga Vault + pluginu ekonomii.

```
mvn clean package   ->  target/Ulepszenia-2.6.1.jar
```

## Instalacja
1. Skasuj stary folder `plugins/Ulepszenia`, wgraj jar, zrestartuj serwer.
2. Paczka zasobów `Ulepszenia-ResourcePack.zip` (SHA1 `51caeb74d3a33ea198d8b3c14114b097d058410e`): wklej folder `assets/ulepszenia` do paczki serwera
   albo wrzuć zip pod bezpośredni link i wpisz `paczka.url`, `paczka.sha1` w `config.yml`.
3. `/au testpack` – daje 12 mieczy i otwiera menu z grafiką tylko dla Ciebie. Gdy działa: `/au grafika on`.

## Gracz
`/ulepsz` – **LPM** na kategorii = ulepszenie od razu (za cenę poziomu), **PPM** = podgląd wszystkich poziomów.
Po każdym ulepszeniu tytuł i wiadomość na ekranie; od poziomu `ogloszenia.od-poziomu` (domyślnie 16) widzą to wszyscy gracze.

## Ceny
Zestaw (głowa, napierśnik, spodnie, buty): ★11 = 2.5k$ ... ★21 = 8.4M$. Elytra = ceny zestawu +30%.
Miecz, siekiera, łopata: ★11 = 8.9k$ ... ★21 = 20M$ (pośrednie poziomy rosną równomiernie).

Poziomy ★22–★25 to szkic (nazwy Minotaura, Cerbera, Pegaza, Tytana; ceny ×2 na poziom, enchanty +2) - nazwy podmienisz komendą `/au nazwa`.

## Admin (`/au`, uprawnienie `ulepszenia.admin`)
`/au pomoc` – wszystkie komendy, `/au edytor` – edytor w GUI.

## Placeholdery (PlaceholderAPI)
| Placeholder | Znaczenie |
|---|---|
| `%ulepszenia_miecz%` | poziom miecza (też `siekiera`, `lopata`, `elytra`, `helm`, `napiersnik`, `spodnie`, `buty`) |
| `%ulepszenia_set%` | poziom seta (najniższy z noszonych części, 0 gdy brakuje części) |
| `%ulepszenia_set_czesci%` | ile części seta jest ulepszonych (0-4) |
| `%ulepszenia_miecz_nazwa%` / `_nazwa_plain` | nazwa poziomu z gradientem / bez kolorów |
| `%ulepszenia_miecz_max%` | maksymalny poziom kategorii |
