# Calm einrichten – Schritt für Schritt (Galaxy S24 FE, One UI 8/9)

Dauer: etwa 20 Minuten. Welche Apps du wählst, ist deine Sache, die genannten sind nur Beispiele. Menünamen können je nach One-UI-Version leicht abweichen. Wenn du
einen Eintrag nicht findest, nutze die Suche oben in den Einstellungen.

---

## 1. Eine neue Version veröffentlichen (auf GitHub)

1. **Actions → Release → Run workflow**, eine höhere Version als die letzte eintragen
   (z. B. `0.8.0`), starten.
2. Nach etwa 5 Minuten liegt unter **Releases** die Datei `calm-launcher-vX.Y.Z.apk`.
   Obtainium findet sie von selbst.

Dafür müssen unter **Settings → Secrets and variables → Actions** im Reiter **Secrets** vier
Einträge stehen: `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS`, `KEY_PASSWORD`. Einträge
unter *Variables* oder *Environments* zählen nicht.

## 2. Obtainium installieren – die Update-Zentrale

Obtainium installiert Apps direkt aus GitHub-Releases und meldet Updates.

1. Lade Obtainium von **github.com/ImranR98/Obtainium/releases**. Nimm die APK mit `arm64-v8a`
   im Namen.
2. Öffne die APK. Android fragt nach der Erlaubnis, *unbekannte Apps* zu installieren: einmal
   für den Browser erlauben.
3. In Obtainium: **App hinzufügen**. Ins oberste Feld *Quell-URL der App* kommt
   `https://github.com/Skavos/calm-launcher`. **Alle anderen Schalter so lassen, wie sie
   sind.** Dann rechts neben dem Feld auf **+** (Hinzufügen) tippen und anschließend auf
   **Installieren**. Obtainium braucht dafür einmal die Installationserlaubnis.
4. In den Obtainium-Einstellungen das Update-Intervall auf z. B. täglich setzen.

> **Wo ist die APK-Datei?** Nicht bei *Actions* (dort steht bei „Artifacts“ ein Strich – das ist
> richtig so), sondern unter **github.com/Skavos/calm-launcher/releases** →
> `calm-launcher-vX.Y.Z.apk`. Mit Obtainium musst du sie aber nie selbst herunterladen.
> Die „Calm Dev“-Builds aus den Test-Läufen brauchst du nicht.

## 3. Calm als Startbildschirm festlegen

- Calm öffnen und auf **„Calm als Startbildschirm festlegen“** tippen, **oder**
- **Einstellungen → Apps → Standard-Apps auswählen → Startbildschirm → Calm**.

Den alten Launcher kannst du eine Woche als Notfall behalten und danach deinstallieren.

## 4. Was Calm noch braucht – „Noch einrichten“

Lange auf eine freie Stelle drücken → **Einstellungen**. Ganz oben steht **„Noch einrichten“**
mit allem, was noch fehlt. Jeder Punkt führt direkt zur richtigen Systemseite und verschwindet,
sobald er erledigt ist. Calm hat **keine Internet-Berechtigung**, es verlässt also nichts das
Handy.

| Punkt | Wofür | Was du dort tust |
|---|---|---|
| **Doppeltippen zum Sperren** | Sperren per Doppeltippen (Fingerabdruck bleibt aktiv), Benachrichtigungsleiste per Wisch nach unten, Atempause auch bei Links, Benachrichtigungen und „Zuletzt verwendet“ | Bedienungshilfen → Installierte Apps → Calm → Ein |
| **Bildschirmzeit anzeigen** | Bildschirmzeit unter dem Datum und in der Atempause | Calm in der Liste erlauben |
| **Nächsten Termin anzeigen** | Der nächste Termin von heute unter dem Datum | Calm den Kalender erlauben |
| **Benachrichtigungen sammeln** | Die stille Sammlung | Calm den Zugriff erlauben |

