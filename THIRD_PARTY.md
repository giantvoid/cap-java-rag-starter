# Third-party licenses

The source code in this repository is licensed under Apache-2.0
(copyright holder: Andriy Makarevych). Dependencies keep their own licenses.
This file records the terms that matter for using, redistributing, or later
commercializing the starter. It is not legal advice.

Checked on 2026-12-29.

## SAP Cloud Application Programming Model (CAP)

| Component | Version used here | License |
| --- | --- | --- |
| CAP Java (`com.sap.cds:*`) | 5.2.1 | SAP Developer License 3.2 CAP |
| `@sap/cds-dk` | 10.2.2 | SAP Developer License 3.2 CAP |
| `@sap/cds` (via cds-dk) | 10.x | SAP Developer License 3.2 CAP |

License text: <https://cap.cloud.sap/resources/license/developer-license-3_2_CAP.txt>  
FAQ: <https://cap.cloud.sap/docs/resources/cap-license>

Relevant points:

- CAP libraries that are not published under Apache-2.0 moved to
  **SAP Developer License 3.2 CAP** with CAP v9 (May 2025). CAP Java and the
  CDS compiler/tools used by this project fall under that license.
- Local development, tests, and non-productive demos are allowed as
  *Customer Test Applications*.
- **Productive** use of a CAP application is permitted only when it is
  deployed and operated on SAP BTP or another platform licensed from SAP
  (*Customer Productive Applications*). Running this starter productively
  on a generic host is outside that grant.
- The license prohibits using the CAP materials, and customer applications
  built with them, to train AI models.
- Mass extraction of data from an SAP product into a non-SAP product is
  restricted, except where required for interoperability with an SAP product.
- A later paid “Pro” edition would need a separate legal review of this
  license before any commercial offering.

Some CAP plugins in the wider ecosystem are Apache-2.0. This repository does
not depend on those plugins in M1.

## UI5 / Fiori

These libraries are **not bundled in M1**. They are listed because the MVP
UI (milestone M4) depends on the choice:

| Component | License | Notes |
| --- | --- | --- |
| OpenUI5 (`@openui5/*`) | Apache-2.0 | Preferred UI runtime. Will be served locally; no CDN. |
| UI5 Tooling (`@ui5/cli`) | Apache-2.0 | Build-time only. |
| SAPUI5 | SAP proprietary | Not used. SAPUI5 adds libraries that are not in OpenUI5. |
| Fiori elements for OpenUI5 (`@sap/open.fe`) | SAP Freeware License | Required for Fiori elements List Report / Object Page on OpenUI5. **Not Apache-2.0.** Internal-use restrictions apply. See <https://tools.hana.ondemand.com/sap-freeware-license.txt>. |

The chat view can be built with OpenUI5 alone. The admin UI in the
specification uses Fiori elements, which currently means accepting the
SAP Freeware License for `@sap/open.fe` unless the admin UI is rewritten
with plain OpenUI5 controls.

UI5 must not load scripts, styles, fonts, or images from the public
internet at runtime.

## Other runtime and build dependencies

| Component | License |
| --- | --- |
| Spring Boot and Spring Framework | Apache-2.0 |
| Apache PDFBox 3.0.8 | Apache-2.0 |
| CAP Java PostgreSQL feature (`cds-feature-postgresql`) | SAP Developer License 3.2 CAP |
| PostgreSQL JDBC Driver | BSD-2-Clause |
| H2 Database | MPL-2.0 or EPL-1.0 (dual-licensed) |
| Apache Maven, Maven Wrapper | Apache-2.0 |
| JUnit Jupiter | EPL-2.0 |
| Testcontainers (optional pgvector check) | MIT |
| Node.js packages pulled in by `@sap/cds-dk` | Mixed; see `package-lock.json` and each package |

PostgreSQL and pgvector use the PostgreSQL License. The JDBC driver is a
runtime dependency of M3. The pgvector server image is used only by the
optional Testcontainers check.

## Sample data

Documents added later must be synthetic or freely reusable. Do not commit
personal data, customer documents, API keys, or passwords.
