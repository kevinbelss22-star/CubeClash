# Cube Clash – Android 0.1.1

Native Android-Spielbasis für das eigenständige Voxel-Spiel Cube Clash. Startbildschirm, animierter Ladevorgang, Ressourcen, Spielerprofil, Ausbildungs Lager und fünf Menü-Reiter. Die Bedienelemente sind wie geplant noch ohne Spielfunktion.

## Build
GitHub Actions baut den Java/Android-Quellcode mit Gradle 8.9 und SDK 35. Die originale Spielgrafik wird aus der bestehenden ZIP-Datei extrahiert. Der APK-Artefaktname lautet **CubeClash-Android-0.1.1**. Nach dem Build wird der App-Start auf einem Android-API-35-Emulator getestet. Die Diagnose enthält die Logs und einen Screenshot.

## Änderung in 0.1.1
- Kompatibler Software-Canvas statt abhängigem Hardware-Renderpfad.
- Vollbildmodus erst nach dem Anhängen der Ansicht und mit sicherem Fallback.
- Bitmap explizit in Software-ARGB geladen.
- Lokale Startdiagnose bei behandelbaren Java-Startfehlern; keine Übertragung von Daten.
- Versionscode 2.
- Quellcode direkt im Repository statt nur als ZIP.

Die Ursache des ursprünglichen Absturzes auf einem Samsung-Gerät ist ohne dessen Laufzeitprotokoll noch nicht endgültig bestätigt. Der Emulator-Test deckt Android API 35 ab; er ersetzt keinen Test auf dem Samsung.
