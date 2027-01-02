# Entscheidungen

Was entschieden wurde und warum, was offen ist und was verworfen wurde. Verbindliche Regeln stehen in [AGENTS.md](../AGENTS.md) (englisch), die Einrichtung in [EINRICHTUNG.md](EINRICHTUNG.md).

**Maßstab für jede Idee**
- **Fogg** (Verhalten = Motivation × Fähigkeit × Auslöser): Gewolltes leichter machen, Ungewolltes schwerer, und vor allem unnötige Auslöser entfernen.
- **Krug** („Don't make me think“): Jede Funktion ist ohne Erklärung verständlich und macht den Startbildschirm nicht voller.
- **Ruhe vor Funktionsumfang:** Calm meldet sich nur, wenn es zählt, nie mit Zählern, Serien oder Schuldgefühl.

## Gestaltung „Horizont“ (Jan. 2027)

Auf Wunsch von Grund auf neu: „So wie es Apple machen würde, clean, ästhetisch und stimmig.“ Gewählt aus drei bedienbaren Entwürfen.

| Entscheidung | Grund |
|---|---|
| Ein Bild mit einer Linie: oben Himmel zum Lesen, unten Meer zum Tippen | Die Linie erklärt ohne Worte, was man berühren kann. Suche, Menü, Atempause und Einstellungen sind dasselbe Bild mit der Linie an anderer Stelle, darum weiß man immer, wo man ist. |
| Favoriten hängen am unteren Rand | Vorher schoben ein Termin, der Fokus oder eine zweite Zeile alles darunter weiter. Jetzt liegt jede App immer unter demselben Finger (Test). |
| Hell vom Aufstehen bis 19:00, danach dunkel | Der Unterschied zwischen Tag und Nacht war vorher kaum zu sehen. Dunkle Schrift auf hellem Himmel hält 7:1 auch in der Sonne. Ein Zeichen für die Tageszeit, keine Schlafhilfe. „Immer dunkel“ steht unter „Mehr“. |
| Zwischen Hell und Dunkel springt die Farbe in einer Minute | Auf halbhellem Grund wäre weder helle noch dunkle Schrift gut zu lesen. |
| Die Sonne ist der einzige Schmuck | Sie zeigt, wie viel Tag noch ist, und trägt in der Atempause den Atem. Sie ist berechenbar, ohne Wetter und Zufall: Der Startbildschirm soll nie etwas Neues bieten, für das man das Handy in die Hand nimmt. |
| Licht im Himmel statt glatter Flächen (seit 0.9.2) | Im direkten Vergleich gewählt: Glatte Flächen sahen gut aus, aber wie ein Plakat. Zum Horizont und um die Sonne wird es heller, das Meer wird nach unten tiefer. Verläufe gibt es nur hier, nie an Zeilen oder Knöpfen. Ob auf dem echten Bildschirm feine Stufen zu sehen sind, zeigt nur das Handy. |
| Eine Schrift, Hanken Grotesk | Ruhig, mit klaren Ziffern und einer freien Lizenz ([SCHRIFT-LIZENZ.txt](SCHRIFT-LIZENZ.txt)). Größe und Stärke ordnen, nicht Kästen und Linien. |
| Bewegung folgt dem Finger und lässt sich jederzeit umkehren | Nach Apples „Designing Fluid Interfaces“ (2018): sofort antworten, genau folgen, den Schwung mitnehmen. Man wartet nie auf das Ende einer Bewegung. |
| Die Atempause kommt an Ort und Stelle statt als eigenes Fenster | Kein Aufblitzen mehr zwischen zwei Fenstern. Über anderen Apps zeigt ein eigenes Fenster dasselbe Bild. |

**Nicht gewählt:** „Satz“ (das frühere Calm, nur genauer, aber ohne eigenes Gesicht) und „Zifferblatt“ (Zeiger liest man bei einem kurzen Blick vermutlich langsamer, lange Namen passen bei großer Schrift nicht).

**Woran man merkt, dass es falsch war:** wenn das Handy öfter nur zum Anschauen entsperrt wird, oder wenn auch mittags die dunkle Fassung angenehmer ist.

## Startbildschirm und Suche

| Entscheidung | Grund |
|---|---|
| Höchstens 6 Favoriten in fester Reihenfolge | Muskelgedächtnis. Sortieren nach Nutzung würde die Plätze ständig tauschen. |
| Drei Stufen: sichtbar, ausgeblendet, ablenkend | Was man nicht sieht, stößt einen nicht an. Wer die App braucht, tippt zwei Buchstaben. |
| Nützliche Apps, die man aber aus Reflex öffnet, gehören hinter die Suche | Dann öffnet man sie mit Absicht und nicht, weil sie da sind. |
| Ablenkende Apps erst ab drei Buchstaben | Man soll sie bewusst suchen. Das ist gewollt und kein Fehler. |
| Vorschläge für ablenkende Apps nach der Kategorie, die jede App selbst angibt | Ein Sprachmodell bräuchte Internet. Markiert wird nichts von selbst. Shopping hat keine eigene Kategorie. |
| Menü öffnet über der gedrückten Zeile, zuerst die passenden Apps | Die Zeile bleibt sichtbar, und das Häufigste liegt beim Daumen. Drücken, hinaufgleiten und loslassen ist eine einzige Bewegung. „App-Info“ und „Aus Favoriten entfernen“ liegen hinter „Bearbeiten“, man braucht sie selten. |
| Statusleiste auf dem Startbildschirm, in der Suche und in der Atempause aus | Ihre Symbole locken, und beim Wechseln sprang sonst das Bild. Unter „Mehr“ lässt sie sich einschalten. |
| Apps umbenennen | gilt überall in Calm: Liste, Suche, Favoriten |
| Web-Apps unabhängig vom Browser | Sie teilen sich den Paketnamen mit dem Browser. War er ablenkend, verschwanden Klarheit und Kilo. Jetzt lässt ein Pass von 15 Sekunden genau dieses Fenster durch. |

## Was ansteht (Dez. 2026)

| Entscheidung | Grund |
|---|---|
| Höchstens eine Zeile über den Favoriten, nur zur passenden Zeit | Ein fester Moment trägt eine Gewohnheit besser als eine Erinnerung. Eine Liste mit allem, was ansteht, wäre ein Grund mehr, nachzusehen. |
| Nur drei: Letzte Nacht eintragen, Tag abschließen, Licht aus | Jede gehört genau in diesen Moment und ist mit einem Tipp erledigt. |
| Die beiden Zeilen für Siebenschläfer sind ab Werk aus (0.9.0) | Der Nutzer benutzt Siebenschläfer nicht. Zeile, Zeiten per Link und alte Sicherungen bleiben möglich, aber nichts davon drängt sich auf. |
| Nach dem Antippen weg, auch wenn man die App anders öffnet | Calm sieht nicht, ob wirklich etwas eingetragen wurde, das liegt im Browser. Die Zeile ist ein Angebot, keine Kontrolle. |
| „Tag abschließen“ nach derselben Regel wie in Klarheit | ab 18:00 nach dem letzten Termin, spätestens 21:00. Ohne Kalender erst 21:00, sonst käme die Zeile zu früh. |
| Unabhängig von der Nachtruhe | Sie soll niemanden bremsen. Die Zeiten sind aber dieselben, damit es sie nur einmal gibt. |
| Die Zeiten kommen per Link aus Siebenschläfer (`calm://zeiten`) und müssen bestätigt werden | Calm darf den Speicher des Browsers nicht lesen. Einen Link kann jede Seite schicken, deshalb ändert sich nichts ohne „Übernehmen“. |
| Nächster Termin unter dem Datum, ohne Tippen | Eine echte Auskunft. Nur der nächste, nur heute, keine ganztägigen Einträge. |
| Nutzung merken, acht Wochen, nur auf dem Handy | Auf Wunsch: Nach vier Wochen soll zu sehen sein, was seinen Platz wert ist. Calm zeigt selbst keine Zahlen daraus, das bliebe der verworfene Wochenrückblick. |

**Prüfen nach vier Wochen:** Was kaum angetippt wird, fliegt raus. Tippst du in Siebenschläfer nur noch Abend, „Licht aus“ und Eintragen an, lohnt sich vielleicht eine kleine Fassung davon in Calm.

## Atempause

| Entscheidung | Grund |
|---|---|
| Ein ganzer Atemzug statt Countdown | Der Atem ist die Uhr, man starrt auf keine Zahl. Länger ausatmen als einatmen beruhigt. |
| „Zurück zum Alltag“ sofort und mit dem größten Platz, „Trotzdem öffnen“ erst danach | Das Angebot umzukehren wirkte in der Studie zu one sec am stärksten. |
| Keine Frage „Was steht danach an?“ mehr | Ein Text zum Nachdenken half in derselben Studie nicht. |
| Fünf freie Minuten ab dem Verlassen der App, nicht ab dem Öffnen | Wer länger etwas erledigt und kurz wechselt, wurde sonst mitten in der Sache noch einmal aufgehalten. |
| Dauer bleibt bei einem Atemzug | Eine beste Länge ist nicht belegt. Wie gut Calm selbst wirkt, hat niemand gemessen. |
| Nie ein Verbot, außer im Fokus | Verbote erzeugen Trotz, und am Ende schaltet man Calm ab. |
| Bedienungshilfe fängt nur ablenkende Apps ab | Sie sieht jedes Fenster, auch Wecker und Anrufe, und darf sich nie davorschieben. |

## Nachtruhe und Fokus

| Entscheidung | Grund |
|---|---|
| Eigene Zeiten mit „Nachts erlaubt“, eine halbe Stunde vorher nur eine leise Zeile | Feste Abendroutine („wenn 23:00, dann Handy weg“). Die Pause unterbricht den Autopiloten in der kritischsten Zeit. |
| Bis eine halbe Stunde nach dem Aufstehen „Erst aufstehen“ | erst aufstehen, dann aufs Handy |
| Abends gestarteter Fokus läuft bis zum Morgen | Selbstverpflichtung, solange die Willenskraft noch reicht |
| Fokus kann eine Curbox-Gruppe mitstarten | Curbox sperrt auch Websites und Shorts. Die Verbindung läuft nur auf dem Gerät. |
| Calm sagt über Curbox nur, was es sicher weiß | Das „OK“ von Curbox heißt nur, dass der Start angenommen wurde. Calm fragt deshalb nach, ob der Fokus dort wirklich läuft. Fehlt er, steht „ohne Curbox“ da und in den Einstellungen der Grund. Läuft Curbox länger, gilt seine Zeit für beide. |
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
| Entsperren erst nach Lernkarten (über Curbox) | Starke Idee (Belohnung nach dem Gewünschten), braucht aber Zugriff auf die Lern-App. Erst, wenn sich der Fokus bewährt hat. |

## Im Blick behalten

**Android prüft künftig, wer eine App herausgibt.** Google [hat dazu zwei Wege angekündigt](https://android-developers.googleblog.com/2026/03/android-developer-verification.html), damit Apps wie Calm weiter gehen: ein kostenloses Konto zum Verteilen an wenige Geräte, oder am Handy einmalig in den Entwickleroptionen Apps ungeprüfter Entwickler erlauben, mit einem Tag Wartezeit. Wann das hier gilt, vor dem nächsten Schritt neu nachsehen. Spätestens wenn sich ein Update nicht mehr installieren lässt, liegt es wohl daran.

## Verworfen, nicht wieder vorschlagen

| Idee | Warum nicht |
|---|---|
| Zeile „Lernen mit Recall“ | In einer Studie übten Schulkinder mit Erinnerungen seltener als ohne. Recall gehört als Favorit an seinen festen Platz. |
| Zeilen für Kilo, BJJ, Dagobert oder Spiele, Aufgabenliste auf dem Startbildschirm | Training steht als Termin im Kalender, der Rest gäbe nur Druck. |
| Siebenschläfer ganz in Calm einbauen | Es liest frühe Termine und spätes Training aus den anderen Web-Apps, das geht nur im selben Browser, und die Sicherung bräuchte Internet. |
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
| „Zurück zum Alltag“ sofort, „Trotzdem öffnen“ erst nach einem Atemzug | In der Studie zur App one sec wirkte das Angebot, wieder umzukehren, am stärksten, die Wartezeit ebenfalls, der Text zum Nachdenken nicht ([Grüning u. a. 2023](https://pmc.ncbi.nlm.nih.gov/articles/PMC9974409)). | Bleibt. Keine Texte zum Nachdenken in der Pause. |
| Länge der Pause | Zehn Sekunden sofort oder langsam gesteigert machten keinen Unterschied, etwa zwei von drei stiegen in jeder Gruppe vorzeitig aus ([Norwood u. a. 2026](https://doi.org/10.31234/osf.io/9eq3x), 1.641 Personen, noch nicht begutachtet). | Die Dauer bleibt, wie sie ist. |
| Pause auf Dauer | Auch in Nutzungsdaten von 1.039 Personen sanken die Öffnungsversuche; nach Unterbrechungen kam das alte Muster schnell zurück ([Haliburton u. a. 2024](https://www.medien.ifi.lmu.de/pubdb/publications/pub/haliburton2024chi/haliburton2024chi.pdf)). | Bleibt dauerhaft an. |
| Farblos und ohne Icons | Graustufen senkten die Bildschirmzeit stärker und schneller als selbst gesetzte Zeitlimits ([Zimmermann & Sobolev 2023](https://pubmed.ncbi.nlm.nih.gov/36577008/), 112 Personen), in einer anderen Studie um etwa 20 Minuten am Tag ([2024](https://journals.sagepub.com/doi/10.1177/20501579231212062), 84 Personen). | Betrifft die Farbe der Apps, nicht die des Startbildschirms. Calm hat seit „Horizont“ ruhige Farbflächen, aber weiter keine bunten Symbole und nichts, das sich von selbst ändert. Zu Text-Launchern selbst wurde keine kontrollierte Studie gefunden; das ist ein Schluss aus Graustufen. |
| Gesammelte Benachrichtigungen | Dreimal täglich gebündelt tat gut, gar keine erhöhte Anspannung und die Sorge, etwas zu verpassen ([Fitz u. a. 2019](https://scholars.duke.edu/publication/1402953), 237 Personen). | Bleibt auf ablenkende Apps beschränkt. Wer oft nachsieht, legt sich feste Zeiten. |
| Eine Zeile zur passenden Zeit | Anstöße zum Gehen wirkten nach einem Monat kaum noch ([Klasnja u. a. 2019](https://pmc.ncbi.nlm.nih.gov/articles/PMC6401341/), 44 Personen, ganz gelesen). Gewohnheiten entstehen eher an einem festen Moment als durch Erinnerungen ([Stawarz u. a. 2015](https://discovery.ucl.ac.uk/id/eprint/1468224/)). Mit Widget füllten Leute ihr Schlaftagebuch an 92 % der Tage aus, ohne an 73 % ([SleepTight 2015](https://depts.washington.edu/chilllab/research/sleeptight/), 22 Personen). | Wenige Zeilen, zur festen Zeit, nach vier Wochen prüfen. Dass man davon besser schläft, ist nicht gezeigt. |
| Bildschirmzeit auf dem Startbildschirm | Ein Paket mehrerer Maßnahmen wirkte besser als nur die eigene Zeit zu beobachten ([Olson u. a. 2022](https://pmc.ncbi.nlm.nih.gov/articles/PMC9112639/), 70 Personen). | Bleibt als leise Information, wird nicht ausgebaut. |

## Fehler, die nicht wiederkommen dürfen

- Schnelles Tippen in der Suche verlor Buchstaben, weil das Feld seinen Text über den Umweg des ganzen Zustands zurücklas.
- Der Kreis der Atempause lief schneller als die Schrift, wenn Animationen im Handy verkürzt waren.
- Verdeckte Favoriten belegten weiter einen der sechs Plätze.
- Symbole ohne Farbangabe waren schwarz auf fast schwarz.
- Sechs Favoriten und das Fokus-Angebot zusammen quetschten das Suchfeld.
- Eine Ebene, die mitten im Ziehen aus dem Bild genommen wird, verliert ihren Finger.
- Weit oben in der Liste rutschte das Menü des langen Drucks unter den ruhenden Finger, ein leichtes Wackeln wählte dann „Als ablenkend markieren“. Erst ab 12 dp Bewegung zählt das Schieben.
- Ein schwungvoller Wisch zurück an den Anfang der Liste schloss die Suche gleich mit. Was die Liste gerollt hat, gehört bis zum Loslassen der Liste.
- Beim Zurückkommen stand bis zu einer Minute lang die alte Uhrzeit da, wenn die Uhr inzwischen gesprungen war.
- „Keine App gefunden.“ stand schon nach zwei Buchstaben da, obwohl ablenkende Apps erst ab drei gesucht werden.
- Seit AGP 9 gibt es `testReleaseUnitTest` nicht mehr, die erste Veröffentlichung brach daran ab.
- **0.9.0 stürzte mit kleiner Schrift bei jedem Start ab** (Schriftgröße im Handy unter 0,89): Die kleinste erlaubte Größe lag dann über der größten. Ein Startbildschirm, der nicht startet, sperrt aus, Android rät dann zu einem anderen. Geprüft waren nur normale und große Schrift. Seitdem startet die Prüfung in GitHub Calm in jeder Schriftgröße und mehreren Anzeigegrößen und spielt vorher das Update von der letzten veröffentlichten Version durch (`.github/ui-check/start.sh`).

## Nicht geprüft

Der Ablauf wird auf einem nachgebauten Handy in GitHub Actions durchgespielt. Fingerabdruck, Samsungs Akku-Regeln und das Zusammenspiel mit Curbox zeigt nur das echte Gerät.
