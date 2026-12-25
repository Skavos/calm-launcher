# Entscheidungen

Was entschieden wurde und warum, was offen ist und was verworfen wurde. Verbindliche Regeln stehen in [AGENTS.md](../AGENTS.md) (englisch), die Einrichtung in [EINRICHTUNG.md](EINRICHTUNG.md).

**Maßstab für jede Idee**
- **Fogg** (Verhalten = Motivation × Fähigkeit × Auslöser): Gewolltes leichter machen, Ungewolltes schwerer, und vor allem unnötige Auslöser entfernen.
- **Krug** („Don't make me think“): Jede Funktion ist ohne Erklärung verständlich und macht den Startbildschirm nicht voller.
- **Ruhe vor Funktionsumfang:** Calm meldet sich nur, wenn es zählt, nie mit Zählern, Serien oder Schuldgefühl.

## Startbildschirm und Suche

| Entscheidung | Grund |
|---|---|
| Höchstens 6 Favoriten in fester Reihenfolge | Muskelgedächtnis. Sortieren nach Nutzung würde die Plätze ständig tauschen. |
| Drei Stufen: sichtbar, ausgeblendet, ablenkend | Was man nicht sieht, stößt einen nicht an. Wer die App braucht, tippt zwei Buchstaben. |
| Nützliche Apps, die man aber aus Reflex öffnet, gehören hinter die Suche | Dann öffnet man sie mit Absicht und nicht, weil sie da sind. |
| Ablenkende Apps erst ab drei Buchstaben | Man soll sie bewusst suchen. Das ist gewollt und kein Fehler. |
| Vorschläge für ablenkende Apps nach der Kategorie, die jede App selbst angibt | Ein Sprachmodell bräuchte Internet. Markiert wird nichts von selbst. Shopping hat keine eigene Kategorie. |
| Menü öffnet über der gedrückten Zeile | Die Zeile bleibt sichtbar, und das Häufigste liegt beim Daumen. |
| Statusleiste zuhause aus | Ihre Symbole locken. Unter „Mehr“ lässt sie sich einschalten. |
| Apps umbenennen | gilt überall in Calm: Liste, Suche, Favoriten |
| Web-Apps unabhängig vom Browser | Sie teilen sich den Paketnamen mit dem Browser. War er ablenkend, verschwanden Klarheit und Kilo. Jetzt lässt ein Pass von 15 Sekunden genau dieses Fenster durch. |

## Atempause

| Entscheidung | Grund |
|---|---|
| Ein ganzer Atemzug statt Countdown | Der Atem ist die Uhr, man starrt auf keine Zahl. Länger ausatmen als einatmen beruhigt. |
| „Zurück zum Alltag“ sofort, „Trotzdem öffnen“ erst danach | Das Angebot umzukehren wirkte in der Studie zu one sec am stärksten. |
| Nie ein Verbot, außer im Fokus | Verbote erzeugen Trotz, und am Ende schaltet man Calm ab. |
| Bedienungshilfe fängt nur ablenkende Apps ab | Sie sieht jedes Fenster, auch Wecker und Anrufe, und darf sich nie davorschieben. |

## Nachtruhe und Fokus

| Entscheidung | Grund |
|---|---|
| Eigene Zeiten mit „Nachts erlaubt“, eine halbe Stunde vorher nur eine leise Zeile | Feste Abendroutine („wenn 23:00, dann Handy weg“). Die Pause unterbricht den Autopiloten in der kritischsten Zeit. |
| Bis eine halbe Stunde nach dem Aufstehen „Erst aufstehen“ | erst aufstehen, dann aufs Handy |
| Abends gestarteter Fokus läuft bis zum Morgen | Selbstverpflichtung, solange die Willenskraft noch reicht |
| Fokus kann eine Curbox-Gruppe mitstarten | Curbox sperrt auch Websites und Shorts. Die Verbindung läuft nur auf dem Gerät. |
| Früher beenden nur in den Einstellungen | damit es eine bewusste Entscheidung ist |

## Sammlung

| Entscheidung | Grund |
|---|---|
| Nur im Arbeitsspeicher, ohne Zähler | Benachrichtigungen sind privat, und ein Zähler wäre wieder ein Auslöser. |
| Taste „Gesammelt“ in der Leiste | Dort sucht man Benachrichtigungen ohnehin, der Startbildschirm bleibt frei. |
| „Rückgängig“ nach dem Löschen | Gelöschtes ist sonst sofort weg. |

## Aufteilung der Werkzeuge

Jede Aufgabe hat genau ein Werkzeug. Zwei Pausen hintereinander gewöhnen nur daran, wegzutippen.
- **Calm:** Startbildschirm, Pause vor ganzen Apps, gesammelte Benachrichtigungen, Nachtruhe, Fokus starten
- **Curbox:** Shorts, einzelne Websites, harte Sperre im Fokus
- **Firefox mit LeechBlock NG:** Verzögerung vor youtube.com
- **One UI Modi und Routinen:** Nicht stören in der Nacht
- **Klarheit:** Aufgaben und Termine

**Rückmeldung aus dem Alltag (Dez. 2026):** Bei Apps, die man mit Grund öffnet, nervt die nächtliche Pause nur, man öffnet sie trotzdem. Empfohlen ist deshalb, die Nachtruhe auszulassen und die Atempause nur vor ablenkenden Apps zu nutzen. Die Nachtruhe nicht weiter ausbauen.

## Offen, nur wenn es im Alltag fehlt

| Idee | Bewertung |
|---|---|
| Frage „Wofür?“ beim Entsperren | Wirkt, nutzt sich aber ab und nervt bei jedem Entsperren. Höchstens abends oder bei jedem dritten Mal, ohne Statistik. Curbox kann beim Warnbildschirm schon einen Grund verlangen. |
| Nächster Termin unter dem Datum | Klarheit zeigt Termine schon, der Kalender liegt auf dem Wischen. |
| Entsperren erst nach Lernkarten (über Curbox) | Starke Idee (Belohnung nach dem Gewünschten), braucht aber Zugriff auf die Lern-App. Erst, wenn sich der Fokus bewährt hat. |

## Im Blick behalten

**Android prüft künftig, wer eine App herausgibt.** Google [hat dazu zwei Wege angekündigt](https://android-developers.googleblog.com/2026/03/android-developer-verification.html), damit Apps wie Calm weiter gehen: ein kostenloses Konto zum Verteilen an wenige Geräte, oder am Handy einmalig in den Entwickleroptionen Apps ungeprüfter Entwickler erlauben, mit einem Tag Wartezeit. Wann das hier gilt, vor dem nächsten Schritt neu nachsehen. Spätestens wenn sich ein Update nicht mehr installieren lässt, liegt es wohl daran.

## Verworfen, nicht wieder vorschlagen

| Idee | Warum nicht |
|---|---|
| Klarheit, Kilo oder andere eigene Apps in Calm einbauen | Sie haben eigenen Speicher, Klarheit braucht Internet. Getrennt bleiben sie schlank und einzeln aktualisierbar. |
| Eigene Kalender-App | viel Arbeit ohne Mehrwert |
| Links oder Shorts in Calm sperren | Calm müsste ständig den Inhalt aller Apps lesen (Akku, Datenschutz). |
| Graustufen pro App | Bilder von Menschen sollen farbig bleiben. |
| Sprachmodell zum Einordnen von Apps | bräuchte Internet oder Google-Dienste |
| Wochenrückblick über die Nutzung | Zahlen ohne Handlung erzeugen eher Schuld als Veränderung. |
| Serien, Punkte, Ranglisten | erzeugen Druck und nach einem schlechten Tag „jetzt ist es eh egal“ |
| Sicherung in die Nextcloud | Calm hat absichtlich kein Internet. Eine Datei reicht, neu einrichten dauert etwa 3 Minuten. |

## Was die Forschung dazu sagt

Geprüft im Dezember 2026. Gelesen wurden nur Zusammenfassungen und Auszüge, nicht die vollständigen Arbeiten.

| Baustein in Calm | Befund | Folge |
|------|-------------|-------|
| „Zurück zum Alltag“ sofort, „Trotzdem öffnen“ erst nach einem Atemzug | In der Studie zur App one sec wirkte das Angebot, wieder umzukehren, am stärksten, die Wartezeit ebenfalls, der Text zum Nachdenken nicht ([Grüning u. a. 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC9974409)). | Bleibt. „Was steht danach an?“ ist Beiwerk; keine längeren Texte in die Pause. |
| Pause auf Dauer | Auch in Nutzungsdaten von 1.039 Personen sanken die Öffnungsversuche; nach Unterbrechungen kam das alte Muster schnell zurück ([Haliburton u. a. 2024](https://www.medien.ifi.lmu.de/pubdb/publications/pub/haliburton2024chi/haliburton2024chi.pdf)). | Bleibt dauerhaft an. |
| Farblos und ohne Icons | Graustufen senkten die Bildschirmzeit stärker und schneller als selbst gesetzte Zeitlimits ([Zimmermann & Sobolev 2023](https://pubmed.ncbi.nlm.nih.gov/36577008/), 112 Personen), in einer anderen Studie um etwa 20 Minuten am Tag ([2024](https://journals.sagepub.com/doi/10.1177/20501579231212062), 84 Personen). | Kein auffälligeres Design. Zu Text-Launchern selbst wurde keine kontrollierte Studie gefunden; das ist ein Schluss aus Graustufen. |
| Gesammelte Benachrichtigungen | Dreimal täglich gebündelt tat gut, gar keine erhöhte Anspannung und die Sorge, etwas zu verpassen ([Fitz u. a. 2019](https://scholars.duke.edu/publication/1402953), 237 Personen). | Bleibt auf ablenkende Apps beschränkt. Wer oft nachsieht, legt sich feste Zeiten. |
| Bildschirmzeit auf dem Startbildschirm | Ein Paket mehrerer Maßnahmen wirkte besser als nur die eigene Zeit zu beobachten ([Olson u. a. 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC9112639/), 70 Personen). | Bleibt als leise Information, wird nicht ausgebaut. |

## Fehler, die nicht wiederkommen dürfen

- Schnelles Tippen in der Suche verlor Buchstaben, weil das Feld seinen Text über den Umweg des ganzen Zustands zurücklas.
- Der Kreis der Atempause lief schneller als die Schrift, wenn Animationen im Handy verkürzt waren.
- Verdeckte Favoriten belegten weiter einen der sechs Plätze.
- Symbole ohne Farbangabe waren schwarz auf fast schwarz.
- Sechs Favoriten und das Fokus-Angebot zusammen quetschten das Suchfeld.
- Seit AGP 9 gibt es `testReleaseUnitTest` nicht mehr, die erste Veröffentlichung brach daran ab.

## Nicht geprüft

Der Ablauf wird auf einem nachgebauten Handy in GitHub Actions durchgespielt. Fingerabdruck, Samsungs Akku-Regeln und das Zusammenspiel mit Curbox zeigt nur das echte Gerät.
