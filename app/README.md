# UI

Two UI5 applications are built from this folder and served by the CAP Java
process. No CDN is used at runtime.

| Path | App |
| --- | --- |
| `/` | Landing page with links to both UIs |
| `/admin/index.html` | Fiori elements List Report and Object Page for documents |
| `/admin/index.html#/QueryAuditLogs` | Query audit log |
| `/chat/index.html` | Chat view with answers and citations |

Build locally with `npm run build:ui` from the repository root, or let
`./mvnw -B verify` do it. The Maven build writes the result to
`srv/src/main/resources/static/` and then checks that the built pages load
no external `http(s)` scripts, styles, fonts, or images.

Local mock users: `admin` (administration and chat) and `reader` (chat).
Passwords are empty.

The admin UI uses `@sap/open.fe` on OpenUI5. The chat view uses OpenUI5
only. The repository's own code is Apache-2.0. SAP CAP and Fiori elements
dependencies keep SAP's licenses. See [THIRD_PARTY.md](../THIRD_PARTY.md).
