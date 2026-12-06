# Spotify Lyrics HUD

Mod na **Minecraft 1.21.4** (Fabric), który pokazuje aktualnie graną piosenkę ze Spotify, okładkę albumu oraz zsynchronizowany tekst (karaoke) w ładnym, zaokrąglonym okienku.

## Funkcje

- Wykrywanie piosenki ze Spotify (Windows – przez tytuł okna)
- Zsynchronizowany tekst z [lrclib.net](https://lrclib.net) + lepsze czyszczenie tytułów
- **Okładka albumu** (z iTunes) – kwadratowa, niezaokrąglona. Gdy brak – pusty kwadracik
- Motywy kolorystyczne + **własne kolory** (hex) z przezroczystością
- Offset synchronizacji z krokiem **50 ms** (można zmieniać: 25/50/100/250/500/1000 ms)
- Karaoke (podświetlanie śpiewanych liter)
- Pływające napisy (pojawiają się wyżej na ekranie)
- GUI ustawień **na środku ekranu**
- Przeciąganie HUD-a myszką
- Skalowanie, czcionki, pogrubienie, animacje

## Instalacja

1. Zainstaluj [Fabric Loader](https://fabricmc.net/use/) na Minecraft 1.21.4
2. Wrzuć `spotify-lyrics-hud-1.1.0.jar` do folderu `mods`
3. Uruchom grę

## Budowanie ze źródeł

```bash
./gradlew build
```

Gotowy JAR: `build/libs/spotify-lyrics-hud-1.1.0.jar`

## Sterowanie

| Klawisz | Akcja                    |
|---------|--------------------------|
| **K**   | Otwórz ustawienia        |
| **J**   | Resync tekstu (od nowa)  |

## Wymagania

- Minecraft **1.21.4**
- Fabric API
- **Windows** (wykrywanie Spotify przez tytuł okna)

## Licencja

MIT
