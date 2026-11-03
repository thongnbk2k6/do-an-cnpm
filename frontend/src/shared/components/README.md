Add only components used by multiple features.

Components follow the Figma "UI Component" page (fileKey `210rWL1r9dtFJ69ECeqNvk`). Colors, spacing and radius come from `src/styles/tokens.css`; do not hardcode values.

| Component | Figma | Notes |
|---|---|---|
| `Button` | Button (3:8) | `variant`: primary / secondary / ghost; `to` renders a router link |
| `Badge` | Badge (3:32) | `tone`: success / warning / error / neutral |
| `Input` | Input (3:9) | label + field + inline error; `multiline` for textarea |
| `Breadcrumb` | Breadcrumb | `items: [{ label, to? }]` |
| `Tabs` | status tabs (ADM-07, BLD-04) | `tabs: [{ value, label, count? }]` |
