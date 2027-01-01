# Cube Clash – Android 0.3.0

Eigenständiges natives Android-Spiel im farbenfrohen Voxel-Fantasy-Stil.

## Neu in Version 0.3.0
- 12 eigenständige Karten für das Ausbildungslager, individuelle Voxel-Artworks und drei Seltenheiten.
- Acht Startkarten (Holzpfahl-Salve, Rekrut mit Holzschwert, Steinspeer-Läufer, Kriegshammer-Lehrling, Flinke Bogenschützin, Lager-Heiler, Segel-Gleitschütze, Übungspuppen-Turm), vier gesperrte Karten.
- Zehn Deckplätze, acht belegt; scrollbare Sammlung; Kartenmenü mit Upgrade und Info.
- Kartenlevel 1–20; Gold und Kartenessenz werden erst nach ausdrücklicher Bestätigung abgezogen. Der Fortschritt wird lokal gespeichert.
- Info mit Lore, Typ, Seltenheit, Rolle, Einsatz- und Upgrade-Essenz; Werteblatt mit Kampfwerten. Vorläufige Balance: 12 Kartenessenz je Startkarte, Schadens-/TP-Skalierung 7,5 % je Level.
- Kampf, Kartenfreischaltung und Deckbearbeitung sind noch nicht implementiert.

## Vorhanden seit Version 0.2.0
- Neue originale Ladeillustration mit Voxel-Abenteurern, animiertem Würfel, Partikeln und Ladeleiste.
- Separate leuchtende Sky-Island-Lobbywelt und schwebendes Miniaturmodell des Stadions **Ausbildungs Lager**.
- Kleinerer Kampfbutton mit bewusst freien Flächen links und rechts.
- Startprofil: Level 1, 0/100 XP, 10.000 Gold, 250 Rubine und 0 Siege.
- Navigation: Start, Karten, Clans, Shop, Event. Start bleibt auf dem ersten Reiter.
- Wechsel Start/Karten durch Antippen oder Wischen, flüssige horizontale Slide-Animation.
- Clans, Shop, Event, Kämpfen und Einstellungen bleiben ohne Funktion.

## Build
GitHub Actions kompiliert den Java-Quellcode mit Gradle 8.9 und SDK 35. Die Originalgrafiken befinden sich als WebP in den Android-Ressourcen. Alle Bilder sind offline verfügbar; keine Internetberechtigung.

Der CI-Test installiert die APK im API-35-Emulator, prüft den Start, den Wechsel auf Karten, die Upgrade-Bestätigung, Info-Tabs, gespeicherte Ressourcen nach einer Prozess-Neustart und den Rückwechsel per Wischgeste. APK und Testaufnahmen werden als separate Artefakte bereitgestellt. Kompatibilitäts- und Startdiagnose aus 0.1.1 bleiben erhalten.
