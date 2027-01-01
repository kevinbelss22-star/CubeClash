# Cube Clash – Android 0.6.0

Eigenständiges natives Android-Spiel im farbenfrohen Voxel-Fantasy-Stil.

## Neu in Version 0.6.0
- Stage-Pfad: auf das Stage-Schild über Kämpfen tippen und vertikal durch den Belohnungsweg scrollen. Ausbildungs Lager bei 0 SP, Waldlichtung bei 250 SP mit eigenem originalen Voxel-Waldmodell.
- Punkte pro Match: +25/+28/+32 für Siege mit 1/2/3 zerstörten Türmen, bei einer Niederlage -25/-28/-32 anhand der gegnerischen Turmzahl. Gleichstand 0, Mindestpunktestand 0.
- Einmalige automatische Währungsbelohnungen bei 50/100/150/200/250 SP: 500 Gold, 25 Rubine, 1.000 Gold, 50 Rubine, 2.000 Gold + 100 Rubine. Nach Verlusten bleiben erhaltene Belohnungen und die erreichte Stage erhalten.
- Animierte Stage-Freischaltung mit Modell, Währungen und vier Waldkarten (Waldhüter, Mooswacht, Dornenwirbel und Kronenwacht-Turm). 16 Karten insgesamt; acht normale Startkarten unverändert. Stage-Karten sind in normalen Profilen nach Waldlichtung erhältlich, aber nicht automatisch im Besitz. Development besitzt wie bisher alle Karten zum Testen.
- Separater Ergebnis-Test unter Einstellungen > Development > Stage-Test: zerstörte Türme für beide Seiten wählen, Regeln und Freischaltanimation testen. Kein echter Kampf; normale Profile können keine Testergebnisse übernehmen.
- Kampfessenz: Summe der tatsächlichen Einsatzkosten / Zahl belegter Plätze = Sekunden pro Essenz. Millisekunden-Genauigkeit (Anzeige mit zwei Nachkommastellen). Beispiel: 32 Gesamtkosten bei 10 Karten = 3,20 s pro Essenz. Aktualisierung bei Karten-/Deckwechsel und Nutzung dieser Rate in der Live-Vorschau. Leere Slots zählen nicht; Upgrade-Stufen ändern die Einsatzkosten nicht.
- Bestehende Konten behalten bei kompatibler APK-Signatur Karten, Decks und Guthaben; Stage-Werte starten neu bei 0.

## Vorhanden seit Version 0.5.1
- Regeneration pro aktivem Deck: Mittelwert der Einsatz-Essenzkosten aller belegten Kartenplätze, nicht der Kartenlevel. Intervall = 3 s + (Mittelwert − 3) × 0,5 s, auf 0,1 s gerundet und auf 2–5 s begrenzt. Leere Slots zählen nicht; ein komplett leeres Deck hat keine Rate.
- Die Deckansicht aktualisiert die Rate und die Zeit von 0 bis 12 sofort bei Karten- oder Deckwechsel. Die Kampfessenz-Testvorschau nutzt diese deckabhängige Rate tatsächlich, ohne Überschuss bei 12 zu speichern. Die späteren Kämpfe sollen die Rate zum Kampfstart übernehmen.

## Vorhanden seit Version 0.5.0
- Decks und Sammlung sind getrennte, eigenständige Ansichten. Fünf dauerhaft gespeicherte Decks mit jeweils zehn Plätzen; Deck 1 übernimmt den bisherigen Spielstand, Decks 2–5 starten leer.
- Sammlung mit einzeln aktivierbaren Filtern für Besitz, Kartentyp, Seltenheit, Upgrade-Verfügbarkeit und aktives Deck. Innerhalb einer Kategorie gilt ODER, zwischen Kategorien UND.
- Kampfessenz: maximal 12. Anzeige der durchschnittlichen Kartenkosten und der Ladezeit pro Deck. Testvorschau erlaubt das Ausgeben von Essenz für Deckkarten; Regeneration stoppt bei 12 ohne gespeicherten Überschuss. Kein echter Kampf; Kartenessenz für Upgrades bleibt getrennt.
- Development nur im Einstellungsmenü (Zahnrad oben rechts) des separaten Test-Spielstands; kein DEV-Button neben Kämpfen. Normale Spielstände behalten ihre Ressourcen.

