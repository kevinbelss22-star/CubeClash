# Cube Clash – Android 0.2.0

Eigenständiges natives Android-Spiel im farbenfrohen Voxel-Fantasy-Stil.

## Neu in Version 0.2.0
- Neue originale Ladeillustration mit Voxel-Abenteurern, animiertem Würfel, Partikeln und Ladeleiste.
- Separate leuchtende Sky-Island-Lobbywelt und schwebendes Miniaturmodell des Stadions **Ausbildungs Lager**.
- Kleinerer Kampfbutton mit bewusst freien Flächen links und rechts.
- Startprofil: Level 1, 0/100 XP, 10.000 Gold, 250 Rubine und 0 Siege.
- Navigation: Start, Karten, Clans, Shop, Event. Start bleibt auf dem ersten Reiter.
- Wechsel Start/Karten durch Antippen oder Wischen, flüssige horizontale Slide-Animation.
- Leere Deck- und Sammlungsvorbereitung (8 Deckplätze als vorläufiges Layout).
- Clans, Shop, Event, Kämpfen und Einstellungen bleiben ohne Funktion.

## Build
GitHub Actions kompiliert den Java-Quellcode mit Gradle 8.9 und SDK 35. Die drei neuen Originalgrafiken befinden sich als WebP in den Android-Ressourcen. Alle Bilder sind offline verfügbar; keine Internetberechtigung.

Der CI-Test installiert die APK im API-35-Emulator, prüft den Start, den Wechsel auf Karten und den Rückwechsel per Wischgeste. APK und Testaufnahmen werden als separate Artefakte bereitgestellt. Kompatibilitäts- und Startdiagnose aus 0.1.1 bleiben erhalten.
