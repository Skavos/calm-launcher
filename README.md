# Calm

Ein ruhiger, schneller und vollständig offline arbeitender Startbildschirm für Android, gebaut für das Samsung Galaxy S24 FE.

- **Werkzeuge ohne Reibung:** bis zu 6 fest angeordnete Favoriten beim Daumen, eine Suche, die auch rechnet, und eine stabile A–Z-Liste.
- **Ablenkung mit Bedacht:** Als ablenkend markierte Apps sind unsichtbar und öffnen erst nach einem ruhigen Atemzug, etwa 10 Sekunden.
- **Nachtruhe und Fokus:** nachts kommt vor jeder App die Atempause, im Fokus bleiben ablenkende Apps zu.
- **Stille Sammlung:** Benachrichtigungen ausgewählter Apps warten ohne Zähler, bis du sie bewusst aufrufst.
- **Was ansteht:** der nächste Termin unter dem Datum und eine einzige Zeile zur passenden Zeit, etwa „Tag abschließen“ am Abend.
- **Web-Apps** wie Klarheit und Kilo stehen wie normale Apps in der Liste.
- **Ein Bild:** oben Himmel zum Lesen, unten Meer zum Tippen, dazwischen der Horizont. Suche, Atempause und Einstellungen sind dasselbe Bild, hell am Tag und dunkel am Abend.
- **Privat:** keine Internet-Berechtigung, Benachrichtigungen nur im Arbeitsspeicher. Was wann geöffnet wird, merkt sich Calm acht Wochen lang nur auf dem Handy, abschaltbar.

## Installation

Neue Versionen erscheinen unter *Releases* als `calm-launcher-vX.Y.Z.apk` und lassen sich mit [Obtainium](https://github.com/ImranR98/Obtainium) direkt aus diesem Repository installieren und aktualisieren. Danach Schritt für Schritt: [docs/EINRICHTUNG.md](docs/EINRICHTUNG.md). Test-Builds („Calm Dev“) liegen als Artefakt an jedem CI-Lauf.

## Entwicklung

Kotlin, Jetpack Compose, Material 3, ein Gradle-Modul. Gebaut und getestet wird in GitHub Actions:

```bash
./gradlew assembleDebug testDebugUnitTest lintDebug
```

## Dokumentation

| Datei | Inhalt |
|---|---|
| [AGENTS.md](AGENTS.md) | Regeln und Wünsche, verbindlich für jede Änderung (englisch). `CLAUDE.md` bindet sie nur ein. |
| [docs/EINRICHTUNG.md](docs/EINRICHTUNG.md) | Einrichtung auf dem Handy, Samsung-Einstellungen, Curbox |
| [docs/ENTSCHEIDUNGEN.md](docs/ENTSCHEIDUNGEN.md) | was entschieden und verworfen wurde, Studien, frühere Fehler |

## Lizenz

[GPL-3.0](LICENSE). Schrift: Hanken Grotesk, [SIL Open Font License](docs/SCHRIFT-LIZENZ.txt). Inspiriert von [Escape Launcher](https://github.com/GeorgeClensy/Escape-Launcher) (AGPL-3.0), der Code wurde neu geschrieben.
