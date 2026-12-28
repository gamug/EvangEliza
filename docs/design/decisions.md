# Interface design decisions

## Approval

One row for every HTML page in `docs/design/`. `Status` is `pending` or `approved`. While it is `pending`, the other two columns hold `N/A`. `Approved by` is the name or role the user gave, never an agent.

| Page | Status | Approved by | Approved on |
| :--- | :--- | :--- | :--- |
| `index.html` | pending | N/A | N/A |
| `design-choices.html` | pending | N/A | N/A |
| `screens/charlar.html` | pending | N/A | N/A |
| `screens/citation-preview.html` | pending | N/A | N/A |
| `screens/answer-sheet.html` | pending | N/A | N/A |
| `screens/settings-ai.html` | pending | N/A | N/A |
| `screens/saved-chats.html` | pending | N/A | N/A |
| `screens/settings-privacy.html` | pending | N/A | N/A |
| `screens/verse-menu.html` | pending | N/A | N/A |

## Answers

One row for every answer, oldest first. A changed answer gets a new row that names the old one; rows are not edited or deleted.

| No. | Date | Question | Answer | Pages |
| :--- | :--- | :--- | :--- | :--- |
| 1 | 2026-12-28 | How to record the guide checklist items (users, devices, flows, screen states, wording, colours and type, accessibility) that `docs/DESIGN.md` already answers | Reference `docs/DESIGN.md` as approved by gamug on 2026-12-16 and 2026-12-18; ask only what the v2 shape adds | all |
| 2 | 2026-12-28 | Reason and body shown in the Charlar failure banner when the provider server fails (SERVER) | Reason "Motivo: el proveedor de IA tuvo un error."; body "Inténtalo de nuevo en unos minutos. Tu pregunta sigue aquí."; action Reintentar | charlar |
| 3 | 2026-12-28 | What Charlar shows when the answer is truncated | Show the checked answer with a line under it: "La respuesta quedó incompleta porque el proveedor la cortó."; no retry button; citations in the cut part are dropped as usual | charlar |
| 4 | 2026-12-28 | Reason shown in Charlar for an unexpected failure (UNKNOWN) and a storage failure (STORAGE) | One reason for both: "Motivo: ocurrió un error inesperado."; body "Inténtalo de nuevo. Tu pregunta sigue aquí."; action Reintentar | charlar |
| 5 | 2026-12-28 | What the send button does when the question box is empty or only spaces in an AI mode | The send button is disabled (opacity .45) until the box has a letter or digit; nothing is sent and no message appears | charlar |
| 6 | 2026-12-28 | Maximum length of the question box in the AI modes | No limit; only the provider limits apply (the recommended 500-character limit was not chosen) | charlar |
| 7 | 2026-12-28 | How Charlar shows an answer where "Interpretación" or "Tradiciones" appears more than once | Keep the model's order: each heading starts its own section and nothing is merged | charlar |
| 8 | 2026-12-28 | Whether the app collapses the line breaks of a question before sending it (no length limit, answer 6) | Collapse line breaks to single spaces in the request; the chat bubble shows the question as typed; WI-031 builds it with a test, as the plan records | charlar |
| 9 | 2026-12-28 | Anything the user dislikes in other tools that the AI-mode design must avoid | Nothing new; rely on `docs/DESIGN.md` | all |