**Lässt sich der Schalter nicht einschalten** („Eingeschränkte Einstellung“ / geschützt)?
Android sperrt Bedienungshilfe und Benachrichtigungszugriff für Apps, die nicht aus dem Play
Store kommen. Calm zeigt dafür unter „Noch einrichten“ die Zeile **„Schalter gesperrt?“**.

1. Einmal versuchen, den Schalter einzuschalten (erst dann gibt Android die Option frei).
2. **Einstellungen → Apps → Calm** öffnen (oder in Calm auf „Schalter gesperrt?“ tippen).
3. Oben rechts auf **⋮** tippen und **„Eingeschränkte Einstellungen zulassen“** wählen.
4. Danach den Schalter erneut einschalten.

**Wichtig bei Samsung: Akku-Ausnahme.** One UI beendet Hintergrunddienste sonst gern.

- **Einstellungen → Apps → Calm → Akku → „Nicht eingeschränkt“**.
- Zusätzlich: **Einstellungen → Akku → Hintergrundnutzungslimits → Nie in Standby versetzte
  Apps → Calm hinzufügen**.

## 5. Calm einstellen

### Favoriten (bis zu 6, besser 4–5)

Nur Apps, die du **aktiv und mit Absicht** nutzt, z. B. Telefon, Karten, Klarheit, Kilo.
Die Reihenfolge bleibt so, wie du sie festlegst; Calm sortiert nie nach Nutzung.
Die Muskelerinnerung ist ein Teil der Ruhe.

Schneller geht es direkt in der App-Liste: **lange auf eine App drücken → „Zu Favoriten“**.

**Passende Apps:** Lange auf einen Favoriten drücken → „Passende Apps wählen“. Danach erscheinen
verwandte Apps über dem Namen, statt dass alle Favoriten werden. Zum Beispiel die
Karten-App mit Fahrplan, Parken und Tanken. Du kannst in einem Zug drücken, hinaufgleiten und
loslassen. Ändern, „App-Info“ und Entfernen liegen dort hinter **„Bearbeiten“**.

### Was ansteht

**Unter dem Datum** steht der nächste Termin von heute, bis zehn Minuten nach seinem Beginn. Er
kommt aus dem Kalender des Handys. Termine, die nur in Klarheit oder der Nextcloud liegen, sieht
Calm erst, wenn der Kalender dort mit dem Handy abgeglichen wird (z. B. mit DAVx⁵).

**Über den Favoriten** steht höchstens eine Zeile, und nur dann, wenn sie gerade passt:

| Zeile | Wann | Öffnet |
|---|---|---|
| **Letzte Nacht eintragen** | von einer Stunde vor bis fünf Stunden nach dem Aufstehen | Siebenschläfer |
| **Tag abschließen** | ab 18:00 nach dem letzten Termin, spätestens 21:00 (ohne Kalender immer ab 21:00) | Klarheit |
| **Licht aus ab 22:45** | in der Stunde davor | Siebenschläfer |