## Vorhanden seit Version 0.4.1
- Development schaltet alle zwölf Karten frei; auch bestehende Test-Spielstände erhalten die fehlenden Karten mit Level 1 und einer Kartenessenz. Die Deckbelegung bleibt erhalten; der Startmodus bleibt unverändert.
- Lebenspunkte pro Einheit werden in der Kartenübersicht und im Werteblatt auf dem aktuellen Level angezeigt. Zauber haben keine eigenen Lebenspunkte.
- Beschriftungen und Werte werden anhand echter Schriftmetriken in unabhängigen, gepolsterten Textbereichen platziert; Karten-Typ, Seltenheit und LP haben eigene Boxen.

## Vorhanden seit Version 0.4.0
- Überarbeitete, eigenständige Karten-GUI mit großem Voxel-Artwork, kompakten Infos, zweispaltigen Stat-Kacheln und Fortschrittsanzeige.
- Startkarten besitzen je **eine** Kartenessenz. Die alte vorläufige Zuteilung wird einmalig auf 1 gesetzt; Level und Guthaben bleiben bei einer kompatiblen Installation erhalten. Gesperrte Karten besitzen 0 Essenz.
- Deckkarten entfernen, einen bestimmten freien Slot wählen oder freie Slots direkt antippen. Keine Duplikate oder gesperrten Karten. Zehn Slots werden lokal gespeichert.
- Debug-APK: Nach dem Laden Start oder Development wählen. Development besitzt einen separaten lokalen Spielstand und einen Testbereich im Einstellungsmenü für +1.000/+10.000 Gold und +50/+250 Rubine. Release-Builds starten normal ohne diese Funktionen.
- Kartenessenz verdienen und Karten freischalten folgen mit dem Belohnungssystem. Bis dahin reichen die Startessenzmengen noch nicht für Upgrades.

## Vorhanden seit Version 0.3.0
- 12 eigenständige Karten für das Ausbildungslager, individuelle Voxel-Artworks und drei Seltenheiten.
- Acht Startkarten (Holzpfahl-Salve, Rekrut mit Holzschwert, Steinspeer-Läufer, Kriegshammer-Lehrling, Flinke Bogenschützin, Lager-Heiler, Segel-Gleitschütze, Übungspuppen-Turm), vier gesperrte Karten.
- Zehn Deckplätze, acht belegt; scrollbare Sammlung; Kartenmenü mit Upgrade und Info.
- Kartenlevel 1–20; Gold und Kartenessenz werden erst nach ausdrücklicher Bestätigung abgezogen. Der Fortschritt wird lokal gespeichert.
- Info mit Lore, Typ, Seltenheit, Rolle, Einsatz- und Upgrade-Essenz; Werteblatt mit Kampfwerten. Vorläufige Balance: Schadens-/TP-Skalierung 7,5 % je Level.
- Echte Kämpfe und das Erhalten von Karten durch Belohnungen sind noch nicht implementiert.

## Vorhanden seit Version 0.2.0
- Neue originale Ladeillustration mit Voxel-Abenteurern, animiertem Würfel, Partikeln und Ladeleiste.
- Separate leuchtende Sky-Island-Lobbywelt und schwebendes Miniaturmodell des Stadions **Ausbildungs Lager**.
- Kleinerer Kampfbutton mit bewusst freien Flächen links und rechts.
- Startprofil: Level 1, 0/100 XP, 10.000 Gold, 250 Rubine und 0 Siege.
- Navigation: Start, Karten, Clans, Shop, Event. Start bleibt auf dem ersten Reiter.
- Wechsel Start/Karten durch Antippen oder Wischen, flüssige horizontale Slide-Animation.
- Clans, Shop, Event und Kämpfen bleiben ohne Funktion.

## Build
GitHub Actions kompiliert den Java-Quellcode mit Gradle 8.9 und SDK 35. Die Originalgrafiken befinden sich als WebP in den Android-Ressourcen. Alle Bilder sind offline verfügbar; keine Internetberechtigung.

