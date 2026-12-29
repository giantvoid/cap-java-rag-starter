# Sample data

Synthetic demo documents for the fictional company Northwind Industrial
Components. They contain no personal data and no real customer policies.

| File | Topic |
| --- | --- |
| `travel-policy.md` | Travel approval and hotel limits |
| `it-security-policy.md` | Accounts, encryption, access reviews |
| `product-handbook.md` | XR-200 pump inspection and spare parts |
| `procurement-policy.md` | Purchase orders and receiving |

When `RAG_SEED_SAMPLE_DATA` is true and the document table is empty, the
application loads these files on startup and indexes them.
