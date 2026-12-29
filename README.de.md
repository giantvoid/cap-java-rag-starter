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

**Die Meilensteine M1 bis M4 sind umgesetzt. Alles danach folgt.**

| Meilenstein | Inhalt | Stand |
| --- | --- | --- |
| M1 Fundament und Datenmodell | CAP Java, CDS-Schema, Mock-Rollen, H2, CI | Enthalten |
| M2 Ingestion und Chunking | Upload, Textextraktion, Chunking | Enthalten |
| M3 Vektorsuche und RAG-Kern | Provider, `ask()`, Quellen, Audit | Enthalten |
| M4 Fiori Elements und UI5-Chat | UI5 lokal, kein CDN | In dieser Revision enthalten |
| M5 Betrieb und Präsentation | Docker Compose, Beispieldokumente | Noch nicht begonnen |

M4 ergänzt eine Fiori-Elements-Admin-Oberfläche für Dokumente, Upload,
Re-Index und das Audit-Log sowie eine UI5-Chat-Ansicht mit Quellen. UI5
wird zur Build-Zeit gebündelt und von der Anwendung ausgeliefert.

M3 erzeugt Embeddings, sucht per Cosinus-Ähnlichkeit und beantwortet `ask()`
mit Quellen (Dokument, Abschnitt, Auszug, Score). Ohne belastbaren Treffer
kommt ein klarer Fallback, keine erfundene Antwort. Jede Frage landet in
`QueryAuditLogs`.

Der H2-Start nutzt Mock-Provider und braucht keinen API-Schlüssel. Chat und
Embeddings sind getrennt konfigurierbar. Ollama Cloud kann den Chat
übernehmen; Embeddings kommen dann von lokalem Ollama, einem
OpenAI-kompatiblen Endpunkt oder dem Mock.

## Lokal bauen und starten

Voraussetzungen: Java 21, Node.js 22. Maven kommt über den Wrapper.

```bash
./mvnw -B verify
./mvnw -pl srv -am spring-boot:run -Dspring-boot.run.profiles=local-h2
```

Danach im Browser:

- Startseite: <http://localhost:8080/>
- Fiori-Elements-Admin: <http://localhost:8080/admin/index.html>
- Audit-Log: <http://localhost:8080/admin/index.html#/QueryAuditLogs>
- UI5-Chat: <http://localhost:8080/chat/index.html>

Die Oberfläche wird beim Maven-Build lokal gebündelt und vom selben Prozess
ausgeliefert. Es gibt kein CDN.

Mock-Benutzer ohne Passwort: `admin` (Admin und Lesen) und `reader` (Lesen
und Chat). Für CI und den H2-Start wird kein API-Schlüssel benötigt.

Provider, Chunking und Retrieval stehen in [`.env.example`](.env.example).

## Lizenz

Eigener Quellcode: Apache-2.0. SAP CAP steht unter der
SAP Developer License 3.2 CAP, nicht unter Apache-2.0. Hinweise zu CAP, UI5
und weiteren Abhängigkeiten: [THIRD_PARTY.md](THIRD_PARTY.md).
