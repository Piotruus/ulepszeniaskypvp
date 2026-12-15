# Ulepszenia 2.0

Plugin Spigot/Paper (1.20+, Java 17): ulepszanie sprzętu z **kategoriami**, **szansami 50/75/100%**,
**podglądem poziomów** i **edytorem w GUI**. Wymaga Vault + pluginu ekonomii.

```
mvn clean package   ->  target/Ulepszenia-2.0.0.jar
```

## Gracz
- `/ulepsz` – menu (54 sloty). Domyślnie: hełm 20, napierśnik 21, spodnie 22, buty 23, elytra 24, miecz 30, łopata 31, siekiera 32.
- **LPM** na kategorii – menu wyboru szansy (50% / 75% / 100%, cena zależy od szansy).
- **PPM** na kategorii – podgląd wszystkich poziomów (układ od slotu 10, strony po 28).

## Admin (`/adminulepszenia` = `/au`, uprawnienie `ulepszenia.admin`)
`/au pomoc` pokazuje wszystkie komendy. `/au edytor` otwiera edytor w GUI.

Kategoria rozpoznaje przedmioty po **klasie** itemu trzymanego w ręce (DIAMOND_SWORD -> SWORD, więc obejmuje każdy miecz)
albo **dokładnie** po materiale (`/au kategoria <nazwa> tryb dokladnie`).

## Zasady
- Poziom jest zapisany w przedmiocie (PDC): zniknie -> od nowa, enderchest -> zachowuje.
- Enchant = baza + krok × (poziom − 1). Baza i krok per kategoria.
- Cena opcji szansy = cena poziomu × mnożnik (domyślnie 50% ×0.5, 75% ×0.8, 100% ×1.0).
- Dane: `kategorie.yml` (edytowane komendami/GUI), wiadomości i ogłoszenia: `config.yml`.
