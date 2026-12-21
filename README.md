# Calm

Ein ruhiger, schneller und vollständig offline arbeitender Android-Launcher – gebaut für
das Samsung Galaxy S24 FE.

- **Werkzeuge ohne Reibung:** bis zu 6 fest angeordnete Favoriten im Daumenbereich, Fuzzy-Suche,
  stabile A–Z-Liste.
- **Ablenkung mit Bedacht:** Als ablenkend markierte Apps sind unsichtbar und öffnen erst nach
  einer ruhigen Atempause (ein Atemzug, etwa 10 Sekunden).
- **Privat:** keine Internet-Berechtigung, keine Analyse, Benachrichtigungen nur im
  Arbeitsspeicher.

- **Stille Sammlung:** Mitteilungen ausgewählter Apps warten ohne Zähler, bis du sie bewusst
  aufrufst.

> Einrichtung auf dem Handy: [`docs/EINRICHTUNG.md`](docs/EINRICHTUNG.md).
> Ideen und Fahrplan: [`docs/IDEEN.md`](docs/IDEEN.md).

## Installation

Releases erscheinen unter *Releases* als `calm-launcher-vX.Y.Z.apk` und lassen sich mit
[Obtainium](https://github.com/ImranR98/Obtainium) direkt aus diesem Repository installieren
und aktualisieren. Test-Builds (Debug, App-Name „Calm Dev“) liegen als Artefakt an jedem
CI-Lauf.

## Entwicklung

Kotlin · Jetpack Compose · Material 3 · ein Gradle-Modul. Hinweise für die Arbeit am Code
stehen in [`CLAUDE.md`](CLAUDE.md).

## Lizenz

[GPL-3.0](LICENSE). Inspiriert von [Escape Launcher](https://github.com/GeorgeClensy/Escape-Launcher)
(AGPL-3.0); der Code wurde neu geschrieben.
