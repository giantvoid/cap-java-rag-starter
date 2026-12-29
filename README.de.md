# CAP Java RAG Starter

Referenzanwendung für einen **Enterprise Knowledge Assistant**: Mitarbeitende
stellen Fragen an interne Richtlinien und Produkthandbücher. Die Anwendung
antwortet nur auf Basis dieser Dokumente und nennt die Quellen.

Öffentliches Portfolio-Projekt von
[Andriy Makarevych](https://andriy-makarevych.de), Senior Freelance Developer
in Köln (Enterprise Java, SAP BTP / CAP / UI5, KI und RAG).

Englische Hauptdokumentation: [README.md](README.md).

## Ziel

Ein kompaktes SAP-CAP-Java-Starterkit, das Enterprise Java, CAP/UI5 und
nachvollziehbares RAG in einem lokal lauffähigen Projekt zeigt. Der
Demo-Mandant ist ein fiktives Industrieunternehmen. Alle Beispieldokumente
sind synthetisch.

## Stand

**Meilenstein M1 ist umgesetzt. Alles danach folgt.**

| Meilenstein | Inhalt | Stand |
| --- | --- | --- |
| M1 Fundament und Datenmodell | CAP Java, CDS-Schema, Mock-Rollen, H2, CI | In dieser Revision enthalten |
| M2 Ingestion und Chunking | Upload, Textextraktion, Chunking | Noch nicht begonnen |
| M3 Vektorsuche und RAG-Kern | Provider, `ask()`, Quellen, Audit | Noch nicht begonnen |
| M4 Fiori Elements und UI5-Chat | UI5 lokal, kein CDN | Noch nicht begonnen |
| M5 Betrieb und Präsentation | Docker Compose, Beispieldokumente | Noch nicht begonnen |

`reindex` und `ask` sind als Aktionen vorhanden und melden in M1 klar, dass
die Fachlogik noch fehlt.

## Lokal bauen und starten

Voraussetzungen: Java 21, Node.js 22. Maven kommt über den Wrapper.

```bash
./mvnw -B verify
./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Mock-Benutzer ohne Passwort: `admin` (Admin und Lesen) und `reader` (Lesen
und Chat). Für CI und den H2-Start wird kein API-Schlüssel benötigt.

## Lizenz

Eigener Quellcode: Apache-2.0. SAP CAP steht unter der
SAP Developer License 3.2 CAP, nicht unter Apache-2.0. Hinweise zu CAP, UI5
und weiteren Abhängigkeiten: [THIRD_PARTY.md](THIRD_PARTY.md).
