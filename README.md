## LuxShop (Paper Plugin)

Vault-basiertes Shop-Plugin für **Paper 1.21.1** mit komplett konfigurierbarem GUI-System.

### Was jetzt umgesetzt ist
- Alle Shop-GUIs sind auf **3 Reihen (3x9)** ausgelegt.
- In **jedem GUI** werden freie Slots automatisch mit einer Glass Pane gefüllt.
- **5 Kategorien** im Hauptmenü auf Slots **11–15**.
- Hauptmenü-Controls unten:
  - Sonnenblume (Geld) links unten (**Slot 19**)
  - Barriere (Schließen) rechts unten (**Slot 27**)
- Kategorie-GUI unten:
  - Sonnenblume links unten (**Slot 19**)
  - Zurück-Button (rote Glass Pane) rechts unten (**Slot 27**)
- Klick auf Kategorie spielt Sound und öffnet Kategorie-GUI.
- Klick auf ein Item öffnet Mengen-GUI.
- Mengen-GUI mit fester Steuerung:
  - Slot 10: `-64`
  - Slot 11: `-10`
  - Slot 12: `-1`
  - Slot 14: Item (Mitte)
  - Slot 16: `+1`
  - Slot 17: `+10`
  - Slot 18: `+64`
  - Slot 19: Sonnenblume (Geld)
  - Slot 27: Zurück
  - Kauf über Klick auf das Item in der Mitte.
- Item-Lores wurden überarbeitet für klarere Hinweise.
- Kauf-Erfolg spielt einen leiseren Sound (konfigurierbar).
- Geldanzeige wird live aktualisiert.

### Voll konfigurierbar in `config.yml`
- `shop-gui.main`: Titel, Reihen, Filler, Geld-Item, Close-Item
- `shop-gui.category`: Titel, Reihen, Filler, Geld-Item, Back-Item
- `shop-gui.amount`: Titel, Reihen, Filler, Geld-Item, Back-Item, Kaufmengen
- `sounds`: Sound bei Kategorie-Öffnen und Kauf-Erfolg
- `message.yml`: Alle Plugin-Messages + Prefix anpassbar
- `logs.yml`: Kauf-Logs werden hier gespeichert (ohne Console-Spam)
- `categories.*`: Name, Slot, Icon, Lore, Items
- `categories.*.items.*`: Preis, Slot, Amount, `name`, `display-item` (Vorschau-Material), `reward-item` (Item-Ausgabe), Lore, optionale Kauf-Befehle (`purchase-command` / `purchase-commands`)

`display-item` ist jetzt das Vorschau-Item (Material) in der Kategorie-GUI und im Mengen-GUI.
`reward-item` bestimmt das Item, das der Spieler beim Kauf bekommt.
Wenn `reward-item` leer **und** kein `purchase-command` gesetzt ist, wird nichts ausgeführt und eine Fehlermeldung im Chat gezeigt.

### Währung / Economy
- `currency.mode: VAULT` -> Standardzahlung über **Vault + Economy-Provider** (z. B. EssentialsX Economy).
- `currency.mode: PLAYERPOINTS` -> Standardzahlung über **PlayerPoints** (z. B. „Kristalle“).
- Pro Kategorie optional überschreibbar mit `categories.<key>.currency-mode` (`VAULT` oder `PLAYERPOINTS`).
- Anzeigename für PlayerPoints-Währung: `currency.playerpoints.currency-name` (Standard: `Kristalle`).

### Build
```bash
mvn package
```


### Kauf-Befehle pro Item
Du kannst pro Shop-Item einen oder mehrere Befehle ausführen lassen, sobald der Kauf erfolgreich war. Wenn `purchase-command` leer ist, wird kein Befehl gesendet.

Beispiel in der `config.yml`:
```yml
categories:
  food:
    items:
      COOKED_BEEF:
        price: 15
        slot: 13
        amount: 8
        purchase-command: ""  # leer = kein Command
        # purchase-command: "eco give %player% 100"
```

Verfügbare Platzhalter in Befehlen:
- `%player%` = Spielername
- `%item%` = Materialname (z. B. `COOKED_BEEF`)
- `%amount%` = gekaufte Menge
- `%total_price%` = Gesamtpreis des Kaufs

Hinweis: Bei einem Kauf mit Menge `64` wird der Kauf-Befehl nur **einmal** ausgeführt, aber die **letzte Zahl im Befehl** wird mit der Menge multipliziert.
Beispiel: `eco give %player% 100` -> bei 64 Items wird `eco give %player% 6400`.


### Kauf-Logs (logs.yml)
Jeder erfolgreiche Kauf wird in `logs.yml` gespeichert mit:
- Zeit (`HH:mm:ss`, inkl. Sekunden)
- Tag (`day`)
- Datum (`date`)
- Kategorie
- Item
- Menge
- Ausgegebenes Geld (`spent`)
- Spieler
- Trennzeile `#############################################` vor jedem Kaufblock wie im gewünschten Layout

Die Logs werden **nur in logs.yml** gespeichert (nicht als extra Console-Log).
Die Einträge werden chronologisch von oben nach unten ergänzt (ältere oben, neue unten), ohne alte Käufe zu löschen, im Format aus deinem Beispiel.
