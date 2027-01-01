# Interface design decisions

## Approval

One row for every HTML page in `docs/design/`. `Status` is `pending` or `approved`. While it is `pending`, the other two columns hold `N/A`. `Approved by` is the name or role the user gave, never an agent.

| Page | Status | Approved by | Approved on |
| :--- | :--- | :--- | :--- |
| `index.html` | approved | gamug | 2026-12-29 |
| `design-choices.html` | approved | gamug | 2026-12-28 |
| `screens/charlar.html` | approved | gamug | 2026-12-29 |
| `screens/citation-preview.html` | approved | gamug | 2026-12-28 |
| `screens/answer-sheet.html` | approved | gamug | 2026-12-28 |
| `screens/settings-ai.html` | approved | gamug | 2026-12-29 |
| `screens/saved-chats.html` | approved | gamug | 2026-12-28 |
| `screens/settings-privacy.html` | approved | gamug | 2026-12-29 |
| `screens/verse-menu.html` | approved | gamug | 2026-12-28 |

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
| 10 | 2026-12-28 | What Charlar shows in an AI mode when no provider or key is configured | Reuse the approved AUTHENTICATION banner ("Motivo: el proveedor de IA rechazó la clave. Revisa la clave en Ajustes > IA..."), which opens Settings > IA; no new wording | charlar |
| 11 | 2026-12-28 | Whether the send button is disabled for a blank question in Buscar too | Yes: disabled (opacity .45) in every mode until the box has a letter or digit | charlar |
| 12 | 2026-12-28 | Whether the answer sheet keeps Guardar | No: the sheet offers Copiar and Compartir; saved chats are kept by the history setting, not by a button | answer-sheet, charlar |
| 13 | 2026-12-28 | Settings > IA status line for the default provider with no key in a debug build (MISSING) | Reuse "Este proveedor necesita tu clave" with an empty field | settings-ai |
| 14 | 2026-12-28 | Settings > IA for a saved key the phone can no longer decrypt (UNREADABLE) | Treated as a missing key: "Este proveedor necesita tu clave" with an empty field so the key is typed again | settings-ai |
| 15 | 2026-12-28 | Whether the answer sheet and the citation preview need a designed failure state | No: copy and share are system actions and a cited verse was already sent from the device, so it can be read | answer-sheet, citation-preview |
| 16 | 2026-12-28 | Whether Settings > IA and Settings > Privacidad need a loading state | No: both read local data and appear at once | settings-ai, settings-privacy |
| 17 | 2026-12-28 | Whether the citation preview needs an empty state | No: it opens only from a verified citation chip, so it always has a verse | citation-preview |
| 18 | 2026-12-28 | What the remove-key dialog says for OpenAI, Gemini and Anthropic, which have no included key | "Se borrará tu clave de este dispositivo. Este proveedor necesita tu clave." (DeepSeek keeps the approved text) | settings-ai |
| 19 | 2026-12-28 | How a Reader with an unreadable key returns to the included key | "Quitar mi clave" shows in the UNREADABLE state too (adds to answer 14) | settings-ai |
| 20 | 2026-12-28 | What happens to an unsaved typed key when the provider changes | It is cleared once the change is saved, so a key is never saved for the wrong provider | settings-ai |
| 21 | 2026-12-28 | What Settings > IA shows when the saved provider cannot be read | The list with none marked, no status line and the key controls disabled; tapping a provider tries again; no new wording | settings-ai |
| 22 | 2026-12-28 | The back label when Settings > IA is opened from Charlar | "Volver a Charlar" (back returns to the chat) | settings-ai |
| 23 | 2026-12-28 | How a removed key is confirmed | The status line changes and TalkBack announces it; no snackbar | settings-ai |
| 24 | 2026-12-28 | Whether screenshots and the recents preview are blocked on Settings > IA | No: the key is masked unless the Reader reveals it | settings-ai |
| 25 | 2026-12-28 | When the "El proveedor rechazó la clave" banner goes away | After a key is saved or removed, or the provider changes | settings-ai |
| 26 | 2026-12-28 | Where the chosen AI provider is saved | A row `ai.provider` in the existing `setting` table, like the theme; no new table or migration | settings-ai |
| 27 | 2026-12-28 | What Settings > IA does with a typed key that has characters no provider accepts | Save it as today; the first question fails as the authentication error and leads back to the screen; no new wording | settings-ai |
| 28 | 2026-12-28 | What the rejected-key banner says for OpenAI, Gemini and Anthropic, which have no included key | "Revisa tu clave." (DeepSeek keeps "Revisa tu clave o vuelve a la clave incluida.") | settings-ai |
| 29 | 2026-12-28 | What the empty key field hint says when the provider has no included key | "Escribe tu clave de API"; the hint "Déjalo vacío para usar la clave incluida" shows only with the included key | settings-ai |
| 30 | 2026-12-29 | Whether the page draws the notice and the prédica dialog | Yes, both; the pages are approved again (TASK-184) | charlar |
| 31 | 2026-12-29 | When "Antes de preguntar" shows (changes U-10) | In any AI mode, also in a chat with messages, until acknowledged | charlar |
| 32 | 2026-12-29 | The notice state cannot be read | Show the card | charlar |
| 33 | 2026-12-29 | When "Antes de crear la prédica" shows (changes U-12) | Once, always, even if the first notice was accepted | charlar |
| 34 | 2026-12-29 | Crear prédica without a checked verse | Disabled until the selection holds a checked verse or a Buscar result | charlar |
| 35 | 2026-12-29 | Mode used by Reintentar | The original mode | charlar |
| 36 | 2026-12-29 | The version cannot be read in an AI mode | "Motivo: ocurrió un error inesperado." | charlar |
| 37 | 2026-12-29 | An answer with nothing left after checking | The same banner, with Reintentar | charlar |
| 38 | 2026-12-29 | Version opened from the preview | The active version | citation-preview |
| 39 | 2026-12-29 | Text of Tradiciones | The model's text only, with the same blocks inside | charlar |
| 40 | 2026-12-29 | Order under the answer | Dropped note, then truncated line | charlar |
| 41 | 2026-12-29 | Compartir and a long question in the answer sheet | Compartir closes the sheet; the question wraps fully | answer-sheet |
| 42 | 2026-12-29 | Copy format | Designer's recommendations accepted; several chips are "(X; Y, RV 1909)"; one ending for a joined copy | answer-sheet, charlar |
| 43 | 2026-12-29 | Preguntar a la IA with separate verses | Fill the whole reference | verse-menu |
| 44 | 2026-12-29 | Messages from several versions in Crear prédica | The version of the last selected message with verses | charlar |
| 45 | 2026-12-29 | A selection over 30,000 characters | "No se pudo crear la prédica" / "Motivo: elegiste demasiados mensajes." / "Elige menos mensajes y vuelve a intentarlo.", no Reintentar | charlar |
| 46 | 2026-12-29 | A prédica cut by the provider | Show it with "La prédica quedó incompleta porque el proveedor la cortó." | charlar |
| 47 | 2026-12-29 | A prédica without any known heading, or without a title | Error banner (the unexpected error) when no heading is known; a missing title is left out | charlar |
| 48 | 2026-12-29 | Back while a prédica is being made | The user's dialog text, exactly as typed, with Continuar and Quedarme, and an Android notification when done; the open points are asked before TASK-188 | charlar |
| 49 | 2026-12-29 | The privacy sentence in Ajustes > IA and Ajustes > Privacidad | Add "Al crear una prédica, también se envían los mensajes que elijas." to both; both pages are approved again | settings-ai, settings-privacy |
| 50 | 2026-12-29 | Prédica failure texts for a provider error and an unexpected error | The approved reasons, with "Tus mensajes siguen seleccionados. Inténtalo de nuevo en unos minutos." and "Tus mensajes siguen seleccionados. Inténtalo de nuevo." | charlar |
| 51 | 2026-12-29 | Selecting messages while a question is being answered | Allowed; Crear prédica stays disabled until the answer arrives | charlar |
| 52 | 2026-12-30 | What Release 1 leaves out of the approved pages | Selecting messages and Crear prédica are built in Release 2 (WI-050). Until then a long-press on a message does nothing, no hint is shown, and Ajustes > IA and Ajustes > Privacidad leave out "Al crear una prédica, también se envían los mensajes que elijas." The pages stay as approved (defers answers 33, 34 and 44 to 51: the selection, the prédica dialog and its notice, the prédica failures and the settings sentence) | charlar, settings-ai, settings-privacy |
| 53 | 2026-12-31 | The field after "Buscar sin conexión" or "Usar el modo Buscar" | Filled with the question only when it is empty, so nothing the Reader typed is lost | charlar |
| 54 | 2026-12-31 | Buttons of an older failure banner while another question runs | Shown dimmed (as the send button); "Abrir ajustes de IA" always works | charlar |
| 55 | 2026-12-31 | A failure at the end of a long chat | The chat scrolls to the banner | charlar |
| 56 | 2026-12-31 | "Abrir ajustes de IA" when no key exists | Opens Ajustes > IA with the rejected-key banner and the key field focused, as for a rejected key (answer 10) | charlar, settings-ai |
| 57 | 2026-12-31 | "Reintentar" on "La búsqueda no está disponible" when a downloaded index (RV 1909, RV 1858) is damaged | The damaged file is deleted and its download starts at once, with no further confirmation; the question is answered meanwhile with exact words and the download card shows the progress | charlar, vector-download |
| 58 | 2026-12-31 | Separate verses in a question ("Juan 3:16, 18-19") | The question reads every group of verses, not only the first, in a small task after Preguntar a la IA (TASK-192); until then only the first group is read and the Reader is not told | charlar |
| 59 | 2026-12-31 | A number after a comma in a question ("Juan 3:16, 18-19") | It is read as more verses of the same chapter when it is higher than the verse before it and exists in the chapter; words may follow, so "Juan 3:16, 20 personas" also reads verse 20 and a lower number is ignored | charlar |
| 60 | 2026-12-31 | Another chapter after a comma ("Juan 3:16, 4:2") | Only 3:16 is read, as before; 4:2 is skipped without telling the Reader | charlar |
| 61 | 2026-12-31 | Whether chats that only used Buscar are saved | Yes, every chat in any mode (FR-034 now says "each Charlar conversation, in any mode") | saved-chats |
| 62 | 2026-12-31 | A question that failed in a chat that is saved | It stays in the open chat with Reintentar and is saved only when it gets a reply, in its original place | saved-chats, charlar |
| 63 | 2026-12-31 | "Guardar historial" turned off inside a chat that is already saved | Nothing more is saved from then; what was saved stays; messages answered while it is off are never saved, even if it is turned on again | saved-chats, settings-privacy |
| 64 | 2026-12-31 | Where chats of seven days or more go in the list | A fourth group "Anteriores", with the date as "12 dic." | saved-chats |
| 65 | 2026-12-31 | A chat that cannot be saved | The notice "No se pudo guardar" with Reintentar; the reply stays on screen and the next save also tries the missing messages | charlar |
| 66 | 2026-12-31 | A saved chat that cannot be opened | The drawer stays open with the notice "No se pudo abrir el chat" and Reintentar; the current chat stays | saved-chats |
| 67 | 2026-12-31 | Opening another chat or Nuevo chat while an answer is on its way | The question is cancelled and not saved | saved-chats, charlar |
| 68 | 2026-12-31 | The Borrar todo subtitle when there is one chat | "Borra el chat guardado." | settings-privacy |
| 69 | 2026-12-31 | Verse words that the AI writes without a tag, in a saved answer | They stay in the saved raw answer, which is what the Reader saw; the verses that were verified are not stored as text (adr-025) | saved-chats, charlar |
| 70 | 2026-12-31 | Saving between TASK-193 and TASK-194, when chats cannot be deleted yet | "Guardar historial" stays on by default; no build goes to testers or Play until TASK-194 | saved-chats |
| 71 | 2026-12-31 | A saved chat whose Bible version is no longer on the phone | The chat does not open: "No se pudo abrir el chat" with Reintentar; the chat stays in the list and can be deleted | saved-chats |
| 72 | 2026-12-31 | Messages that could not be saved, when the Reader leaves that chat | The notice "No se pudo guardar" stays its normal time and Reintentar still saves them into the chat they belong to; if it is not tapped they are lost | charlar |
| 73 | 2026-12-31 | Where the notice "No se pudo guardar" appears in Charlar | Above the text field, at the end of the conversation, so the Reader can keep writing | charlar |
| 74 | 2026-12-31 | Text typed but not sent, on Nuevo chat or when the open chat is deleted | The field is emptied in both cases, the same rule as opening a chat | charlar, saved-chats |
| 75 | 2026-12-31 | Where a reopened saved chat starts | At its last message, so the Reader can keep asking at once | charlar, saved-chats |
| 76 | 2026-12-31 | A question is running and the Reader taps another saved chat that fails to open | The running question is cancelled only when the other chat really opens; if it fails the Reader stays in the current chat and the answer arrives | charlar, saved-chats |
| 77 | 2026-12-31 | A saved chat fails to open while the notice "No se pudo guardar" is showing | The save notice stays, so Reintentar still saves the missing messages; the failed open is only logged by code and the Reader taps the chat again if wanted | charlar, saved-chats |
| 78 | 2026-12-31 | The button that opens the passage on a reopened Buscar result for a reference | It opens at the first stored verse of the result, since the exact target is not stored (no schema change); for a chapter-only reference such as Juan 3 that is verse 1 | charlar, saved-chats |
| 79 | 2026-12-31 | A chat answer could not be saved while the saved chats drawer is open | "No se pudo guardar" shows inside the drawer; after the drawer closes it shows above the text field for its normal time; never in both places | charlar, saved-chats |
| 80 | 2026-12-31 | "No se pudo abrir el chat" shows in the drawer and the Reader closes the drawer | The notice disappears with the drawer; the Reader stays in the current chat and can tap the other chat again | charlar, saved-chats |
| 81 | 2026-12-31 | The Reader taps a saved chat and closes the drawer before it finishes opening | The chat opens anyway because it was asked for; if it fails, "No se pudo abrir el chat" shows above the text field with Reintentar | charlar, saved-chats |
| 82 | 2026-12-31 | Nuevo chat in the drawer | The keyboard does not open; the Reader sees the empty chat and can change mode before writing | charlar, saved-chats |
| 83 | 2026-12-31 | The drawer switch when the setting cannot be read | It shows off with "Los chats nuevos no se guardarán.", which is what happens; tapping it turns it on | charlar, saved-chats |
| 84 | 2026-12-31 | Where the drawer notices appear | Right above the "Guardar historial" row, so the notice and the switch are both seen; this moves the notice from the bottom of the approved page `screens/saved-chats.html` | charlar, saved-chats |
| 85 | 2026-12-31 | The "Guardar historial" row in landscape or with large text | It scrolls with the list in landscape and at 200 % text, so more chats are visible; otherwise it stays fixed at the bottom | charlar, saved-chats |
| 86 | 2026-12-31 | The Reader confirms a deletion in the dialog | The dialog stays open with its buttons off until the deletion ends, then it closes; an error is therefore always seen | charlar, saved-chats |
| 87 | 2026-12-31 | A chat with a very long name in the delete dialog | The name is cut at about 80 characters with an ellipsis; the user asked that any text longer than 80 characters be summarised, applied here to the name | charlar, saved-chats |
| 88 | 2026-12-31 | Borrar todo when there is one chat | The body says "Se borrará 1 chat de este dispositivo. No se puede deshacer."; with more chats it says "Se borrarán 3 chats…" | charlar, saved-chats |
| 89 | 2026-12-31 | A screen reader after Borrar todo in the drawer | It reads "Se borraron todos los chats", the same phrase as in Ajustes > Privacidad; no notice is drawn | charlar, saved-chats |
| 90 | 2026-12-31 | Where the focus goes after a chat is deleted from the drawer | To the title "Chats guardados"; after Cancelar it returns to the button that opened the dialog | charlar, saved-chats |
| 91 | 2026-12-31 | A delete or rename fails while "No se pudo guardar" of the chat is showing | The notice of what the Reader just did shows first; when it closes, "No se pudo guardar" comes back with its Reintentar | charlar, saved-chats |
| 92 | 2026-12-31 | Where the drawer notices sit in landscape or at 200 % text | Fixed between the list and the footer, always visible; "Guardar historial" and "Borrar todo" still scroll with the list; this changes row 85 for the notices only | charlar, saved-chats |
| 93 | 2026-12-31 | A chat that showed a notice is deleted | Its notice ("No se pudo abrir el chat" or "No se pudo guardar") disappears with the chat | charlar, saved-chats |
| 94 | 2026-12-31 | A rename fails | The field stays open with what the Reader typed and "No se pudo guardar" with Reintentar, which saves what the field says; Cancelar brings back the old name; this refines the approved page, which only says the old title is kept | charlar, saved-chats |
| 95 | 2026-12-31 | The name field is emptied | The ✓ button is off until the Reader writes something | charlar, saved-chats |
| 96 | 2026-12-31 | The Reader leaves a rename without saving (Atrás, another chat, closing the drawer) | The text is discarded without asking, as with Cancelar; Atrás only leaves the field and the next Atrás closes the drawer | charlar, saved-chats |
| 97 | 2026-12-31 | Cambiar nombre is tapped | The keyboard opens at once with the cursor at the end of the name | charlar, saved-chats |
| 98 | 2026-12-31 | The Listo key of the keyboard in a rename | It saves the name, like ✓; with an empty field it does nothing | charlar, saved-chats |
| 99 | 2026-12-31 | A screen reader after a rename is saved | The focus returns to the button of that chat and reads the new name, "Opciones de <nombre>" | charlar, saved-chats |
