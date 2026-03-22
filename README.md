# NexosSMP.de

Sauberes, modular aufgebautes Paper-Plugin (Java + Maven), mit klar getrennten Kategorien pro Feature.

## Struktur (pro Kategorie eigener Ordner)
- `de.luxsim.nexosSMPDe.bootstrap` → Registrierung/Start
- `de.luxsim.nexosSMPDe.config` → Config-Reader
- `de.luxsim.nexosSMPDe.message` → Message-System
- `de.luxsim.nexosSMPDe.integration` → externe Hooks (Vault)
- `de.luxsim.nexosSMPDe.storage` → Datenhaltung (Kristals/PlayerPoints)

### Feature: Broadcast
- `feature.broadcast` → Broadcast-Model + Service
- `feature.broadcast.command` → BroadcastCommand
- Ankündigung ist jetzt **ohne Prefix** für Spieler

### Feature: Neue Spieler / Join-Quit / Starter-Kit
- `feature.player` → zentraler Listener
- `feature.player.joinquit` → Join/Quit-Logik
- `feature.player.starterkit` → Starter-Kit-Logik

### Feature: Player Browser GUI
- `feature.playerbrowser.command` → `/playerstats`
- `feature.playerbrowser.listener` → Klick/Chat-Handling
- `feature.playerbrowser.menu` → Menu-Holder
- `feature.playerbrowser.service` → GUI-Bau + Stats-Daten
- Design in Blau/Grün mit `&l` + Anzeige von Vault und Kristals

### Feature: Auction House
- `feature.auctionhouse.command` → `/auctionhouse` und `/ah`
- `feature.auctionhouse.listener` → Kauf/GUI Clicks
- `feature.auctionhouse.menu` → Menü-State
- `feature.auctionhouse.service` → AH Logik + GUI
- `feature.auctionhouse.storage` → `auction-house.yml` Persistenz

## Enthaltene Funktionen
- Broadcast (chat/title/actionbar)
- Join/Leave-Nachrichten
- First-Join Starter-Kit inkl. Crate-Key-Command
- Spieler-Statistik GUI mit Suche, Back, Close, Gesamt-Spieleranzahl, Detailstats
- Auction House GUI mit /ah, /ah sell [price], /ah search [item], /ah history, Währungswahl (Vault/Kristals), Filtern, Sortieren, Admin-Entfernung (STRG+Q) und Slot-Limit über Permission nexossmp.auction.platz.X

## Build
```bash
mvn clean package
```