- Nach dem Antippen ist die Zeile für diesen Tag weg. Es gibt keinen Ton und keine Mitteilung.
- Calm findet Siebenschläfer und Klarheit von selbst, sobald sie in der App-Liste stehen
  (siehe [Web-Apps](#web-apps-klarheit-kilo)). Sie dürfen dort ausgeblendet sein.
- „Tag abschließen“ ist von Anfang an eingeschaltet. Die beiden Zeilen für Siebenschläfer sind aus
  und stehen nur zur Wahl, wenn Siebenschläfer in der App-Liste steht.
- Jede Zeile lässt sich unter **Einstellungen → Was ansteht** einzeln ein- und ausschalten.
- **Schlafzeiten** trägst du hier von Hand ein. Mit Siebenschläfer geht es auch dort: unter
  **Plan → „An Calm geben“** tippen und in Calm „Übernehmen“. Ändert sich der Plan, noch einmal
  übergeben.

### Wischgesten

- **Nach rechts wischen** (Finger von links nach rechts) → z. B. **Kalender**.
- **Nach links wischen** → z. B. **Klarheit**.
- Immer gleich: nach oben → Suche + A–Z, nach unten → Benachrichtigungsleiste,
  Doppeltippen → sperren, lange drücken → Einstellungen.

> **Klarheit taucht nicht in der App-Liste auf?** Siehe [Web-Apps](#web-apps-klarheit-kilo).

### Ablenkende Apps (der Kern)

Markierte Apps verschwinden vom Startbildschirm und aus der A–Z-Liste. Du erreichst sie nur,
indem du mindestens drei Buchstaben tippst. Dann kommt die Atempause, genau ein Atemzug (etwa 10 Sekunden):
„Zurück zum Alltag“ geht sofort, „Trotzdem öffnen“ erst nach dem Atemzug. Solange du
in der App bleibst und 5 Minuten, nachdem du sie verlassen hast, kommt für sie keine neue Pause.

Auch hier geht es direkt in der App-Liste: **lange drücken → „Als ablenkend markieren“**.
Am besten genau in dem Moment, in dem du merkst, dass dich eine App schon wieder reinzieht.
Danebengetippt? Unten erscheint kurz **„Rückgängig“**.

Kandidaten: alles mit Feed (Social Media, Video, Nachrichten), Spiele, Shopping und Apps, in
denen man aus Gewohnheit nachsieht, etwa Kurse. **Firefox nicht**, sonst bremst Calm jede
Recherche (siehe [Abschnitt 9](#9-zu-einzelnen-apps)).

Nicht markieren: Telefon, Kalender, Klarheit, Banking, Passwörter und Anmeldecodes.

> Benachrichtigungen ablenkender Apps landen automatisch still in der Sammlung. Schickt so eine
> App auch Freigaben, etwa für eine Anmeldung, findest du sie dann unter „Gesammelte
> Benachrichtigungen“.

### Benachrichtigungen sammeln

Hier nimmst du weitere Apps auf, deren Benachrichtigungen nicht stören sollen, aber nicht
verloren gehen dürfen, z. B. Werbung oder Shopping-Apps. Anrufe, Wecker,
Navigation und laufende Medien bleiben **immer** sichtbar.

- Am besten über die Taste **„Gesammelt“** oben in der Leiste (siehe unten):
  Dort suchst du Benachrichtigungen sowieso, und der Startbildschirm bleibt frei von Reizen.
- Oder in der Suche **„Ben“** tippen, oder auf eine Wischgeste legen.
- Es gibt keinen Zähler und kein Badge.
- Die Sammlung liegt nur im Arbeitsspeicher; nach einem Neustart ist sie leer.
- Gelöscht ist gelöscht – außer du tippst gleich danach auf **„Rückgängig“**.

**Nie sammeln:** Telefon, Einzelchats, Banking, Passwörter und Anmeldecodes.

### Web-Apps (Klarheit, Kilo)

Web-Apps sind Verknüpfungen, die der Browser beim Startbildschirm anmeldet. Verknüpfungen aus
einem anderen Launcher wandern **nicht** mit, weil Android sie dem Launcher zuordnet, der sie
angenommen hat.
Einmalig neu hinzufügen, während Calm der Startbildschirm ist:

1. In Firefox die Seite öffnen (z. B. `skavos.github.io/klarheit`).
2. **⋮ → „Zum Startbildschirm hinzufügen“** (oder „Installieren“) → **Hinzufügen**.
3. Calm bestätigt kurz: „Klarheit“ ist jetzt in der App-Liste. Ab dann ist sie als Favorit
   und als Wischziel wählbar.

Entfernen: in der App-Liste lange drücken → „Entfernen“. Deine Daten in der Web-App bleiben
erhalten; sie liegen im Browser, nicht in der Verknüpfung.

### Apps ausblenden

In der App-Liste lange drücken → **„Ausblenden“**. Die App steht dann nicht mehr in der Liste,
die Suche findet sie aber schon ab dem ersten Buchstaben und ohne Pause. Ideal für alles, was
du selten brauchst (Einstellungen, Behörden-Apps) und für Apps, die du nur bewusst öffnen
willst, etwa WhatsApp. Übersicht, Auswahl und Zurückholen: **Einstellungen → Ausgeblendete Apps**.
Ablenkende Apps stehen dort automatisch mit Haken (ausgegraut): Sie sind ohnehin ausgeblendet.

### Apps umbenennen

In der App-Liste lange drücken → **„Umbenennen“**, etwa „kilo“ → „Kilo“. Der Name gilt überall
in Calm (Liste, Suche, Favoriten). „Originalname“ im selben Dialog holt den Namen der App zurück.

### Fokus

**Einstellungen → Fokus:** Dauer wählen (25, 30, 50 oder 90 Min.) und optional eine
**Curbox-Gruppe**. Während des Fokus öffnen sich ablenkende Apps nicht, auch nicht nach der
Atempause; auf dem Startbildschirm steht „Fokus bis 14:30“. Mit Curbox sperrt Curbox
zusätzlich die Apps, Websites und Shorts dieser Gruppe.

- **Mit Curbox verbinden:** Einmal tippen, Curbox fragt nach deiner Erlaubnis. Danach die
  Gruppe auswählen (in Curbox unter Fokus angelegt, siehe Abschnitt 10).
- **Über Nacht:** Mit Nachtruhe läuft ein Fokus, den du abends oder nachts startest, bis eine
  halbe Stunde nach dem Aufstehen. Ein Tipp vor dem Schlafen hält bis zum Morgen.
- **Früher beenden** geht nur hier; ein Tipp auf die laufende Taste führt hierher. Mit
  Curbox geht es nur, wenn die Gruppe das erlaubt.
- **„Fokus bis 14:30, ohne Curbox“** heißt: Calm hält ablenkende Apps zu, aber Curbox macht nicht
  mit. Den Grund und einen neuen Versuch findest du hier.

### Tasten oben in der Leiste

Calm bringt zwei eigene Tasten für die Leiste mit, die du von oben herunterziehst (dort, wo
auch WLAN und Taschenlampe sind). Am einfachsten: **Einstellungen → Fokus → „Als Taste oben
in die Leiste“** (und genauso unter **Benachrichtigungen sammeln**). Android fragt dann
selbst, ob die Taste dazu soll. Ist sie drin, verschwindet die Zeile. Samsung legt sie oft
ans Ende; mit dem **Stift** ziehst du sie nach vorn.

- **Fokus:** ein Tipp startet den Fokus. Läuft er schon, zeigt die Taste „bis 14:30“.
- **Gesammelt:** öffnet die gesammelten Benachrichtigungen. Ohne Zähler, mit Absicht.

### Nachtruhe

**Einstellungen → Nachtruhe:** einschalten, unter „Schlafzeiten“ Licht aus und Aufstehen
wählen (z. B. 23:00 und 7:00) und unter **„Nachts erlaubt“** die Apps ankreuzen, die nachts ohne Pause
gehen sollen: Wecker/Uhr, Musik, Hörbücher. Telefon und Einstellungen gehen immer.

- Eine halbe Stunde vorher steht auf dem Startbildschirm „In 30 Min. Licht aus“.
- Ab dann bis eine halbe Stunde nach dem Aufstehen steht über den Favoriten **„Fokus bis 7:30
  starten“**. Ein Tipp genügt (mit Curbox). Den Rest des Tages bleibt die Zeile weg.
- Ab „Licht aus“ öffnet Calm jede andere App erst nach der Atempause, mit dem Knopf
  „Handy weglegen“ (sperrt, wenn „Doppeltippen zum Sperren“ an ist).
- Bis eine halbe Stunde nach dem Aufstehen heißt es „Erst aufstehen“.
- Stell im Samsung-Modus „Schlafen“ (Abschnitt 6) dieselben Uhrzeiten ein.

### Mehr

- **Immer dunkel:** Calm ist vom Aufstehen bis 19:00 hell und danach dunkel. Wer es lieber den
  ganzen Tag dunkel hat, schaltet es hier ein.
- **Statusleiste auf dem Startbildschirm:** standardmäßig aus, ihre kleinen Symbole locken
  nur. Herunterwischen zeigt Benachrichtigungen und Akku wie gewohnt.
- **Sperrbildschirm in Calm-Farbe:** setzt Calms Farbe vom Abend, fast schwarz, als Hintergrund für Sperrbildschirm
  und Startseite. Dein altes Bild wählst du jederzeit in den Android-Einstellungen wieder.
- **Nutzung merken:** Calm schreibt auf, was du wann öffnest und von wo (Favorit, Suche, Wischen,
  Zeile), wie die Atempause ausging und welche Zeile zu sehen war. Keine getippten Texte, keine
  Inhalte von Terminen oder Benachrichtigungen. Alles bleibt auf dem Handy und wird nach acht
  Wochen gelöscht. **„Nutzung speichern“** legt es als Datei ab, etwa um nach vier Wochen zu
  sehen, was seinen Platz wert ist. In der Datei stehen die Namen deiner Apps, gib sie also nur
  bewusst weiter.

Bildschirmzeit ein/aus, Übersicht der Berechtigungen und **Sicherung**. Eine Sicherung
brauchst du nur bei einem Handywechsel; neu einrichten dauert sonst etwa 3 Minuten.

## 6. Samsung Modi und Routinen

**Einstellungen → Modi und Routinen.**

### Modus „Schlafen“ (wichtigster Modus)

- **Zeitplan:** z. B. 22:00–6:30, also etwa 60 Minuten vor dem Zubettgehen beginnen.
- **Nicht stören: an.** Ausnahmen: *Favoriten-Kontakte* und *wiederholte Anrufer*, damit
  Notfälle durchkommen.
- **Graustufen: optional.** Wirkt gegen Feeds, macht aber auch Fotos von Menschen grau.
  Wenn dich das stört: aus lassen.
- **Augenkomfortschutz: an**, **Always On Display: aus**.

### Weitere Modi und Routinen: nicht nötig

Fokuszeiten, ruhige Morgen und Bremsen vor Apps übernimmt Calm (Fokus, Nachtruhe, Atempause).
Ein zusätzlicher Samsung-Modus dafür würde dieselbe Aufgabe doppelt erledigen. Ein System pro
Aufgabe ist leichter zu durchschauen und hält länger.

---

## 7. Weitere Einstellungen am Handy

**Benachrichtigungen – der größte einzelne Hebel:**

- **Einstellungen → Benachrichtigungen → App-Benachrichtigungen:** alles **aus**, außer
  Telefon, Nachrichten, WhatsApp, Kalender, Klarheit-Erinnerungen und Banking/2FA.
- **WhatsApp:** Gruppen stummschalten. In WhatsApp unter *Benachrichtigungen* die
  Gruppen-Töne aus, Einzelchats an.
- **Einstellungen → Benachrichtigungen → Erweiterte Einstellungen → App-Symbol-Kennzeichen:
  aus.** Keine roten Punkte, auch nicht anderswo.
- **Sperrbildschirm-Benachrichtigungen:** „Inhalte ausblenden“ oder „Nur Symbole“. Wer nicht
  lesen kann, entsperrt seltener „nur kurz“.
- **Pop-up-Stil:** „Kurz“ statt „Detailliert“.

**Anzeige und Bedienung:**

- **Einstellungen → Anzeige → Edge-Panels: aus.** Das ist eine Abkürzung zu Ablenkung.
- **Always On Display:** aus, oder „Nur bei Tippen anzeigen“.
- **Einstellungen → Erweiterte Funktionen → Seitentaste:** Gedrückt halten →
  „Ausschalt-Menü“ statt Assistent, falls du Gemini nicht ständig brauchst.

**Digital Wellbeing** (Einstellungen → Digital Wellbeing und Kindersicherung):

- Für 1–2 Apps, bei denen die Atempause nicht reicht, einen **App-Timer** setzen, z. B.
  20 Minuten pro Tag. Oder ein Limit in Curbox, aber nicht beides.

---

## 8. Die größten Hebel – verhaltenspsychologisch

1. **Auslöser entfernen.** Fast jede ungeplante Handynutzung beginnt mit einem äußeren Reiz:
   Ton, Vibration, roter Punkt. Benachrichtigungen fast auf null zu setzen wirkt stärker als
   jede Willenskraft.
2. **Reibung an der richtigen Stelle.** Ablenkende Apps sind unsichtbar und brauchen eine
   Atempause; Favoriten öffnen sofort. Am meisten hilft, dass man sofort wieder
   umkehren kann: „Zurück zum Alltag“ geht deshalb ab dem ersten Moment.
3. **Farbe raus, wenn es dich nicht stört.** Graustufen nehmen Feeds viel von ihrem
   Belohnungsreiz, machen aber auch Fotos von Menschen grau.
4. **Schlafzimmer ohne Handy.** Lade es abends außerhalb des Schlafzimmers und nutze einen
   einfachen Wecker. Das verbessert gleichzeitig Schlaf, Morgen und Abend.
5. **Ersatzhandlung bereitlegen.** Leg dir für die typischen Momente (Warten, Langeweile,
   Aufschieben) etwas Konkretes zurecht: ein Buch, ein paar Lernkarten, kurz aufstehen
   oder die nächste Aufgabe in Klarheit öffnen.
6. **Stabile Orte.** Favoriten, Gesten und Reihenfolge nicht ständig ändern. Muskelerinnerung
   macht Favoriten schnell und lässt keine Suchschleifen entstehen.
7. **Kein Streak, keine Schuld.** Calm zählt nichts und lobt nichts. Wenn du doch in einem
   Feed landest: zurück zum Alltag, ohne Drama.

---

## 9. Zu einzelnen Apps

- **Kalender:** Der Samsung-Kalender funktioniert. Wenn du es noch ruhiger willst:
  **Fossify Calendar** (offline, Open Source, sehr schlicht).
- **Aufgaben:** **Klarheit** passt gut als Linkswisch, siehe [Web-Apps](#web-apps-klarheit-kilo).
- **Browser:** Firefox **nicht** als ablenkend markieren, sonst bremst Calm jede Recherche.
  YouTube und Shorts regeln LeechBlock NG (Verzögerung für youtube.com) und Curbox (Shorts).
  Web-Apps wie Klarheit und Kilo sind davon ohnehin unabhängig.
- **Dateien, Rechner, Galerie:** keine Favoriten nötig. Die Suche findet sie mit wenigen
  Buchstaben, z. B. „tas“ → Taschenrechner. Einfache Rechnungen gehen direkt in der Suche,
  z. B. „12,5*3“.

---

## 10. Curbox richtig einstellen

**Arbeitsteilung – jede Aufgabe genau ein Werkzeug:**

| Aufgabe | Werkzeug |
|---|---|
| Startbildschirm, Favoriten, Gesten, Suche | Calm |
| Pause vor ablenkenden Apps | Calm |
| Benachrichtigungen still sammeln | Calm |
| Nachtruhe und ruhiger Morgen | Calm |
| Fokuszeit starten (Taste oben in der Leiste) | Calm – startet die Curbox-Gruppe mit |
| Shorts und Reels *in* Apps | Curbox |
| Einzelne Websites | Curbox (Stichwörter), YouTube-Countdown: LeechBlock NG |
| Hart sperren während des Fokus | Curbox-Fokus-Gruppe |
| Nicht stören nachts | Samsung-Modus „Schlafen“ |

Zwei Pausen hintereinander nerven und gewöhnen dich nur daran, wegzutippen. Wird eine App
trotz Calms Pause zum Problem, wandert sie eine Stufe nach oben: in Calm nicht mehr ablenkend,
in Curbox ein Limit oder eine Sperre.

**Smarte Gruppen** (Curbox schaut sich deine Nutzung an und schlägt Regeln vor):

| Vorschlag | Empfehlung | Warum |
|---|---|---|
| Videos / Soziale Medien (Tageslimit) | **Erst mal überspringen** | Diese Apps bremst schon Calm. Erst wenn eine App trotz Pause zu viel Zeit frisst: in Calm „nicht ablenkend“ und hier ein Limit – die nächste Stufe, nie beides. |
| Nächster Schritt (Limit senken) | Übernehmen, sobald du ein Limit nutzt | Wird nur angeboten, wenn du das Limit fast immer gehalten hast. |
| Pause vor dem Öffnen | **Überspringen** | Macht Calm schon. Doppelt = Gewöhnung. |
| Schlafenszeit / Ruhige Morgen | **Überspringen** | Macht Calms Nachtruhe. Willst du nachts hart sperren: vor dem Schlafen die Fokus-Taste tippen – der Fokus läuft bis eine halbe Stunde nach dem Aufstehen und startet deine Curbox-Gruppe mit. |
| Graue Bildschirme | Überspringen | Fotos von Menschen werden auch grau. |
| Ruhige Nächte („Nicht stören“) | Überspringen | Macht der Samsung-Modus „Schlafen“ (Abschnitt 6). Ein System reicht. |
| Benachrichtigungen gebündelt | Überspringen | Calm sammelt still; du schaust, wann *du* willst. Wenn doch: nie dieselbe App in beiden. |

**Weitere Einstellungen in Curbox:**

- **Kurzvideos → „Reels und Shorts ausblenden“: an.** Der größte einzelne Hebel: endlose
  Feeds mit zufälliger Belohnung sind das Muster, das am stärksten festhält.
- **Stichwörter und Webseiten:** `youtube.com/shorts` und `m.youtube.com/shorts` sperren; das
  wirkt in jedem Browser. Die Verzögerung für ganz youtube.com bleibt bei LeechBlock NG in
  Firefox. Eine Seite nur in einem Werkzeug regeln.
- **Fokus-Gruppe für Calm anlegen** (Curbox → Fokus): z. B. „Fokus“ mit Firefox, Messenger,
  Mail und deinen ablenkenden Apps (Klarheit und Kilo laufen in Firefox – brauchst du
  sie im Fokus, lass Firefox draußen und sperr stattdessen youtube.com in der Gruppe). **„Früher aufhören erlauben“** in der ersten Woche an lassen,
  danach aus: Eine Selbstverpflichtung wirkt am besten, wenn du sie freiwillig und mit etwas
  Erfahrung gewählt hast. Dann in Calm unter Fokus verbinden und die Gruppe auswählen.
- **Warnbildschirm → „Dein Grund“** für die Limit-Gruppen: Wenn das Limit erreicht ist, einen
  Grund eintippen (ab etwa 10 Buchstaben). Das macht aus dem Reflex eine bewusste Absicht.
- **Manipulationsschutz → Verzögerung: an (z. B. 10 Min.).** Lockerere Regeln gelten dann erst
  später, strengere sofort. Abends entscheidet ein anderes „Ich“ als morgens; die Wartezeit
  schützt die Regeln vor einem müden Moment. Den Deinstallationsschutz brauchst du nicht.
- **Schutz (Dienstschutz): an**, und in den Android-Einstellungen für Curbox *und* Calm den
  Akku auf **„Nicht eingeschränkt“** stellen. Samsung beendet sonst gern Hintergrunddienste.
- Kurzvideozähler, Graustufen, Auto „Nicht stören“, Pomodoro: aus bzw. nach Geschmack.

