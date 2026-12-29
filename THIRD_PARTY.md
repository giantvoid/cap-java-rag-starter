# Third-party licenses

The original source code in this repository is licensed under Apache-2.0
(copyright holder: Andriy Makarevych). That Apache-2.0 grant covers only
this repository's own code.

SAP CAP and Fiori elements dependencies are **not** Apache-2.0. They remain
under SAP's licenses, even though the starter itself is published as
Apache-2.0. Those SAP packages are fetched at build time. Built UI files
are not committed.

Dependencies keep their own licenses. This file records the terms that
matter for using, redistributing, or later commercializing the starter. It
is not legal advice.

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

Some CAP plugins in the wider ecosystem are Apache-2.0. This repository uses
`@cap-js/postgres` at build time to generate the PostgreSQL schema. That
package is Apache-2.0.

## UI5 / Fiori

Milestone M4 bundles these libraries at build time and serves them from the
application. The browser does not load UI5 from a CDN.

| Component | Version used here | License | Notes |
| --- | --- | --- | --- |
| OpenUI5 (`@openui5/*`) | 1.153.0 | Apache-2.0 | UI runtime, including `sap_horizon` fonts and icons. Served locally. |
| UI5 Tooling (`@ui5/cli`) | 4.1.0 | Apache-2.0 | Build-time only. |
| SAPUI5 | — | SAP proprietary | Not used. |
| Fiori elements for OpenUI5 (`@sap/open.fe`) | 1.153.0 | SAP Freeware License | Required for Fiori elements List Report / Object Page on OpenUI5. **Not Apache-2.0.** Internal-use restrictions apply. See <https://tools.hana.ondemand.com/sap-freeware-license.txt>. |
| `sap.fe.base` (`@sapui5/sap.fe.base`) | 1.153.0 | SAP Developer License 3.2 | Runtime dependency of `@sap/open.fe` 1.153.0. Not shipped inside the OpenUI5 collection. |
| `sap.fe.controls` (`@sapui5/sap.fe.controls`) | 1.153.0 | SAP Developer License 3.2 | Runtime dependency of Fiori elements macros. |

The chat view is OpenUI5 only (Apache-2.0). The admin UI uses Fiori elements,
which means accepting the SAP Freeware License for `@sap/open.fe` and the
SAP Developer License for `sap.fe.base` and `sap.fe.controls`.

UI5 must not load scripts, styles, fonts, or images from the public
internet at runtime. `npm run check:ui` and the Maven `verify` phase scan
the built UI for such references.

## Other runtime and build dependencies

| Component | License |
| --- | --- |
| Spring Boot and Spring Framework | Apache-2.0 |
| Apache PDFBox 3.0.8 | Apache-2.0 |
| CAP Java PostgreSQL feature (`cds-feature-postgresql`) | SAP Developer License 3.2 CAP |
| `@cap-js/postgres` 3.1.3 (build-time schema generation) | Apache-2.0 |
| PostgreSQL JDBC Driver | BSD-2-Clause |
| H2 Database | MPL-2.0 or EPL-1.0 (dual-licensed) |
| Apache Maven, Maven Wrapper | Apache-2.0 |
| JUnit Jupiter | EPL-2.0 |
| Testcontainers (optional pgvector check) | MIT |
| Node.js packages pulled in by `@sap/cds-dk` | Mixed; see `package-lock.json` and each package |

PostgreSQL and pgvector use the PostgreSQL License. The JDBC driver is a
runtime dependency. The pgvector server image is used by Docker Compose and
by the optional Testcontainers check.

## Sample data

The files in `sample-data/` are synthetic documents for a fictional company.
Do not commit personal data, customer documents, API keys, or passwords.
