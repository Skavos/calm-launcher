# Ideen & Fahrplan

Alle gesammelten Ideen mit Bewertung. Maßstab für jede Idee:

- **Fogg (Verhalten = Motivation × Fähigkeit × Auslöser):** Gewolltes leichter machen,
  Ungewolltes schwerer machen, und vor allem unnötige Auslöser entfernen.
- **Krug („Don't make me think“):** Jede Funktion muss ohne Erklärung verständlich sein und
  darf den Startbildschirm nicht voller machen.
- **Ruhe vor Funktionsumfang:** Calm soll ein stiller Assistent sein. Er meldet sich nur,
  wenn es zählt, nie mit Zählern, Streaks oder Schuldgefühl.
- **Harte Regeln:** kein Internet, Benachrichtigungen nur im RAM (siehe `CLAUDE.md`).

Aufwand: S = ein paar Stunden, M = ein Pull-Request, L = mehrere Pull-Requests.

## Reihenfolge

| # | Schritt | Aufwand | Status |
|---|---------|---------|--------|
| 1 | Web-Apps (PWAs) wie Klarheit & Kilo, Apps ausblenden, Vorschläge für ablenkende Apps | M | erledigt (v0.3.0, v0.3.1) |
| 2 | Nachtruhe & Aufstehen | M | erledigt (v0.4.0) |
| 3 | Fokus mit Kachel, über Curbox | S–M | erledigt (v0.5.0) |
| 4 | Frage beim Entsperren („Wofür?“) | M | optional |
| 5 | Nächster Termin auf dem Startbildschirm | S | geparkt |

## 1 · Web-Apps, Ausblenden, Vorschläge (erledigt)

**Web-Apps (PWAs).** Klarheit und Kilo sind Web-Apps, die Firefox als Verknüpfung auf den
Startbildschirm legt. Ein Launcher muss solche „angehefteten Verknüpfungen“ selbst annehmen;
Olauncher kann das, Calm bisher nicht. Ohne das fehlen Klarheit und Kilo in Calm, auch als
Wischziel.
- Umsetzung: Calm nimmt „Zum Startbildschirm hinzufügen“ aus Firefox an. Die Web-App steht
  dann in der App-Liste und ist als Favorit oder Wischziel wählbar. Entfernen über langes
  Drücken.
- Grenze: Die Atempause arbeitet pro App. Eine Web-App gehört technisch zu Firefox. Solange
  Firefox nicht als ablenkend markiert ist (deine Entscheidung), ist das egal.

**Apps ausblenden.** Du hast in Olauncher etwa 40 Apps ausgeblendet.
- Ausgeblendete Apps stehen nicht in der A–Z-Liste. Die Suche findet sie weiterhin, schon ab
  dem ersten Buchstaben, ohne Pause.
- Das ist die dritte, mildeste Stufe: *sichtbar* (Liste), *ausgeblendet* (nur Suche),
  *ablenkend* (Suche ab 3 Buchstaben + Atempause).
- Bedienung: langes Drücken in der Liste → „Ausblenden“. Alle ausgeblendeten Apps stehen
  unter Einstellungen → Mehr → Ausgeblendete Apps.
- Psychologie: Wer die App nicht sieht, wird nicht von ihr angestoßen (Auslöser entfernt).
  Wer sie braucht, tippt zwei Buchstaben (Fähigkeit bleibt hoch).
- Dein Gedanke zu WhatsApp passt genau hierher: Eine nützliche App, die man aber impulsiv
  öffnet, gehört nicht auf den Startbildschirm, sondern hinter die Suche. Dann öffnest du sie,
  weil du jemandem schreiben willst, nicht weil sie da ist.

**Vorschläge für ablenkende Apps.** Statt eines Sprachmodells (bräuchte Internet oder
Google-Dienste) nutzt Calm die Kategorie, die jede App selbst angibt: Spiele, Social Media,
Video, Nachrichten. Auf der Seite „Ablenkende Apps“ stehen diese oben unter „Oft ablenkend“.
Du entscheidest; nichts wird automatisch markiert. Grenze: Shopping-Apps haben keine eigene
Kategorie und erscheinen nicht als Vorschlag.

## 2 · Nachtruhe & Aufstehen (erledigt, v0.4.0)

Ziel: abends ohne Handy einschlafen, morgens erst aufstehen, dann aufs Handy.

- **Einstellungen → Nachtruhe:** Schalter, Schlafenszeit, Aufstehen (Standard 23:00 – 7:00)
  und „Nachts erlaubt“ (z. B. Wecker, Musik, Hörbücher). Telefon, Einstellungen und Calm
  selbst gehen immer.
- **30 Minuten vorher:** eine ruhige Zeile auf dem Startbildschirm („In 25 Min.
  Schlafenszeit“), keine Benachrichtigung.
- **Ab Schlafenszeit:** Jede App, die du über Calm öffnest (außer „Nachts erlaubt“), kommt
  erst nach der Atempause: „Schlafenszeit. Nachtruhe bis 07:00.“ Der Hauptknopf heißt
  „Handy weglegen“ und sperrt den Bildschirm (mit „Doppeltippen zum Sperren“), sonst geht
  es zurück zum Startbildschirm. Zuhause steht „Nachtruhe bis 07:00“.
- **Bis 30 Min. nach dem Aufstehen:** gleiche Pause mit „Erst aufstehen. Ab 07:30 ist alles
  wieder offen.“
- Kein Verbot, keine Strafe: „Trotzdem öffnen“ bleibt nach der Pause möglich. Das verhindert
  Trotzreaktionen und dass du Calm aus Frust abschaltest.
- **Bewusste Grenze:** Der Fang über die Bedienungshilfe (Benachrichtigungen, Verläufe,
  Links) bleibt nachts bei den ablenkenden Apps. Er sieht jedes Fenster, auch Wecker,
  eingehende Anrufe und Installationsdialoge, und darf sich nie davorschieben. Web-Apps
  (Klarheit, Kilo) öffnen nachts ohne Pause.
- Psychologie: feste Abendroutine und Umsetzungsabsicht („wenn 23:00, dann Handy weg“);
  die Pause unterbricht den Autopiloten genau in der kritischsten Zeit.
- Zusammenspiel mit One UI: Schlafmodus (Nicht stören, AOD aus) unter Modi und Routinen mit
  denselben Uhrzeiten. Graustufen dort ausschalten, wenn sie dich stören.

## 3 · Fokus (erledigt, v0.5.0)

- **Kachel „Fokus“** in den Schnelleinstellungen: ein Tipp startet den Fokus (25–90 Min.).
  Während des Fokus öffnen sich ablenkende Apps nicht, auch nicht nach der Pause; Zuhause steht
  „Fokus bis 14:30“. Früher beenden geht nur bewusst in den Einstellungen.
- **Curbox als harte Schicht:** Calm nutzt die lokale Curbox-API (Binder auf dem Gerät, kein
  Internet). Mit einer gewählten Curbox-Gruppe startet Calm deren Fokus; Curbox sperrt dann
  auch Websites und Shorts. Ob man früher aufhören darf, entscheidet die Gruppe in Curbox.
  Ein Fokus, der in Curbox selbst gestartet wurde, erscheint auch in Calm.
- **Über Nacht:** Mit Nachtruhe dauert ein abends gestarteter Fokus bis 30 Min. nach dem
  Aufstehen (Selbstverpflichtung vor dem Schlafen, wenn die Willenskraft noch reicht).
- **Kachel „Gesammelt“** öffnet die gesammelten Benachrichtigungen – dort, wo man
  Benachrichtigungen ohnehin sucht, ohne Zähler.

## 3a · Später mit Curbox (Idee, bewertet)

- **Eigene Entsperr-Bedingung**, z. B. „Erst 20 Anki-Karten“: Curbox lässt Apps eigene
  Bedingungen anmelden. Verhaltenspsychologisch stark (Belohnung erst nach dem Gewünschten,
  „Premack-Prinzip“), braucht aber Zugriff auf AnkiDroids Statistik. Aufwand M. Erst, wenn
  der Fokus sich im Alltag bewährt hat.
- **Wöchentlicher Rückblick ohne Wertung** (Curbox liefert die Nutzung der letzten 28 Tage):
  bewusst *nicht* geplant. Zahlen ohne Handlung erzeugen eher Schuld als Veränderung.

## 4 · Frage beim Entsperren (optional)

Wie die App „Why? – mindful unlocks“: nach dem Entsperren kurz „Wofür?“ mit wenigen Antworten,
nach 10 Minuten ein stilles „Noch dabei?“.
- Wirkt nachweislich, aber nutzt sich ab und nervt, wenn sie bei jedem Entsperren kommt (das
  hast du selbst erlebt).
- Ruhigere Variante für Calm: nur in Zeitfenstern (z. B. abends) oder nur bei jedem 3.
  Entsperren; Antwort mit einem Tipp; keine Statistik mit Bewertung.
- Empfehlung: erst „Why?“ mit sparsamen Einstellungen wieder testen. Wenn es wirkt, bauen wir
  die ruhigere Variante ein.
- Neu: Curbox kann beim Warnbildschirm „Dein Grund“ verlangen (Grund eintippen). Für die Apps
  mit Limit deckt das die Idee schon ab, ohne bei jedem Entsperren zu fragen.

## 5 · Nächster Termin (geparkt)

Calm könnte den nächsten Termin unter dem Datum und in der Atempause zeigen („Danach: 14:00
Zahnarzt“). Klarheit zeigt Termine und Aufgaben bereits, und Fossify Kalender liegt auf dem
Wischen. Geparkt, bis es dir im Alltag fehlt.

## Bewusst nicht umgesetzt

| Idee | Warum nicht |
|------|-------------|
| Klarheit/Kilo nativ in Calm einbauen | Beides sind Web-Apps mit eigenem Speicher; Klarheit braucht Internet (Nextcloud), Calm hat absichtlich keins. Getrennt bleiben sie schlank und einzeln aktualisierbar. Verbindung: Wischen nach links öffnet Klarheit. |
| Eigene Kalender-App | Fossify Kalender + DAVx⁵ + Klarheit decken das ab. Ein Kalender ist viel Arbeit ohne Mehrwert. |
| Links/YouTube Shorts in Calm sperren | Calm müsste dafür ständig den Inhalt aller Apps lesen (Akku, Datenschutz). Curbox (Shorts, einzelne Links) und LeechBlock NG in Firefox (Verzögerungsseite für youtube.com) können das schon. Wichtig: Eine App nur in *einem* Werkzeug bremsen. |
| Graustufen pro App | Bilder von Menschen, die dir wichtig sind, sollen farbig bleiben. Gestrichen. |
| Sprachmodell zum Einordnen | Bräuchte Internet oder Google-Dienste. Die App-Kategorie reicht für Vorschläge; entscheiden tust du. |
| Streaks, Punkte, Ranglisten | Erzeugen Druck und den „jetzt ist es eh egal“-Effekt nach einem schlechten Tag. |

## Was die Forschung zu Calm sagt (geprüft Dezember 2026)

Gelesen wurden nur Zusammenfassungen und Auszüge, nicht die vollständigen Arbeiten.

| Baustein in Calm | Befund | Folge |
|------|-------------|-------|
| „Zurück zum Alltag“ sofort, „Trotzdem öffnen“ erst nach einem Atemzug | In der Studie zur App one sec wirkte das Angebot, wieder umzukehren, am stärksten, die Wartezeit ebenfalls, der Text zum Nachdenken nicht ([Grüning u. a. 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC9974409)). | Bleibt. „Was steht danach an?“ ist Beiwerk; keine längeren Texte in die Pause. |
| Pause auf Dauer | Auch in Nutzungsdaten von 1.039 Personen sanken die Öffnungsversuche; nach Unterbrechungen kam das alte Muster schnell zurück ([Haliburton u. a. 2024](https://www.medien.ifi.lmu.de/pubdb/publications/pub/haliburton2024chi/haliburton2024chi.pdf)). | Bleibt dauerhaft an. |
| Farblos und ohne Icons | Graustufen senkten die Bildschirmzeit stärker und schneller als selbst gesetzte Zeitlimits ([Zimmermann & Sobolev 2023](https://pubmed.ncbi.nlm.nih.gov/36577008/), 112 Personen), in einer anderen Studie um etwa 20 Minuten am Tag ([2024](https://journals.sagepub.com/doi/10.1177/20501579231212062), 84 Personen). | Kein auffälligeres Design. Zu Text-Launchern selbst wurde keine kontrollierte Studie gefunden; das ist ein Schluss aus Graustufen. |
| Gesammelte Benachrichtigungen | Dreimal täglich gebündelt tat gut, gar keine erhöhte Anspannung und die Sorge, etwas zu verpassen ([Fitz u. a. 2019](https://scholars.duke.edu/publication/1402953), 237 Personen). | Bleibt auf ablenkende Apps beschränkt. Wer oft nachsieht, legt sich feste Zeiten. |
| Bildschirmzeit auf dem Startbildschirm | Ein Paket mehrerer Maßnahmen wirkte besser als nur die eigene Zeit zu beobachten ([Olson u. a. 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC9112639/), 70 Personen). | Bleibt als leise Information, wird nicht ausgebaut. |

## Empfohlene Aufteilung der Werkzeuge

- **Calm:** ruhiger Startbildschirm, Atempause vor ganzen Apps, gesammelte Benachrichtigungen,
  später Nachtruhe.
- **Curbox:** YouTube Shorts und einzelne Links sperren; ggf. Fokusmodus.
- **Firefox + LeechBlock NG:** Countdown vor youtube.com statt Sperre. YouTube bleibt in
  Farbe und erreichbar, nur nicht mehr im Autopilot.
- **Klarheit:** Tagesplanung, Aufgaben, Termine (Wischen nach links).
- **Fossify Kalender:** Kalender (Wischen nach rechts).
- **One UI Modi und Routinen:** Schlafmodus mit festen Zeiten.