Der CI-Test installiert die APK im API-35-Emulator, prüft die Moduswahl, Karten-Info und Werteblatt, Deckwechsel, Filter, Kampfessenz-Testvorschau, getrennte Testwährungen und lokale Speicherung nach einem Prozessneustart. APK und Testaufnahmen werden als separate Artefakte bereitgestellt. Kompatibilitäts- und Startdiagnose aus 0.1.1 bleiben erhalten.

## 0.7.0 – Kisten und Audio
- Original erzeugte Instrumentalmusik und UI-Sounds, vollständig offline im APK. Musik und Effekte getrennt unter Einstellungen umschaltbar.
- Erde-Kiste links neben Kämpfen: sofort kostenlos, dann 3 Stunden individuelle Abklingzeit ohne Ansammeln. Beute: Gold und 1–2 unterschiedliche, nach Stage erhältliche Karten.
- Shop öffnet das Kistenarchiv: neun Kisten mit einzigartigen Loot-Identitäten pro Öffnung. Normale Kisten ohne Erwerbsquelle sind bis zur späteren Integration gesperrt; im Development zur Erprobung kostenlos. Liga/Clan bleiben gesperrt, bis deren Systeme existieren.
- Gold/Rubine/Karten werden sofort gutgeschrieben; neue Karten werden mit Lv. 1 freigeschaltet. Kartenessenz sind die erhaltenen Exemplare. Andere Belohnungen sind im Beute-Inventar gespeichert (Champion-Karten, Marken, Splitter, Banner, Icons, Emotes). Champion-Kampfkarten und kosmetische Nutzung folgen später.
- Öffnung speichert Ergebnis und 3-Stunden-Timer mit allen Belohnungen in derselben Transaktion. Nach Neustart wird ein noch nicht bestätigtes Ergebnis wieder angezeigt, nicht erneut gewürfelt.

## 0.8.0 – Spielbarer Kampfmodus

- Kämpfen startet ein lokales Echtzeit-Match gegen KI (kein Online-Matchmaking). Ausbildungs Lager und Waldlichtung haben eigene Spielfelder.
- 3 Türme pro Team: zwei Wachtürme (2.200 LP), Hauptfestung (3.500 LP). Hauptfestungszerstörung beendet sofort als 3-Turm-Sieg. Türme greifen automatisch an.
- 5 Minuten regulär; bei Gleichstand 3 Minuten Kampf-Boost mit 2× Kampfessenz-Regeneration. Nur bei Hauptfestungszerstörung endet der Boost vorzeitig. Bei erneutem Gleichstand stoppen Truppen und Zauber; alle noch stehenden Türme verlieren 120 LP/s. Der erste zerstörte Turm entscheidet; exakt gleichzeitige Zerstörung ist ein Unentschieden.
- Eigene Karten und Kartenlevel, maximal 12 Kampfessenz, gespeicherte Deck-Durchschnittskosten. Bis zu fünf gleichzeitig verfügbare Karten, mindestens eine Reserve rotiert nach jeder Platzierung; mindestens 4 Deckkarten (Startdeck: 8). Karten antippen und Zielfeld antippen oder ziehen. Einheiten/Gebäude eigene Hälfte, Zauber beidseits. Fliegende Einheiten überqueren den Fluss frei; Bodeneinheiten nutzen Brücken.
- KI benutzt ebenfalls Karten, Kosten, Lebenspunkte, Ziele, Regeneration und Kartenrotation. Schaden, Heilung, Trefferwahrscheinlichkeit und Einheitenanzahl aus Kartenwerten, Gebäudelaufzeit 40 s, Zauber gegen Türme mit 45 % Schaden (vorläufige Balance). 
- Offline-Match pausiert beim Verlassen der App oder über Pause. Explizites Aufgeben zählt als 0:3. Nicht abgeschlossene Matches werden nach Prozessende nicht wiederhergestellt.
- Ergebnis schreibt Siegespunkte und Stage-Belohnungen genau einmal in den entsprechenden normalen oder Development-Spielstand.
