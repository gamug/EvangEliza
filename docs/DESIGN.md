# Evangeliza design

This document is the UX/UI design of Release 1 (FR-027, WI-013). TASK-032 creates only the Decisions section, from the brainstorming session with the user. The screen inventory, the visual system, the per-screen specifications and the mockups are written in the later tasks of WI-013 (TASK-033 and after), and only after the user confirms this section.

Line numbers of `.sdd/` files cited in this document refer to commit fa2796a (before the SDD v2 upgrade of WI-042). Do not renumber them.

## Decisions

Every answer below was given by the user on 2026-12-15 in the TASK-032 brainstorming session, one question group at a time. Answers marked "recommended" were the option the assistant recommended, and the user chose it. Decisions that depend on a later approval are listed under "Open items".

### Group A: tone and references

- Tone: calm and reverent, with warm and respectful Spanish.
- References the user likes: the YouVersion Bible app (familiar reading with themes), the Kindle and Apple Books readers (paper-like reading with sepia and adjustable type), and the Notion, Bear and iA Writer minimal editorial style (calm, typographic, white space).

### Group M: visual direction

- Mood: warm paper, editorial. Soft off-white and ink tones, generous margins, a restrained accent, like a well-set printed Bible. Recommended.
- Accent color: deep burgundy or wine, shared by the light, dark and sepia themes (the palette of each theme is designed in TASK-034). Recommended.
- Typography: a bundled serif for the reading text and the system sans for the interface. The exact fonts are proposed in the mockups and approved in TASK-042, because a bundled font is a dependency with a license. Recommended.
- Shape, elevation and motion: soft corners (about 12 to 16 dp), thin borders or very light shadows, gentle motion (short fades and sheet slides, with reduced motion respected), and an airy density. Recommended.

### Group B: navigation

- The Settings tab is called "Ajustes". Recommended.
- The bottom bar has three tabs: Leer, Charlar and Ajustes (2026-12-18, WI-038/WI-039; Buscar is the default mode of Charlar). It had four tabs until WI-039.
- Saved chats live in a history drawer inside Charlar, opened from the top-left menu icon like the history of ChatGPT and Claude (new chat, rename, delete).
- Reading history and the bookmarks and notes list live in a drawer inside Leer.
- Q12: Release 1 has a simple list of bookmarks and notes (book, chapter and verse, and a snippet of the note). Recommended. Approved by the user on 2026-12-17 (TASK-068).

### Group C: reader

- Layout: paragraph flow with small superscript verse numbers, and every verse is still tappable. Recommended.
- Chapters: swipe left and right within one book, with visible previous and next buttons (swipe removed on 2026-12-16, restored by the user on 2026-12-17, WI-037). The book picker is a full-screen sheet with a book grid grouped into Old and New Testament, then a chapter grid. Recommended.
- Font size: 7 steps from 14 to 30 sp, and the default line spacing is 1.5 times the size, with a small setting for tighter or looser lines. The system font scale is respected.
- Decorative initial: the first letter of the first verse of each book (chapter 1 only) is a large blackletter initial, in the style of the alphabet image the user referenced.
- The referenced image is hand-drawn third-party artwork, so the glyphs are not copied. The mockups use an open-license blackletter display font with a similar character, and the user chooses among two or three candidates in the mockup review. Candidates to propose: UnifrakturCook, Pirata One and Grenze Gotisch, all under the SIL Open Font License. The chosen font is a bundled font, so its license is recorded in TASK-042.
- Highlights: 4 soft highlight colors that work on the three themes. A bookmark shows as a small ribbon icon and a note as a dot in the margin, so color is never the only signal. Recommended.
- The sepia palette is designed in TASK-034.

### Group D: verse menu

- The verse menu is a bottom sheet with the seven FR-010 actions and Compartir (eight rows; see screen decision Q1 and the S-08 table). A plain tap on a verse opens it (approved 2026-12-17, TASK-068).
- The user can select several verses, by tapping more verses to extend the selection, and the sheet acts on the whole selection. Recommended.
- Copiar versículo copies the text and then, on a new line, the reference and the version, for example "Génesis 1:1 (RV 1909)". A range is joined and shown as "Génesis 1:1-3". Recommended.
- Q11: Añadir a sermón is shown but disabled in Release 1, with an explanation that it arrives in a later release. Recommended. Approved by the user on 2026-12-17 (TASK-068).

### Group E: Buscar (modo de Charlar)

Revised on 2026-12-18 (WI-039, user decision): Buscar is a mode of the Charlar chat, not a tab. The first approved wording is kept below with a note where it was superseded.

- Buscar finds exact words and references only, offline, without vectors; the results are cards in Bible order (U-5). A reference such as "Juan 3:16" opens the verse. (Before WI-039: one query box served meaning, reference and exact words, with "Coincidencias exactas" above the meaning results. Recommended.)
- (Superseded 2026-12-18, WI-039: relevance is no longer shown, because Buscar has no meaning search and so no score. Before: a thin bar plus a word label, Muy relevante, Relevante or Posible.)
- The maximum result count (default 15) applies to the Buscar matches and to the retrieval of Buscar en detalle, and is changed in Ajustes under Buscar, from 5 to 30, and not on the chat screen. Recommended.
- The one-time vector download is a card that explains the size and Wi-Fi use, with progress, pause and retry. It shows in the AI modes only (Buscar en detalle, and Pensamiento profundo from Release 4), never in Buscar (U-6).

### Group F: Charlar

- Layout: the user's messages are bubbles and the assistant's answers are full width, like a document. Each cited verse is a tappable chip with the "Verificada" label shown only for citations the app confirmed. Recommended.
- Dropped citations: a quiet note under the answer, "Se omitieron N citas que no pudieron verificarse", with a details link. Recommended.
- Answer structure: a quoted verse is an indented serif block with its reference, the explanation is normal text, and the interpretation sits under a labelled "Interpretación" heading. Recommended.
- Failure and privacy: an inline error with "Reintentar", a notice in any AI mode until acknowledged (U-10, WI-031) that the question and the verses are sent to the provider, and the same as a small line in the AI section of Ajustes. Recommended.
- The preview sheet is a bottom sheet that shows the answer with its citations and the actions Copiar, Compartir and Guardar. Recommended.
- One chat view with an effort list box below the chat box (WI-039, user decision 2026-12-18): Buscar (default, offline), Buscar en detalle (the provider expands the query, at most 3 rounds and 60 s) and Pensamiento profundo (disabled, "llega en una versión posterior").
- The privacy notice S-14 shows in any AI mode until acknowledged (U-10, revised by WI-031).
- A long-press selects messages; the selection bar offers Copiar, Compartir and Crear prédica, and the prédica is a message in the chat (U-20; WI-039, user decision 2026-12-18). No sermon project is created.

### Group G: Settings

- Section order: Versiones, Lectura, Buscar, IA, Privacidad, and Licencias y acerca de. Recommended.
- The API key field is masked with a show and hide eye, and a status line says "Usando la clave incluida" or "Usando tu clave". Recommended.

### Group H: first run

- The first import shows a calm full-screen progress with the app mark and a short message with no verse text. It shows its steps (preparing the text, indexing) and an estimated progress, and the reader opens at Génesis 1 when it ends. Recommended.
- There is no welcome carousel. A single short dismissible card on the reader explains the three tabs (four until WI-039) and is never shown again. Recommended.

### Group I: states and copy

- Light confirmations and errors use snackbars, and dialogs are only for destructive or blocking choices such as deleting a chat or removing the key. Recommended.
- The copy uses "tú". Recommended.
- The Spanish is neutral Latin American. Recommended.

### Group J: accessibility

- Contrast meets WCAG AA everywhere, and AAA for the reading text where possible.
- Every control has a TalkBack label.
- Layouts survive a 200 percent font scale.
- Dynamic color is off, so the burgundy accent and the sepia theme stay consistent. Recommended.

### Group K: mockup conventions

- Each mockup has a toolbar with a toggle for Light, Dark and Sepia and a state selector, one phone frame, and a "side by side" button to compare the three themes. Recommended.
- The frame is a modern phone 412 dp wide, with small numbered annotations that link to AC IDs and can be hidden. Recommended.

### Group L: brand

- The app name is "Evangeliza".
- The launcher icon is a burgundy rounded square with a blackletter "E" initial in cream. The final art is approved in the mockups. Recommended.

### Open items

- The exact bundled fonts (the reading serif and the blackletter initial) and their licenses: proposed in the mockups, approved in TASK-042. It blocks TASK-034 only for the final font tokens.
- The Spanish copy that is not given verbatim in SPEC.md is a proposal until the user approves it in TASK-042.
- Reference device for WI-010: the user named a Samsung Galaxy S24 FE, which has 8 GB of RAM, and decided on 2026-12-15 to use it with the app's memory limited to simulate a 4 GB phone. This amends Q2 (a physical 4 GB phone of about 2021) and is recorded in `.sdd/PLAN.md`. The way the limit is applied is designed in WI-010. This item belongs to WI-010 and not to the design.

## Screen inventory

This section lists every Release 1 screen, sheet, dialog and state (TASK-033, AC-FR027-03, AC-FR002-01). Visible Spanish titles that are not given in SPEC.md were proposals until the user approved them in TASK-042 (2026-12-16); all are now marked "(aprobada)".

Count rule: only the rows with a file name in the Mockup column are their own view and have their own file under `docs/design/`. Rows marked "estado en X" are states shown inside X and have no file of their own. A retired row with "–" in the Mockup column has no file. TASK-041 checks that the number of `docs/design/*.html` files equals the own-file rows plus `index.html`.

General back rule: system back closes the topmost dialog, then a sheet, then a drawer. After that it pops the tab's own stack. At a tab root it follows Q11 (see the screen decisions below). Snackbars (DESIGN.md:73) are not views and not back entries.

| ID | Nombre | Tipo | FR | AC | Entrada | Atrás | Mockup |
|---|---|---|---|---|---|---|---|
| S-01 | Preparando tu Biblia (importación inicial) (aprobada) | full screen, no bottom bar | FR-002, FR-027 | AC-FR002-01, AC-FR027-01 | first launch with no imported version (PLAN.md:140, :280) | no in-app back; system back leaves the app; import is transactional and idempotent (PLAN.md:280) | first-run.html (TASKS.md:417) |
| S-02 | Lector (capítulo) (aprobada) | Leer tab root | FR-002, FR-003, FR-004, FR-005, FR-011 | AC-FR002-01, AC-FR003-01, AC-FR004-01, AC-FR004-02, AC-FR005-01, AC-FR011-01 | launch at the last position (AC-FR005-01); end of S-01 at Génesis 1 (DESIGN.md:68); Leer tab; S-04, S-06, S-07, S-13, S-15 | start destination: system back exits the app (arrivals from other tabs follow Q11) | reader.html (TASKS.md:363) |
| S-03 | Tarjeta de las pestañas (aprobada; texto revisado en WI-039, aprobada) | card on S-02, shown once (DESIGN.md:69) | FR-027 | AC-FR027-01 | first S-02 after S-01 | not a back entry; dismissed only by its close control, never shown again | estado en reader.html |
| S-04 | Selector de libro y capítulo (aprobada) | full-screen: book grid grouped Antiguo/Nuevo Testamento, then chapter grid, then optional verse grid (DESIGN.md:32; Q3) | FR-003, FR-007 | AC-FR003-01, AC-FR003-02, AC-FR007-01 | tap the book and chapter title in the S-02 top bar (Q3) | verse grid to chapter grid to book grid, then close to S-02 unchanged | picker.html (TASKS.md:364) |
| S-05 | Pasaje no disponible (aprobada) | banner inside S-04 (Q8) | FR-003 | AC-FR003-02 | a passage not in the active version (history, typed reference, citation, version change) | the picker opens on available books/chapters; close leaves the reading position unchanged (SPEC.md:179) | estado en picker.html |
| S-06 | Historial de lectura (aprobada) | tab 1 of the Leer drawer (DESIGN.md:26; Q2) | FR-005 | AC-FR005-02 | menu icon top-left in S-02 | closes the drawer | history.html (TASKS.md:365) |
| S-07 | Marcadores y notas (aprobada) | tab 2 of the Leer drawer; simple list (DESIGN.md:27) | FR-011 | AC-FR011-01, AC-FR011-02 | the same drawer | closes the drawer | annotations.html (TASKS.md:380) |
| S-08 | Menú del versículo (aprobada) | bottom sheet, multi-select (DESIGN.md:41-42); eight actions: Copiar versículo, Guardar, Resaltar (4 colours), Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, Añadir a sermón (disabled, DESIGN.md:44), Compartir | FR-010, FR-011, FR-012 | AC-FR010-01, AC-FR010-02, AC-FR011-01, AC-FR011-02, AC-FR012-01 | tap a verse in S-02 (reader only, Q1c) | closes the sheet and clears the selection | verse-menu.html (TASKS.md:377); highlight colours and the "No se pudo guardar" snackbar are states here |
| S-09 | Editor de nota (aprobada) | bottom sheet (Q12) | FR-011, FR-012 | AC-FR011-01, AC-FR012-01 | Añadir nota in S-08; a note in S-07 | discard dialog if text is unsaved (DESIGN.md:73) | note-editor.html (TASKS.md:379) |
| S-10 | Confirmar quitar marca (aprobada) | dialog (destructive choice, DESIGN.md:73) | FR-011 | AC-FR011-02 | an already-applied action in S-08 (PRODUCT.md:136-137) | back = Cancelar | estado en note-editor.html (TASKS.md:379) |
| S-11 | Buscar (retirada, fusionada en S-13) | retired 2026-12-18 (WI-039); the Buscar tab and its screen no longer exist: Buscar is a mode of S-13 | – | – | – | – | – (buscar.html borrado en WI-039) |
| S-12 | Descarga de vectores (aprobada) | card inside S-13 in Buscar en detalle or Pensamiento profundo, between the chat and the field, while the active version has no vectors (U-6): size, Wi-Fi, progress, pause, retry (DESIGN.md:51) | FR-045, FR-046 | AC-FR045-01, AC-FR045-02 (failed-check state), AC-FR046-01 | AI mode with a version without vectors; S-18 status line (Q6) | not a back entry | vector-download.html (TASKS.md:393) |
| S-13 | Charlar | Charlar tab root: one chat; the mode list box below the field (Buscar, Buscar en detalle, Pensamiento profundo disabled); Buscar result cards; AI answers with Verificada chips, dropped-citation note, "Interpretación" heading, inline errors with "Reintentar"; message selection with Copiar, Compartir and Crear prédica, whose result is a message in the chat (DESIGN.md:55-60) | FR-006, FR-013, FR-014, FR-015, FR-016, FR-017, FR-018, FR-019, FR-020, FR-021, FR-022, FR-025, FR-034, FR-038, FR-046, FR-048, FR-049, FR-051 | AC-FR013-01, AC-FR014-01, AC-FR014-03, AC-FR015-01, AC-FR015-02, AC-FR016-01, AC-FR017-01, AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR025-02, AC-FR034-02, AC-FR038-01, AC-FR046-01, AC-FR048-04, AC-FR049-01, AC-FR049-02, AC-FR049-03, AC-FR051-01, AC-FR051-02, AC-FR051-03 | Charlar tab; Preguntar a la IA and Buscar pasajes relacionados in S-08; the Buscar button of the S-02 selection toolbar; the S-18 status line; a chat from S-16 (U-17) | Q11 | charlar.html (TASKS.md:404) |
| S-14 | Aviso de privacidad (aprobada) | inline card above the input in any AI mode, also in a chat with messages, with "Entendido", until acknowledged and never in Buscar (DESIGN.md:58; Q9; U-10; WI-031); a dialog variant shown once before the first Crear prédica (U-12) | FR-014, FR-018, FR-027, FR-051 | AC-FR027-01 | an AI mode is active and the notice is not acknowledged; the first Crear prédica | not a back entry | estado en charlar.html |
| S-15 | Vista previa de cita (aprobada) | bottom sheet: verse, reference, Abrir capítulo (PRODUCT.md:708; Q10) | FR-019 | AC-FR019-01 | tap a "Verificada" chip in an answer or a prédica message of S-13 | closes the sheet | citation-preview.html (TASKS.md:405) |
| S-24 | Hoja de la respuesta (aprobada) | bottom sheet: the answer with Copiar and Compartir (DESIGN.md:59; Q10; no Guardar, WI-031) | FR-019, FR-034 | AC-FR019-01, AC-FR034-01 | answer actions in S-13 | closes the sheet | answer-sheet.html (new, Q10) |
| S-16 | Chats guardados (aprobada) | Charlar drawer, top-left menu icon: new chat, rename, delete, Borrar todo, Guardar historial; each row shows the chat's mode (U-15); delete and Borrar todo confirm in a dialog (DESIGN.md:25, :73; TASKS.md:418) | FR-034, FR-035 | AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03 | menu icon in S-13 | closes the drawer (a dialog closes first) | saved-chats.html (TASKS.md:418) |
| S-17 | Ajustes | Ajustes tab root list; order Versiones, Lectura, Buscar, IA, Privacidad, Licencias y acerca de (DESIGN.md:63) | FR-027 | AC-FR027-01 | Ajustes tab | Q11 | settings.html (new, Q5) |
| S-18 | Versiones | sub-screen; license note per version; the 1858 alert as a confirm dialog (PRODUCT.md:100-101, DESIGN.md:73); "No se pudo cargar esta versión" snackbar; vectors status line (Q6) | FR-006, FR-007, FR-008, FR-009, FR-045 | AC-FR006-01, AC-FR006-02, AC-FR007-01, AC-FR007-02, AC-FR008-01, AC-FR009-01 | S-17 | back to S-17 | settings-versions.html (TASKS.md:419) |
| S-19 | Lectura | sub-screen: theme, 7 font steps 14 to 30 sp, line spacing (DESIGN.md:33) | FR-004 | AC-FR004-01, AC-FR004-02 | S-17 | back to S-17 | settings-reading.html (TASKS.md:419) |
| S-20 | Buscar (ajustes) (aprobada) | sub-screen: maximum results 5 to 30, default 15 (DESIGN.md:50) | FR-013 | AC-FR013-01 | S-17 | back to S-17 | settings-search.html (new, Q5) |
| S-21 | IA | sub-screen: provider list; masked key with an eye toggle; status "Usando la clave incluida" or "Usando tu clave"; privacy line; remove-key dialog (DESIGN.md:58, :64, :73) | FR-023, FR-024, FR-025 | AC-FR023-01, AC-FR024-01, AC-FR024-02, AC-FR025-02, AC-FR021-03 (target) | S-17; the authentication error in S-13 (PRODUCT.md:252) | back to the screen it came from (S-17, or S-13 per Q11) | settings-ai.html (TASKS.md:419) |
| S-22 | Privacidad | sub-screen: Guardar historial, Borrar todo with a dialog | FR-026, FR-034, FR-035 | AC-FR034-01, AC-FR035-01 | S-17 | back to S-17 | settings-privacy.html (TASKS.md:419) |
| S-23 | Licencias y acerca de | sub-screen; third-party licenses incl. fonts | FR-008, FR-027 | AC-FR027-01 | S-17 | back to S-17 | settings-about.html (new, Q5) |

File count: the file names fixed by TASKS.md:363-419 are 16 (reader, picker, history, verse-menu, note-editor, annotations, buscar, vector-download, charlar, citation-preview, first-run, saved-chats, settings-versions, settings-reading, settings-ai, settings-privacy). The answers add 4 (settings.html, settings-search.html, settings-about.html, answer-sheet.html). That makes 20 own-file rows (S-03, S-05, S-10 and S-14 are states and have no file). With `index.html` the folder `docs/design/` held 21 HTML files. WI-039 revises this: buscar.html is deleted in WI-039 (S-11 is retired and has no file). That makes 19 own-file rows (S-03, S-05, S-10 and S-14 are states; S-11 has no file), and with index.html docs/design/ holds 20 HTML files. TASK-041 used the first count: its text (TASKS.md, TASK-041 Action) states the rule "the inventory count plus the index" and no number.

### Screen decisions (TASK-033)

Each decision below was recorded on 2026-12-16. "Confirmed by the user" means the user answered the question. "Default, approved at the TASK-042 review" means the orchestrator applied a default that the user has not yet confirmed.

- Q1, 2026-12-16, confirmed by the user: the verse menu has the seven FR-010 labels verbatim in FR-010 order plus Compartir as an eighth action. "Marcar" in Group D becomes Guardar and "Nota" becomes Añadir nota. SPEC.md and PRODUCT.md are unchanged.
- Q1b, 2026-12-16, default, approved at the TASK-042 review: Preguntar a la IA opens a new chat in S-13 with the reference in the input, not sent. Buscar pasajes relacionados opens S-11 with the verse text as the query and runs it. Revised on 2026-12-18 (WI-039, U-17): Preguntar a la IA opens a new chat in S-13 in Buscar en detalle with "<referencia> " in the field, not sent; Buscar pasajes relacionados opens a new chat in S-13 in Buscar en detalle with "Pasajes relacionados con <referencia>" in the field, not sent (S-14 first if never acknowledged).
- Q1c, 2026-12-16, default, approved at the TASK-042 review: the verse menu opens from the reader only in Release 1.
- Q2, 2026-12-16, confirmed by the user: one Leer drawer from a top-left menu icon (the same as Charlar) with two tabs, Historial and Marcadores y notas. history.html and annotations.html each show one tab.
- Q3, 2026-12-16, default, approved at the TASK-042 review: the picker opens by tapping the book and chapter title in the S-02 top bar. The steps are book, chapter and an optional verse grid that can be skipped.
- Q4, 2026-12-16, default, approved at the TASK-042 review: version and reading controls are only in Ajustes > Versiones and Lectura, with no extra view.
- Q5, 2026-12-16, confirmed by the user: the root list settings.html plus six sub-screens, adding settings-search.html and settings-about.html. The bottom bar stays visible on the sub-screens. License notes are in S-18 and third-party licenses (fonts) in S-23.
- Q6, 2026-12-16, default, approved at the TASK-042 review: S-18 shows a status line "Búsqueda por significado: requiere descarga" with a button to the S-12 card. The download runs only from the S-12 card. Revised on 2026-12-18 (WI-039): the button opens S-13 in Buscar en detalle with the S-12 card.
- Q7, 2026-12-16, default, approved at the TASK-042 review: the model loads in the background after the reader opens, and S-11 shows "Preparando la búsqueda…" until it is ready. Revised on 2026-12-18 (WI-039, U-7): the model loads in the background and the phrase "Preparando la búsqueda…" is dropped; Buscar needs no model, and Buscar en detalle shows its three phases.
- Q8, 2026-12-16, default, approved at the TASK-042 review: S-05 is a banner in picker.html. The picker opens on available books and chapters and the reader stays put. There is no new file.
- Q9, 2026-12-16, default, approved at the TASK-042 review: S-14 is an inline card above the input (in any AI mode until acknowledged, U-10, WI-031) with "Entendido", a state in charlar.html.
- Q10, 2026-12-16, confirmed by the user: two sheets, citation-preview.html (verse, reference, Abrir capítulo) and a new answer-sheet.html (the answer with Copiar, Compartir, Guardar). Guardar saves the answer as a note attached to the chat; this part is to be confirmed in TASK-042.
- Q11, 2026-12-16, default, approved at the TASK-042 review: back returns to the origin tab with its state kept. At the root of Buscar, Charlar or Ajustes back goes to Leer. At the Leer root back exits the app. Revised on 2026-12-18 (WI-039): at the root of Charlar or Ajustes back goes to Leer.
- Q12, 2026-12-16, default, approved at the TASK-042 review: the note editor is a bottom sheet, and back with unsaved text shows a discard dialog.

## Navigation map

```text
Arranque
├── sin versión importada → S-01 Preparando tu Biblia → S-02 Génesis 1 (Reina Valera Gómez 2004) + S-03 (una vez)
└── con datos → S-02 en la última posición (AC-FR005-01)

Barra inferior (DESIGN.md:24): Leer | Charlar | Ajustes (oculta en S-01 y S-04)

Leer
└── S-02 Lector
    ├── menú top-left → cajón con pestañas
    │   ├── S-06 Historial → entrada → S-02 en ese pasaje
    │   └── S-07 Marcadores y notas → elemento → S-02 en el versículo
    ├── título libro/capítulo → S-04 libro → capítulo → (versículo opcional) → S-02
    │   └── pasaje inexistente → banner S-05
    ├── deslizar o botones anterior/siguiente → capítulo vecino del mismo libro (DESIGN.md:32)
    ├── mantener pulsado el texto → selección libre → Copiar, Compartir, Buscar (S-13 modo Buscar, texto en el campo, desde WI-024)
    └── tocar versículo(s) → S-08 Menú del versículo
        ├── Copiar versículo → portapapeles + snackbar (formato DESIGN.md:43)
        ├── Guardar
        ├── Resaltar (4 colores) → S-02 con indicador
        ├── acción ya aplicada → S-10 Confirmar quitar marca
        ├── Añadir nota → S-09 Editor de nota
        ├── Preguntar a la IA → S-13 modo Buscar en detalle (chat nuevo)
        ├── Buscar pasajes relacionados → S-13 modo Buscar en detalle (chat nuevo, no se envía)
        ├── Añadir a sermón → deshabilitado con explicación (DESIGN.md:44)
        └── Compartir

Charlar
└── S-13 Charlar (un chat; modo Buscar por defecto)
    ├── menú top-left → S-16 Chats guardados (cada chat con su modo)
    ├── lista de modo (debajo del campo): Buscar | Buscar en detalle | Pensamiento profundo (deshabilitado)
    ├── modo Buscar (sin red, sin vectores)
    │   ├── palabras → tarjetas en orden bíblico → Abrir capítulo → S-02 (AC-FR015-02)
    │   └── referencia ("Juan 3:16") → S-02 en el versículo + su tarjeta
    ├── modo Buscar en detalle
    │   ├── versión sin vectores → tarjeta S-12
    │   ├── modo de IA sin aviso aceptado → S-14 (hasta aceptarlo)
    │   ├── chip Verificada → S-15 → Abrir capítulo → S-02
    │   ├── acciones de la respuesta → S-24
    │   └── error de autenticación → S-21
    └── mantener pulsado un mensaje → barra de selección: Copiar | Compartir | Crear prédica → prédica como mensaje del chat

Ajustes
└── S-17 Ajustes
    ├── S-18 Versiones (sin vectores → S-13 Buscar en detalle con S-12)
    ├── S-19 Lectura
    ├── S-20 Buscar
    ├── S-21 IA
    ├── S-22 Privacidad
    └── S-23 Licencias y acerca de
```

Old tab names in PRODUCT.md map to the Group B tabs: "La Biblia" (PRODUCT.md:50, TASKS.md:340) = Leer; "Search tab" (PRODUCT.md:161) = the Buscar mode of Charlar (WI-039); "Chat tab" (PRODUCT.md:199) = Charlar; "Settings" = Ajustes (DESIGN.md:23-24); Settings → Bible → Version (PRODUCT.md:90) = Ajustes > Versiones; Settings → AI (PRODUCT.md:238) = Ajustes > IA; Settings → Privacy and Chat history (PRODUCT.md:464) = Ajustes > Privacidad and the saved-chats drawer.

## First-run flow

1. First launch with no version in the database shows S-01. The CSV texts are copied into the assets at build time and imported on first launch (PLAN.md, Q8, approved on 2026-12-16; adr-016). The importer runs off the UI thread, is transactional and idempotent, and leaves no partial version (PLAN.md:280). All three versions are imported (PLAN.md:285).
2. S-01 shows the app mark, a short message with no verse text, its steps (preparing the text, indexing) and an estimated progress (DESIGN.md:68). Its error state with retry is specified in TASK-039 (TASKS.md:417).
3. The default active version is Reina Valera Gómez 2004 (adr.md:174). Its model and vectors ship in the install (adr.md:180; docs/spikes/rsk-018-play-size.md, section "Delivery chosen"), so offline search works from the first launch (adr.md:184).
4. Model loading runs off the UI thread (PLAN.md:110, :135). Per Q7 it loads in the background after the reader opens, and Buscar needs no model, so S-13 in Buscar mode is usable at once (WI-039, U-7).
5. When the import ends the reader opens at Génesis 1 (DESIGN.md:68; PRODUCT.md:54). There is no welcome carousel. The single dismissible card S-03 explains the three tabs and is never shown again (DESIGN.md:69).
6. The AI uses the included key until the Reader enters their own (PRODUCT.md:249). S-14 appears in any AI mode until acknowledged (DESIGN.md:58; U-10, WI-031).
7. Later launches skip S-01 and S-03 and restore the last position (AC-FR005-01).

## Requirement mapping

| FR | Pantallas | Parte no visual y motivo |
|---|---|---|
| FR-002 | S-01, S-02 | local database (WI-015) |
| FR-003 | S-02, S-04, S-05 | 1-second render time is measured, not drawn |
| FR-004 | S-02, S-19 | – |
| FR-005 | S-02, S-06 | position persistence |
| FR-006 | S-18; applies to S-02, S-13 | persistence (AC-FR006-02) |
| FR-007 | S-18 (alert), S-04 (only New Testament books) | – |
| FR-008 | S-18, S-23 | AC-FR008-02 is the Play listing (WI-035), not an app screen |
| FR-009 | S-18 (snackbar) | keeping the previous version |
| FR-010 | S-08 | 200 ms timing |
| FR-011 | S-02, S-07, S-08, S-09, S-10 | version-independent verse ID |
| FR-012 | S-08, S-09 (snackbar) | no partial data (transaction) |
| FR-013 | S-13 (recuperación en Buscar en detalle), S-20 | on-device embedding; 2-second timing |
| FR-014 | S-13 (modo Buscar; S-14 antes de los modos de IA) (offline, AC-FR014-01) | AC-FR014-02: no network request is a property tested in WI-023 and WI-033 |
| FR-015 | S-13 (tarjetas de Buscar) | – |
| FR-016 | S-13 (Buscar) → S-02 | reference parsing |
| FR-017 | S-13 (banner en modos de IA) | – |
| FR-018 | S-13 (Buscar en detalle), S-14 | AC-FR018-01: retrieval and request content (WI-029) |
| FR-019 | S-13, S-15, S-24 | verification logic (WI-030) |
| FR-020 | S-13 (unlinked citation, dropped-citation note) | AC-FR020-02 integrity test |
| FR-021 | S-13 → S-21 | the 60 s timer |
| FR-022 | S-13 ("Interpretación" heading) | AC-FR022-01: the instructions inside the request |
| FR-023 | S-21 | URL and model are set without being shown |
| FR-024 | S-21 | encrypted storage (AC-FR024-02) |
| FR-025 | S-21 (masked), S-13 (errors) | AC-FR025-01: logs |
| FR-026 | S-22 | non-visual: the inventory has no account or sign-in screen, and that absence is the design; local-only storage |
| FR-027 | every screen (copy in TASK-040) | AC-FR027-02: API 26 smoke run (WI-033); AC-FR027-03: approval gate (TASK-042) |
| FR-034 | S-13, S-16, S-22, S-24 | – |
| FR-035 | S-16, S-22 | permanent deletion |
| FR-038 | S-13 (Buscar) | AC-FR038-02: text normalization (WI-022) |
| FR-045 | S-12 (en S-13, modos de IA), S-18 | AC-FR045-02: header check (WI-021); only its failure state is visible |
| FR-046 | S-12; S-13 Buscar keeps working | resume logic (WI-025) |
| FR-047 | S-02 | swipe thresholds and gesture arbitration (ChapterSwipe) |
| FR-048 | S-02 (selección libre), S-13 (llegada en modo Buscar) | no network request (AC-FR048-04) |
| FR-049 | S-13 (lista de modo, modo Buscar, Buscar en detalle, Pensamiento profundo deshabilitado), S-12, S-14 | the 3-round and 60 s budget and query expansion (WI-029) |
| FR-051 | S-13 (barra de selección, mensaje de prédica) | AC-FR051-02 verification (WI-030) |

Completeness (revised on 2026-12-18, WI-039): the Release 1 requirements of the PLAN.md Release 1 row are FR-002 to FR-027 (26 requirements), FR-034, FR-035, FR-038, FR-045 and FR-046 (5) and FR-047, FR-048, FR-049 and FR-051 (4), which makes 35. FR-001 (initialization, SPEC.md:5-15) is excluded (1). The requirements FR-028 to FR-033 (6), FR-036 and FR-037 (2), FR-039 to FR-044 (6) and FR-050 (1) belong to later releases and are excluded (15). Check: 35 + 15 + 1 = 51 (FR-001 to FR-051). The disabled "Añadir a sermón" in S-08 points ahead to FR-030 (Release 2; DESIGN.md:44). FR-050 (Release 4) has no screen; S-13 shows the disabled Pensamiento profundo row (AC-FR049-03).

## Visual system

TASK-034 (AC-FR027-03, AC-FR004-01, AC-FR004-02). This section follows Decisions groups M, C and J and the reader preview the user approved on 2026-12-16. The values that changed from the preview are listed in "Changes from the approved preview" and are confirmed at TASK-042. The font tokens are placeholders until TASK-042.

### Token naming

Every token is a CSS custom property (for example --on-accent), declared in [data-theme=light|dark|sepia] blocks in the mockups. Compose (WI-014) uses the same name in camelCase without dashes (--on-accent becomes onAccent, --hl-y becomes hlY) and the same hex: CSS #RRGGBB is Color(0xFFRRGGBB) and CSS #RRGGBBAA is Color(0xAARRGGBB). Dynamic color is off (group J). --page is mockup-only (the backdrop outside the phone frame) and has no Compose token.

### Color tokens

| Token | Light | Dark | Sepia | Use |
| --- | --- | --- | --- | --- |
| --bg | #fbf7f0 | #17120f | #f1e4c8 | screen and reading background |
| --surface | #fffdf8 | #211a16 | #f7ecd4 | sheets, cards, tab bar, chips |
| --ink | #2a2220 | #ece2d6 | #3b2d1e | reading text, primary text, icons |
| --muted | #7a6c66 | #a89a8e | #73624b | secondary text, inactive tabs, field and swatch outlines |
| --accent | #7b1e2f | #e08a97 | #7b1e2f | verse numbers, initial, links, active tab, chip text, focus ring |
| --on-accent | #fff7ee | #2a0d14 | #fff4e2 | text and icons on accent fills |
| --line | #e8dfd2 | #372c25 | #dccaa4 | decorative dividers and borders; pressed and hover fill |
| --error | #b3261e | #ffab91 | #b3261e | error text and icons (always with an icon and words) |
| --on-error | #fff7ee | #2a0d14 | #fff4e2 | text on destructive buttons |
| --success | #2e6b3a | #9ccc9c | #2e6b3a | "Verificada" label, done states |
| --warning | #8a5a00 | #e6c07a | #7a5000 | Wi-Fi and size notice in the vector download |
| --hl-y | #f7e7a1 | #403714 | #ecd37c | highlight Amarillo |
| --hl-g | #cfe8c4 | #263b22 | #c3d9a6 | highlight Verde |
| --hl-b | #c9def2 | #21384e | #b8cfdc | highlight Azul |
| --hl-p | #f1cfe0 | #51293d | #e3bfb8 | highlight Rosa |
| --selection | #e4d0cd | #3b2827 | #dcc0ac | selected-verse background |
| --inverse-surface | #2a2220 | #ece2d6 | #2a2220 | snackbar container |
| --on-inverse | #fff7ee | #2a2220 | #fff7ee | snackbar text |
| --scrim | #140a0559 | #00000099 | #140a0559 | behind modal sheets and dialogs |
| --page | #e9e2d6 | #0c0907 | #dfcfae | mockup backdrop only |

### Changes from the approved preview

| Token or rule | Preview value | New value | Reason |
| --- | --- | --- | --- |
| Sepia --muted | #7d6a52 | #73624b | The preview value fails AA 4.5; darkened about 8% per channel, same hue. |
| Dark --hl-y, --hl-g, --hl-b, --hl-p | #5b4f1d, #2f4a2a, #27425c, #5a2d44 | #403714, #263b22, #21384e, #51293d | The accent verse number on the old fills failed 4.5 and ink on the old yellow missed AAA 7.0; darkened, same hue. |
| --selection | color-mix(accent 18%, transparent) | an opaque hex equal to that 18% mix over each theme's --bg | Compose uses one solid color. |
| Dark --line | a dead duplicate declaration --line:#33292300 | removed; the effective value #372c25 is unchanged | Cleanup. |
| Highlight swatch ring | --line | --muted | WCAG 1.4.11 needs 3:1 for a component boundary. |
| Touch targets | icon buttons 40 dp, chapter pills and swatches smaller | icon buttons: visual 40 dp, target 48 dp; chapter pills: minimum height 48 dp; swatches: visual 30 dp, target 48 dp | Every interactive element is at least 48 dp. |
| Off-scale sizes | sheet action text 13.5, action button radius 14 | 14 sp (--type-body), 12 dp (--radius-md) | Rounded to the tokens. |
| New tokens with no preview value | none | --error, --on-error, --success, --warning, --inverse-surface, --on-inverse, per-theme --scrim | The preview hard-coded #2a2220 and #fff7ee in the snackbar; dark uses the inverse pair (Q1 default); the dark scrim alpha is stronger. |

All other preview values are kept exactly. The contrast script forced no further change.

Three design questions use defaults that are not yet confirmed by the user. Each is recorded as "default, approved at the TASK-042 review". Q1 (default, approved at the TASK-042 review): the dark snackbar uses --inverse-surface #ece2d6 with --on-inverse #2a2220, while light and sepia keep #2a2220 and #fff7ee. Q2 (default, approved at the TASK-042 review): the verse number is 0.55 em with a 10 sp minimum. Q3 (default, approved at the TASK-042 review): a selected and highlighted verse keeps the highlight background and adds a 2 dp --accent ring.

### Contrast

The ratios use the WCAG 2.x relative luminance. Targets: 7.0 (AAA) for reading text; 4.5 (AA) for normal text; 3.0 for large text (at least 18.66 sp bold or 24 sp), UI components and focus indicators. Disabled controls (opacity .45) are exempt (WCAG 1.4.3) but are still labelled for TalkBack. Verses are inline text runs and use the WCAG 2.5.8 inline exception; the verse menu is also reachable through TalkBack actions.

The 75 rows below (25 pairs for each of 3 themes) are the output of a script that is not committed; none fails and the lowest ratio is 4.65 (dark --accent on --hl-y). The dark inverse pair is the Q1 default.

| Theme | Foreground | Background | Ratio | Target | Result |
| --- | --- | --- | --- | --- | --- |
| light | --ink #2a2220 | --bg #fbf7f0 | 14.59 | 7 | PASS |
| light | --ink #2a2220 | --surface #fffdf8 | 15.32 | 7 | PASS |
| light | --ink #2a2220 | --selection #e4d0cd | 10.54 | 7 | PASS |
| light | --ink #2a2220 | --hl-y #f7e7a1 | 12.54 | 7 | PASS |
| light | --ink #2a2220 | --hl-g #cfe8c4 | 11.86 | 7 | PASS |
| light | --ink #2a2220 | --hl-b #c9def2 | 11.29 | 7 | PASS |
| light | --ink #2a2220 | --hl-p #f1cfe0 | 10.93 | 7 | PASS |
| light | --ink #2a2220 | --line #e8dfd2 | 11.81 | 4.5 | PASS |
| light | --muted #7a6c66 | --bg #fbf7f0 | 4.72 | 4.5 | PASS |
| light | --muted #7a6c66 | --surface #fffdf8 | 4.96 | 4.5 | PASS |
| light | --accent #7b1e2f | --bg #fbf7f0 | 9.50 | 4.5 | PASS |
| light | --accent #7b1e2f | --surface #fffdf8 | 9.98 | 4.5 | PASS |
| light | --on-accent #fff7ee | --accent #7b1e2f | 9.57 | 4.5 | PASS |
| light | --accent #7b1e2f | --hl-y #f7e7a1 | 8.17 | 4.5 | PASS |
| light | --accent #7b1e2f | --hl-g #cfe8c4 | 7.73 | 4.5 | PASS |
| light | --accent #7b1e2f | --hl-b #c9def2 | 7.35 | 4.5 | PASS |
| light | --accent #7b1e2f | --hl-p #f1cfe0 | 7.13 | 4.5 | PASS |
| light | --accent #7b1e2f | --selection #e4d0cd | 6.86 | 4.5 | PASS |
| light | --error #b3261e | --bg #fbf7f0 | 6.12 | 4.5 | PASS |
| light | --error #b3261e | --surface #fffdf8 | 6.43 | 4.5 | PASS |
| light | --on-error #fff7ee | --error #b3261e | 6.16 | 4.5 | PASS |
| light | --success #2e6b3a | --surface #fffdf8 | 6.30 | 4.5 | PASS |
| light | --warning #8a5a00 | --surface #fffdf8 | 5.83 | 4.5 | PASS |
| light | --on-inverse #fff7ee | --inverse-surface #2a2220 | 14.68 | 4.5 | PASS |
| light | --success #2e6b3a | --bg #fbf7f0 | 5.99 | 4.5 | PASS |
| dark | --ink #ece2d6 | --bg #17120f | 14.53 | 7 | PASS |
| dark | --ink #ece2d6 | --surface #211a16 | 13.41 | 7 | PASS |
| dark | --ink #ece2d6 | --selection #3b2827 | 10.81 | 7 | PASS |
| dark | --ink #ece2d6 | --hl-y #403714 | 9.25 | 7 | PASS |
| dark | --ink #ece2d6 | --hl-g #263b22 | 9.48 | 7 | PASS |
| dark | --ink #ece2d6 | --hl-b #21384e | 9.43 | 7 | PASS |
| dark | --ink #ece2d6 | --hl-p #51293d | 9.46 | 7 | PASS |
| dark | --ink #ece2d6 | --line #372c25 | 10.59 | 4.5 | PASS |
| dark | --muted #a89a8e | --bg #17120f | 6.80 | 4.5 | PASS |
| dark | --muted #a89a8e | --surface #211a16 | 6.27 | 4.5 | PASS |
| dark | --accent #e08a97 | --bg #17120f | 7.30 | 4.5 | PASS |
| dark | --accent #e08a97 | --surface #211a16 | 6.74 | 4.5 | PASS |
| dark | --on-accent #2a0d14 | --accent #e08a97 | 7.08 | 4.5 | PASS |
| dark | --accent #e08a97 | --hl-y #403714 | 4.65 | 4.5 | PASS |
| dark | --accent #e08a97 | --hl-g #263b22 | 4.77 | 4.5 | PASS |
| dark | --accent #e08a97 | --hl-b #21384e | 4.74 | 4.5 | PASS |
| dark | --accent #e08a97 | --hl-p #51293d | 4.76 | 4.5 | PASS |
| dark | --accent #e08a97 | --selection #3b2827 | 5.43 | 4.5 | PASS |
| dark | --error #ffab91 | --bg #17120f | 10.17 | 4.5 | PASS |
| dark | --error #ffab91 | --surface #211a16 | 9.38 | 4.5 | PASS |
| dark | --on-error #2a0d14 | --error #ffab91 | 9.85 | 4.5 | PASS |
| dark | --success #9ccc9c | --surface #211a16 | 9.42 | 4.5 | PASS |
| dark | --warning #e6c07a | --surface #211a16 | 9.96 | 4.5 | PASS |
| dark | --on-inverse #2a2220 | --inverse-surface #ece2d6 | 12.18 | 4.5 | PASS |
| dark | --success #9ccc9c | --bg #17120f | 10.21 | 4.5 | PASS |
| sepia | --ink #3b2d1e | --bg #f1e4c8 | 10.55 | 7 | PASS |
| sepia | --ink #3b2d1e | --surface #f7ecd4 | 11.33 | 7 | PASS |
| sepia | --ink #3b2d1e | --selection #dcc0ac | 7.71 | 7 | PASS |
| sepia | --ink #3b2d1e | --hl-y #ecd37c | 8.97 | 7 | PASS |
| sepia | --ink #3b2d1e | --hl-g #c3d9a6 | 8.73 | 7 | PASS |
| sepia | --ink #3b2d1e | --hl-b #b8cfdc | 8.23 | 7 | PASS |
| sepia | --ink #3b2d1e | --hl-p #e3bfb8 | 7.85 | 7 | PASS |
| sepia | --ink #3b2d1e | --line #dccaa4 | 8.24 | 4.5 | PASS |
| sepia | --muted #73624b | --bg #f1e4c8 | 4.66 | 4.5 | PASS |
| sepia | --muted #73624b | --surface #f7ecd4 | 5.00 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --bg #f1e4c8 | 8.06 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --surface #f7ecd4 | 8.65 | 4.5 | PASS |
| sepia | --on-accent #fff4e2 | --accent #7b1e2f | 9.32 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --hl-y #ecd37c | 6.85 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --hl-g #c3d9a6 | 6.67 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --hl-b #b8cfdc | 6.28 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --hl-p #e3bfb8 | 6.00 | 4.5 | PASS |
| sepia | --accent #7b1e2f | --selection #dcc0ac | 5.89 | 4.5 | PASS |
| sepia | --error #b3261e | --bg #f1e4c8 | 5.19 | 4.5 | PASS |
| sepia | --error #b3261e | --surface #f7ecd4 | 5.57 | 4.5 | PASS |
| sepia | --on-error #fff4e2 | --error #b3261e | 6.00 | 4.5 | PASS |
| sepia | --success #2e6b3a | --surface #f7ecd4 | 5.46 | 4.5 | PASS |
| sepia | --warning #7a5000 | --surface #f7ecd4 | 6.02 | 4.5 | PASS |
| sepia | --on-inverse #fff7ee | --inverse-surface #2a2220 | 14.68 | 4.5 | PASS |
| sepia | --success #2e6b3a | --bg #f1e4c8 | 5.08 | 4.5 | PASS |

### Typography

--font-ui is `system-ui, -apple-system, "Segoe UI", Roboto, sans-serif` (Compose FontFamily.Default; final, group M). The app bundles Source Serif 4 as the reading serif and UnifrakturCook as the decorative initial (approved at the TASK-042 review, bundled by TASK-045, both SIL OFL 1.1). The mockups load no font file: their --font-read is `Georgia, "Iowan Old Style", "Palatino Linotype", serif` and their --font-black is `"UnifrakturCook", "Old English Text MT", "Blackadder ITC", Georgia, serif`, used only where installed locally.

Candidates for TASK-042, not added now (each is a bundled dependency with a license, and the user decides): for the initial, UnifrakturCook, Pirata One and Grenze Gotisch; for the reading serif, Source Serif 4 and Literata. The expected license of each is the SIL Open Font License 1.1, but the license of each is to be verified in TASK-042. Each candidate must cover Spanish: á é í ó ú ü ñ, Á É Í Ó Ú Ñ, ¿ ¡ « ».

Reading scale (--font-read): --type-read-body is --fs / --lh, weight 400, paragraph gap 0.9 em, hyphens auto. --type-read-title is 26/32, weight 600 (book name). --type-read-quote is 17 sp with line height 1.5 (25.5), weight 400 (the Charlar quoted verse block, indented 16 dp).

UI scale (--font-ui, in sp):

- --type-title-lg 22/28, weight 600 (full-screen titles)
- --type-title 16/24, weight 600 (top bar title)
- --type-subtitle 15/20, weight 600 (sheet and card titles)
- --type-body 14/20, weight 400 (body UI, buttons, sheet actions)
- --type-body-sm 13/18, weight 400 (cards, chapter label, snackbar)
- --type-caption 12/16, weight 400 (reference line under a sheet title)
- --type-label 11/16, letter-spacing 0.04 em, weight 400 and 700 when active (tab labels, top-bar version subtitle)

All sizes are sp and follow the system font scale; layouts must survive 200% (group J).

Reader font-size steps (AC-FR004-02): --fs index 0 to 6 is 14, 16, 18, 19 (default, index 3), 22, 26 and 30 sp. The computed line height per step at the line-height steps 1.3, 1.5 and 1.7 (in sp):

| --fs | 1.3 | 1.5 | 1.7 |
| --- | --- | --- | --- |
| 14 | 18.2 | 21 | 23.8 |
| 16 | 20.8 | 24 | 27.2 |
| 18 | 23.4 | 27 | 30.6 |
| 19 | 24.7 | 28.5 | 32.3 |
| 22 | 28.6 | 33 | 37.4 |
| 26 | 33.8 | 39 | 44.2 |
| 30 | 39 | 45 | 51 |

The line-height steps --lh are 1.3, 1.5 (default) and 1.7; in Compose, lineHeight is x.em. The Spanish labels are "Ajustado", "Normal" and "Amplio" (aprobada); the final copy is in TASK-040. Theme and font size apply immediately and persist across restarts (AC-FR004-01, AC-FR004-02); persistence is non-visual (WI-014 and later).

### Verse number and decorative initial

Verse number: --font-ui, 0.55 em of --fs with a 10 sp minimum (Q2 default; it only changes steps 14, 16 and 18), weight 700, --accent. It is a superscript (CSS vertical-align .7em; Compose BaselineShift.Superscript, tuned visually) with a right margin of 0.18 em. It is not selectable or copyable as text. TalkBack reads "versículo N" (final copy in TASK-040).

Selected verse: --selection background and a 2 dp ring in --selection, radius --radius-xs. Highlighted verse: --hl-* background. A bookmark shows the ribbon icon in --accent and a note shows a dot in the margin, so color is never the only signal (group C). Selected and highlighted verse (Q3 default): keeps the highlight background and adds a 2 dp --accent ring.

Decorative initial (start of each book only, per group C; the preview used chapter 1): --font-black, 4.1 em of --fs, line height 0.78, --accent. It floats left with padding 0.06 em at the top and 0.09 em on the right and spans about two body lines. It is aria-hidden, and TalkBack reads the full first word.

### Spacing, shapes, elevation, motion, touch targets

Spacing (4 dp grid): --space-2xs 2, --space-xs 4, --space-sm 8, --space-md 12, --space-lg 16, --space-xl 24, --space-2xl 32, --space-3xl 48; --reader-pad-x 24, --reader-pad-top 20, --reader-pad-bottom 28; --topbar-h 56, --tabbar-h 64. Density is airy (group M).

Shapes (dp): --radius-xs 4 (verse highlight and selection), --radius-sm 8 (small controls), --radius-md 12 (icon buttons, snackbar, sheet action buttons), --radius-lg 16 (cards), --radius-xl 24 (top corners of bottom sheets), --radius-full 999 (chips, chapter pills, swatches). The grab handle is 40x4 dp, radius 2, in --line.

Elevation: --shadow is `0 6px 24px rgba(60,30,20,.14)` in light, `0 6px 24px rgba(0,0,0,.5)` in dark and `0 6px 24px rgba(70,45,10,.18)` in sepia. It is used on cards, bottom sheets and snackbars. The top bar and tab bar have no shadow, only a 1 dp --line border. The Compose equivalents are 2 dp for cards, 6 dp for snackbars and 8 dp for sheets, with the shadow color set to the rgba above (it applies on API 28 and later; API 26 and 27 show the default black shadow, which is acceptable).

Motion: --motion-fast 150 ms (press states), --motion-medium 200 ms (fades, scrim, snackbar, highlight change), --motion-sheet 250 ms (sheet slide, chapter swipe settle), --ease-standard cubic-bezier(0.25,0.1,0.25,1) (Compose CubicBezierEasing(0.25f,0.1f,0.25f,1f)). With reduced motion (CSS prefers-reduced-motion, Android animator duration scale 0) slides are instant and fades last 0 ms.

Touch targets: every interactive element is at least 48x48 dp even when the visual is smaller, and adjacent targets do not overlap. Inline verse text is the only exception.

Compose mapping (guidance for WI-014, non-binding), Material 3 role to token: primary is --accent; onPrimary is --on-accent; background is --bg; onBackground is --ink; surface is --surface; onSurface is --ink; onSurfaceVariant is --muted; outline is --muted; outlineVariant is --line; error is --error; onError is --on-error; inverseSurface is --inverse-surface; inverseOnSurface is --on-inverse; scrim is --scrim. --hl-*, --selection, --success and --warning live in a custom EvangelizaColors CompositionLocal.

## Mockup conventions

TASK-035 (AC-FR027-03). These rules apply to every file under `docs/design/` (TASK-035 to TASK-041). They follow Decisions group K, the Visual system above and the reader preview the user approved on 2026-12-16. Visible Spanish strings that are not in SPEC.md were proposals until the user approved them in TASK-042 (2026-12-16); the copy tables below mark them "(aprobada)".

### Files and naming

- One self-contained HTML file per own-file row of the Screen inventory, named exactly as in its Mockup column (lowercase, kebab-case), under `docs/design/`. States marked "estado en X" are states inside X. `index.html` is added in TASK-041.
- Each file is UTF-8 with LF line endings, starts with `<!DOCTYPE html>`, has `<html lang="es">` and the title "Evangeliza · S-NN Nombre (maqueta)".
- No external resource of any kind: no web address, no `@import`, no link element, no script with a source file, no CSS `url()` function, no font or image file, and no XML namespace attribute on inline SVG. These strings must not appear even in comments or JavaScript strings, because the TASK-035 grep reads the raw text. JavaScript must not call the URL constructor. Icons are inline SVG symbols and fonts are system fonts (Typography above).

### File layout

- Order inside each file: the shared style block, then the per-file style block, then in the body the icon sprite, the toolbar placeholder `#mk-toolbar`, the caption `#mk-caption`, the stage `#mk-stage` holding the phone `#phone` and the compare box `#mk-compare`, the legend `#mk-legend`, the note `.mk-note`, the shared script, and the per-file script.
- Three parts are shared and copied byte for byte into every file: the CSS between `/* mk-shared-css:begin v1 */` and `/* mk-shared-css:end */`, the icon sprite between `<!-- mk-sprite:begin v1 -->` and `<!-- mk-sprite:end -->`, and the JavaScript between `// mk-shared-js:begin v1` and `// mk-shared-js:end`. The canonical copy is the one in `docs/design/reader.html`. A change to any shared part bumps v1 to v2 and is applied to every file in the same commit; the theme blocks must always equal the Color tokens table.
- Class names that start with `mk-` are mockup chrome (toolbar, caption, legend, markers, note, audit) and may use fixed neutral colors. Everything inside `.phone` is the app and uses only the Visual system tokens: the per-file style block contains no hex or rgba color.
- All Bible text of a file lives in one JSON array between the lines `// mk-bible:begin` and `// mk-bible:end`, as `const BIBLE = [["rv_1909","Génesis",1,1,"…"], …];` with the CSV file stem, the CSV book name, the chapter, the verse and the text copied verbatim from `bible/`. Only `rv_1909` and `rv_1858` are allowed; Reina Valera Gómez 2004 text never appears in a mockup, although it is the app default (adr.md:174).

### Toolbar, themes and states

- The shared script builds the toolbar (group K): Tema (Claro, Oscuro, Sepia), Estado (a selector with the file's states), Tamaño (the 7 reader steps 14 to 30 sp, default 19), Interlineado (Ajustado 1.3, Normal 1.5, Amplio 1.7), Ancho (412 dp, 360 dp), Escala del sistema (100 %, 200 %), Anotaciones (show or hide) and Comparar temas (side by side).
- The theme is the `data-theme` attribute on the body. Comparar temas shows three static copies of the current state, one per theme, labelled Claro, Oscuro and Sepia; they are inert, and the toolbar must be used to leave the comparison before interacting.
- Tamaño sets `--fs`, Interlineado sets `--lh`, and Escala sets `--ui-scale`, which multiplies every sp size (the system font scale, group J). The reader font step changes only reading text (AC-FR004-02); a view with no reading text shows no change for Tamaño.
- Every control is also a URL fragment parameter, so any state can be opened directly and linked from `index.html`: `theme` (light, dark, sepia), `state` (a state id), `fs` (0 to 6), `lh` (0 to 2), `w` (412 or 360), `scale` (1 or 2), `ann` (0 or 1), `cmp` (0 or 1), `bare=1` (only the phone, for screenshots) and `audit=1` or `audit=strict` (section "Audit").
- A file declares its states with `MK.init({states:[[id, label, caption], …]})`. An element with `data-states="a b"` is shown only in those states; an element without it is always shown. The optional caption is mockup chrome shown above the phone. `onState(state, phone)` runs on every change and must be idempotent; `onBack()` runs on the Escape key.

### Device frame and width

- The phone screen is `--frame-w` wide (412 dp by default, group K) and 19.5:9 tall (892 dp at 412, 780 dp at 360), with an 8 px bezel outside the screen width. One CSS pixel is one dp.
- The 360 dp check uses either Ancho 360 or a browser window of 360 px: below 440 px of window width the bezel and margins disappear and the screen fills the window.

### Annotations

- An app element that serves a requirement carries `data-ann="N"` and `data-ac="AC-FRnnn-nn …"` (space-separated). The shared script adds a small numbered marker in its top-left corner; the legend item `<li data-ann="N" data-ac="…">` explains it, and the script prefixes the AC IDs. Clicking a marker highlights its legend item. Legend items whose element is not visible in the current state are dimmed. Anotaciones hides markers and legend.
- `data-ann` goes on non-void elements only (not on input, select, img, svg, ul, ol, table or tr); annotate a wrapper instead. Markers are hidden from assistive technology; the legend is the accessible list.
- The mockup note of every file carries `data-ac="AC-FR027-03"`: AC-FR027-03 is the approval gate (TASK-042), and the mockups are its object.

### Sample interactivity

- Mockup explanations never use the app snackbar. `MK.hint(text)` writes "En la app: …" into the chrome caption; `MK.snack(text)` is the app snackbar and shows only app copy.
- `MK.open(file, {state: …})` opens another mockup with the same theme, size, width and scale. `MK.go(state)` changes the state. A per-file script that rebuilds an annotated element calls `MK.annotate()`.
- Behaviours that are not interactive are described by the state captions and the legend.

### Accessibility in the mockups

- Every button, tab and row has a visible text name or an `aria-label`; icon buttons have a 40 dp visual inside a 48 dp target; every interactive element is at least 48x48 dp except inline verse text (Visual system, Touch targets).
- Verse numbers are `aria-hidden` and each verse carries a hidden "Versículo N." prefix for TalkBack; the decorative initial is `aria-hidden` and the hidden prefix carries the full first word.
- No information is shown by color alone (group J): the current item is filled and bold and carries a hidden "lectura actual", the selected tab of the bottom bar is bold as well as accent colored, selected tabs inside a panel are underlined, and errors have an icon and words.
- Reduced motion (prefers-reduced-motion) turns off transitions and animations inside the phone.

### Audit

- Opening a file with `#audit=1` makes the shared script step through every state at 412 and 360 dp and at 100 % and 200 % scale. It reports any interactive element below 48 dp, any interactive element without an accessible name, and any element outside the screen width. It writes a block "mk-audit PASS" or "mk-audit FAIL" at the top of the page. Problems at 200 % are reported as AVISO and do not fail until TASK-040, which uses `#audit=strict`.

### Defaults to confirm at the TASK-042 review

The user has not answered the eight TASK-035 questions. The recommended option of each was applied on 2026-12-16 and is "default, approved at the TASK-042 review".

- Q-1 (icons): inline SVG line icons from the shared sprite, with no emoji and no XML namespace attribute, so the offline grep stays clean. Default, approved at the TASK-042 review (2026-12-16).
- Q-2 (the "Aa" button in the reader top bar): kept as a shortcut that opens Ajustes > Lectura (S-19); no new view. Default, approved at the TASK-042 review (2026-12-16).
- Q-3 (what the font step affects): reading text only (AC-FR004-02), so the picker and the history rows show no change; the 200 % scale shows large interface text. Default, approved at the TASK-042 review (2026-12-16).
- Q-4 (system scale): the Escala del sistema control (100 %, 200 %) and the `--ui-scale` multiplier are in the shared skeleton now, so it stays unchanged through TASK-040. Default, approved at the TASK-042 review (2026-12-16).
- Q-5 (history row): reference, time and a two-line snippet of the first verse in the active version. Default, approved at the TASK-042 review (2026-12-16).
- Q-6 (history entries not in the active version): kept, labelled "No está en Reina Valera 1858" with an icon, and they open S-05 on tap (AC-FR003-02). Default, approved at the TASK-042 review (2026-12-16).
- Q-7 (reader loading and read error): included as (aprobada) states, because the TASK-040 state matrix needs them. Default, approved at the TASK-042 review (2026-12-16).
- Q-8 (phone height): 19.5:9, which is 892 dp at 412 dp width and 780 dp at 360 dp, with the width fixed to 412 dp inside the bezel. Default, approved at the TASK-042 review (2026-12-16).

## Leer: lector, selector e historial (TASK-035)

TASK-035 specifies and mocks up S-02 and S-03 (reader.html), S-04 and S-05 (picker.html) and S-06 (history.html) for AC-FR027-03, AC-FR003-01, AC-FR003-02, AC-FR005-02 and AC-FR002-01. The shared rules are in Mockup conventions above. All Bible text is Reina Valera 1909 or 1858, copied verbatim from `bible/`.

### S-02 y S-03: reader.html

Purpose and entry: the reader and the one-time tab card, Screen inventory rows S-02 and S-03. S-02 is the Leer tab root and the launch destination (AC-FR005-01); S-03 is a card shown once after the first import. Deviation (WI-017, approved 2026-12-17): on start the app reopens the last chapter read, at the top of the chapter, in the active version, or the first chapter of that version when nothing was stored or the chapter is not in the version (AC-FR005-01).

- Top bar: menu button (opens history.html), a title button with the book, chapter and active version (opens picker.html) and the "Aa" shortcut (hint only; Q-2).
- Reading area: the book heading, "Capítulo N", then the verses as one paragraph with small verse numbers and, at the start of every book, the decorative initial. Anterior and Siguiente pills (48 dp) sit under the text. They move only between the chapters of one book, are disabled on its first and last chapter, and show no book name; a horizontal swipe on the reading area does the same within the book (left: Siguiente, right: Anterior) and does nothing where the matching pill is disabled; the book is changed from the title (decided on 2026-12-16; swipe restored on 2026-12-17, WI-037). A long-press starts free text selection (S-02: selección libre de texto).
- S-03 card: "Tres pestañas" (propuesta, WI-039; "Cuatro pestañas" until then) with the explanation and an "Entendido" text button, above the tab bar, only in the first-run state.
- Tab bar: Leer (current), Charlar and Ajustes (three tabs since WI-039), the canonical markup of the conventions.
- Loading and error blocks replace the reading area; the snackbar is created by the shared script.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | Génesis 1:1-8 with the initial; Anterior disabled; Siguiente "Génesis 2" | AC-FR002-01, AC-FR003-01 |
| first-run | default plus the S-03 card | AC-FR027-01 |
| resume | Salmos 23:1-6 without the initial; "Salmos 22" and "Salmos 24" | AC-FR005-01 |
| offline | identical to default; no notice because the text is local | AC-FR002-01 |
| loading (aprobada) | skeleton bars, shown only if the load takes over 300 ms | AC-FR003-01 |
| error (aprobada) | "No se pudo abrir este capítulo" with Reintentar; the reading position does not change | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versión en la barra superior | Reina Valera 1909 | SPEC |
| Libro y capítulo | Génesis 1, Salmos 23 | datos |
| Texto bíblico | Génesis 1:1-8 and Salmos 23:1-6 from `bible/rv_1909.csv` | datos |
| Encabezado del capítulo | Capítulo 1 | (aprobada) |
| Botón del menú (TalkBack) | Abrir historial y marcadores | (aprobada) |
| Botón del título (TalkBack) | Génesis 1, Reina Valera 1909. Cambiar libro y capítulo | (aprobada) |
| Botón Aa (TalkBack) | Ajustes de lectura | (aprobada) |
| Número de versículo (TalkBack) | Versículo N. | (aprobada) |
| Navegación de capítulos | Anterior, Siguiente, Capítulos, Capítulo anterior, Capítulo siguiente | (aprobada) |
| Tarjeta S-03 | Tres pestañas; Leer, Charlar y Ajustes. En Charlar buscas pasajes sin conexión o preguntas a la IA. Toca un versículo para guardarlo o resaltarlo. | (propuesta, WI-039; sustituye «Cuatro pestañas; Leer, Buscar, Charlar y Ajustes. Toca un versículo para guardarlo, resaltarlo o preguntar a la IA.», aprobada) |
| Botón de la tarjeta | Entendido | (aprobada) |
| Pestañas | Leer, Charlar, Ajustes; Navegación principal | (propuesta, WI-039; «Buscar» ya no es pestaña) / (aprobada) |
| Carga | Cargando Génesis 1 | (aprobada) |
| Error | No se pudo abrir este capítulo; Tu posición de lectura no cambió. Inténtalo de nuevo.; Reintentar | (aprobada) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR005-02 | Abre el cajón de Leer: Historial (S-06) y Marcadores y notas (S-07). |
| 2 | AC-FR003-01 | Libro, capítulo y versión activa; al tocarlo se abre el selector (S-04, Q3). |
| 3 | AC-FR002-01, AC-FR003-01, AC-FR005-01 | Capítulo con números de versículo en la versión activa, leído de la base de datos local; al abrir la app vuelve a la última posición. |
| 4 | AC-FR004-01, AC-FR004-02 | Tema, tamaño (14 a 30 sp) e interlineado se aplican al instante; en la app se cambian en Ajustes > Lectura (S-19). |
| 5 | AC-FR003-01 | Capítulo anterior y siguiente; también se desliza dentro del libro (grupo C, FR-047). |
| 6 | AC-FR003-01 | Carga del capítulo (objetivo: menos de 1 s). |
| 7 | AC-FR027-01 | Error de lectura con Reintentar; la posición no cambia. |
| 8 | AC-FR027-01 | Tarjeta S-03 de las pestañas, una sola vez. |
| 9 | AC-FR027-01 | Barra inferior: Leer, Charlar, Ajustes (grupo B). |

Interactivo en la maqueta:

- The theme, font step, line height, width and scale controls change the page at once.
- Tapping a verse, or Enter on it, toggles the selection and shows a hint that S-08 opens (verse-menu.html, TASK-036). Escape clears the selection.
- Anterior and Siguiente show a hint with the neighbouring chapter. The swipe (FR-047) and the free selection (FR-048) are described only.
- The title opens picker.html, the menu opens history.html, "Entendido" hides the card, Reintentar returns to the default state and the tabs show hints.
- Described only: persistence after a restart (AC-FR004-01, AC-FR004-02 and AC-FR005-01 are not visual) and the 1 second timing.

Changes from the preview:

- The screen is 412 dp wide inside the bezel (the preview was 396 dp inside its border) and 19.5:9 tall.
- SVG icons replace the emoji (Q-1) and the previous and next pills are 48 dp.
- The reader no longer contains the verse sheet, which moves to verse-menu.html in TASK-036; the preview's "Aa" snackbar is now a hint (Q-2).

### S-02: selección libre de texto (WI-037)

Added by the user on 2026-12-17 (FR-047, FR-048). Described only: the preview has no mockup for it and the mockup does not change.

| Gesture | Without a selection | With a free selection |
| :--- | :--- | :--- |
| Tap on the text | nothing now (WI-020 opens the verse menu) | clears the selection and opens no menu |
| Long-press | starts a free selection on the word | starts a new selection |
| Horizontal swipe | changes the chapter within the book | does nothing |
| Back | normal back behaviour | clears the selection |

- The highlight uses --selection. Two handles in --accent have 48 dp touch targets and extend the selection, also across verses; the handles may swap.
- The toolbar floats above the selection, or below it when there is no room. It has the surface colour, a 12 dp radius and the shadow of the other floating panels, and 48 dp buttons in the order Copiar, Compartir, Buscar. Buscar opens a new chat in S-13 in Buscar mode with the selected text in the field, not run (AC-FR048-04); it stays hidden until WI-024. It hides while a handle is dragged or when the selection scrolls out of view.
- A long-press on a verse number selects the whole verse. The decorative initial selects as part of verse 1.
- A free selection and a verse selection never coexist. The selection clears on a tap, on back, on a chapter change and after Copiar or Compartir.
- The swipe is off while a selection exists. TalkBack users keep Anterior and Siguiente and get Copiar versículo and Compartir from the verse menu (WI-020).

### S-04 y S-05: picker.html

Purpose and entry: the full-screen book, chapter and verse picker and its unavailable-passage banner, Screen inventory rows S-04 and S-05. It opens from the title in the S-02 top bar, and S-05 from the history or a typed reference.

- Top bar: a close button on the books step and in S-05, or a back button on the chapter and verse steps, a centred title with the version or the book, and a spacer for balance. There is no tab bar.
- Steps strip: Libro, Capítulo and Versículo (opcional); the current step is bold with `aria-current="step"`.
- Banner (S-05): an information icon, a title and a sentence; the reading position does not change.
- Books: Antiguo Testamento and Nuevo Testamento grids of pills, the current book filled and bold; with Reina Valera 1858 only the Nuevo Testamento grid and a note are shown.
- Chapters: a note with the chapter count and a grid of numbered pills. Verses: a "Leer ... completo" button, the note "El versículo es opcional." and a grid of numbered pills.
- Loading and error blocks.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| books | 1909; both testaments; Génesis current; "Elegir libro" | AC-FR003-01 |
| chapters | "Elegir capítulo", "Juan · Reina Valera 1909"; Juan 1 to 21 | AC-FR003-01 |
| verses | "Elegir versículo", "Juan 3 · Reina Valera 1909"; the skip button; 1 to 36 | AC-FR003-01 |
| nt-only | 1858; New Testament only; Mateo current; the note | AC-FR007-01 |
| na-book | S-05: "Este pasaje no está en Reina Valera 1858"; New Testament books; Mateo current | AC-FR003-02 |
| na-chapter | S-05: "Juan no tiene capítulo 22"; Juan chapter grid | AC-FR003-02 |
| loading (aprobada) | skeleton heading and 18 skeleton cells | AC-FR027-01 |
| error (aprobada) | "No se pudo cargar la lista de libros" with Reintentar | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Libros, capítulos y versículos | the 66 and 27 book names, the chapter counts and the verse counts from `bible/` | datos |
| Títulos | Elegir libro, Elegir capítulo, Elegir versículo | (aprobada) |
| Pasos | Pasos, Libro, Capítulo, Versículo (opcional) | (aprobada) |
| Encabezados de testamento | Antiguo Testamento, Nuevo Testamento | (aprobada) |
| Botones de cierre y vuelta (TalkBack) | Cerrar el selector, Volver a los libros, Volver a los capítulos | (aprobada) |
| Lectura actual (TalkBack) | , lectura actual | (aprobada) |
| Cuenta de capítulos | Juan · 21 capítulos | (aprobada) |
| Etiquetas de números (TalkBack) | Capítulo N, Versículo N | (aprobada) |
| Omitir | Leer Juan 3 completo; El versículo es opcional. | (aprobada) |
| Nota de 1858 | Reina Valera 1858 contiene solo el Nuevo Testamento. | (aprobada) |
| Aviso S-05, libro | Este pasaje no está en Reina Valera 1858; Salmos 23 no existe en esta versión. Elige un libro disponible; tu lectura sigue en Mateo 1. | (aprobada) |
| Aviso S-05, capítulo | Juan no tiene capítulo 22; En Reina Valera 1909, Juan tiene 21 capítulos. Elige uno; tu lectura sigue en Génesis 1. | (aprobada) |
| Carga y error | Cargando libros; No se pudo cargar la lista de libros; Inténtalo de nuevo.; Reintentar | (aprobada) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR003-01 | Cerrar vuelve al lector sin cambios; Atrás retrocede un paso (Q3). |
| 2 | AC-FR003-01 | Libros agrupados por Antiguo y Nuevo Testamento (grupo C). |
| 3 | AC-FR003-01 | Capítulos del libro; el lector muestra el capítulo en menos de 1 s (FR-003). |
| 4 | AC-FR003-01 | Versículo opcional; se puede omitir (Q3). |
| 5 | AC-FR003-02 | S-05: mensaje y libros o capítulos disponibles; la posición de lectura no cambia (Q8). |
| 6 | AC-FR007-01 | Con Reina Valera 1858 solo hay libros del Nuevo Testamento. |
| 7 | AC-FR027-01 | Error al cargar la lista, con Reintentar. |

Interactivo en la maqueta:

- Any book opens its chapter grid with the real chapter count, any chapter opens its verse grid with the real verse count, and a verse or the skip button opens the chapter: Génesis 1 opens reader.html, Salmos 23 opens the resume state, and any other chapter shows a hint.
- Back moves one step back; close on the books step opens reader.html; in S-05 close shows a hint that the reader stays where it was. Escape does the same as back.
- Tamaño has no effect here (Q-3); Escala 200 % shows large text and fewer grid columns.
- Described only: the 1 second timing of the reader.

Changes from the preview: the picker is new in the mockups (the preview had only the reader), so there is no preview to compare; it follows the 412 dp width, the 19.5:9 height and the SVG icons of the conventions, and all targets are 48 dp.

### S-06: history.html

Purpose and entry: the Historial tab of the Leer drawer, Screen inventory row S-06. It opens from the menu icon in the S-02 top bar and closes with the scrim, the close button or Atrás.

- Background: the dimmed reader (static copy of the top bar, three verses and the tab bar), inert.
- Drawer: the title "Leer", a close button, two tabs (Historial, Marcadores y notas) and the Historial panel.
- Panel: groups Hoy, Ayer and Esta semana, each with rows of reference, time and a two-line snippet of the first verse in the active version; with Reina Valera 1858 active, a passage that is not in that version shows "No está en Reina Valera 1858" with an icon instead of the snippet.
- Empty, loading and error blocks.
- Deviation (WI-017, approved 2026-12-17): the drawer shows only the Historial panel, with no tab row, until the bookmarks work item builds the second tab. A fourth group "Anteriores" holds entries seven days old or more; its rows show the date as "d MMM" (for example "12 dic.").
- History rule (WI-017, approved 2026-12-17): the history keeps at most 100 entries, one for each chapter whatever the version, and the newest visit wins. A chapter is recorded when it is shown and when the reader stops (tab change, picker or app in the background).

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | four entries with Reina Valera 1909 snippets | AC-FR005-02 |
| nt-active | Génesis 1 and Salmos 23 labelled "No está en Reina Valera 1858"; they open S-05 | AC-FR003-02 |
| empty (aprobada) | "Tu historial está vacío" | AC-FR005-02 |
| loading (aprobada) | five skeleton rows | AC-FR027-01 |
| error (aprobada) | "No se pudo cargar el historial" with Reintentar | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Referencias y versículos | Génesis 1, Salmos 23, Juan 3:16, Mateo 1 and their first verses from `bible/` | datos |
| Cajón | Leer, Cerrar, Contenido del cajón | (aprobada) |
| Pestañas | Historial, Marcadores y notas | (aprobada) |
| Grupos | Hoy, Ayer, Esta semana | (aprobada) |
| Horas | 9:41 a. m., 8:15 a. m., 9:02 p. m., lun. | (aprobada) |
| Etiquetas de las filas (TalkBack) | Salmos 23, hoy, 8:15 a. m.; with 1858 the label adds ", no está en Reina Valera 1858" | (aprobada) |
| Entrada no disponible | No está en Reina Valera 1858 | (aprobada) |
| Vacío | Tu historial está vacío; Los capítulos que leas aparecerán aquí. | (aprobada) |
| Carga y error | Cargando historial; No se pudo cargar el historial; Reintentar | (aprobada) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR005-02 | Cajón de Leer con dos pestañas: Historial y Marcadores y notas (Q2). |
| 2 | AC-FR005-02 | Tocar una entrada muestra ese pasaje en el lector. |
| 3 | AC-FR003-02 | Un pasaje que no existe en la versión activa abre el selector con el aviso S-05. |
| 4 | AC-FR005-02 | Estado vacío del historial. |
| 5 | AC-FR027-01 | Error al cargar, con Reintentar. |
| 6 | AC-FR005-02 | Cerrar, tocar fuera o Atrás cierra el cajón. |

Interactivo en la maqueta:

- Génesis 1 opens reader.html; Salmos 23 opens the resume state (AC-FR005-02), or in nt-active opens picker.html with the S-05 banner; Génesis 1 in nt-active shows a hint; Juan 3:16 and Mateo 1 show hints.
- The scrim, the close button and Escape open reader.html; the second tab shows a hint (S-07, TASK-036).
- Tamaño changes only the dimmed reader behind the drawer (Q-3); the snippets use the fixed 14 sp reading font.

Changes from the preview: the history is new in the mockups; it follows the 412 dp width, the 19.5:9 height and the SVG icons of the conventions, and all targets are 48 dp.

### Cobertura de AC (TASK-035)

| AC | Archivo y elemento |
| --- | --- |
| AC-FR002-01 | reader.html, the chapter and the offline state |
| AC-FR003-01 | reader.html, title, chapter and navigation; picker.html, grids |
| AC-FR003-02 | picker.html, S-05 banner; history.html, unavailable entry |
| AC-FR005-02 | history.html, rows; reader.html, menu |
| AC-FR027-03 | the note of every file and the approval in TASK-042 |

## Leer: menú del versículo y anotaciones (TASK-036)

TASK-036 specifies and mocks up S-08 (verse-menu.html), S-09 and S-10 (note-editor.html) and S-07 (annotations.html), with the Copiar versículo format, the verse indicators and the write-failure state, for AC-FR027-03, AC-FR010-01, AC-FR010-02, AC-FR011-01, AC-FR011-02 and AC-FR012-01. The shared rules are in Mockup conventions above. All Bible text is Reina Valera 1909 or 1858, copied verbatim from `bible/`. The choices made here without a user answer are listed under "Defaults to confirm at the TASK-042 review (TASK-036)" as V-1 to V-14. This section adds no dependency, changes no ADR and changes no CI, hook or secret. It adds no icon to the shared sprite, which stays at v1. The data shapes it implies (V-5) are an input to the later Work Item that builds annotation storage, and they need the user's confirmation before that Work Item uses them.

To avoid the clash of IDs noted under "Points for the user", this section writes "group D Q11" for Añadir a sermón, "group B Q12" for the bookmarks and notes list, and "screen decision Q11" and "screen decision Q12" for the back rule and the note editor.

### S-08: verse-menu.html

Purpose and entry: the verse menu, Screen inventory row S-08. It opens when the Reader taps a verse in S-02 (screen decision Q1c: the reader only, in Release 1). It is a bottom sheet (group D) and acts on the whole selection.

- Background: the reader S-02 stays live and is not dimmed. The sheet is non-modal and has no scrim, so the Reader can tap more verses above it (group D). The reader scrolls so that the last selected verse sits above the top edge of the sheet.
- Sheet: --surface, top corners --radius-xl, --shadow, and the 40x4 dp grab handle. It covers the tab bar while it is open.
- Header: the reference of the selection in --type-subtitle (for example "Génesis 1:3", "Génesis 1:1-3" or "Génesis 1:1, 3", the same reference form as Copiar versículo but without the version), then a caption line in --type-caption --muted with the full version name and, for more than one verse, the count: "Reina Valera 1909" or "Reina Valera 1909 · 3 versículos". A close icon button (i-close, 40 dp visual in a 48 dp target) sits on the right.
- Actions: eight rows in this order (screen decision Q1). Each row is at least 56 dp tall: a 24 dp icon in --ink, the label in --type-body --ink and an optional subtitle in --type-caption --muted. The rows are not separated by dividers.
- Highlight strip: it opens inline under the Resaltar row (see Resaltar below).
- At a 100 % scale all eight rows are visible without scrolling. At 200 % the sheet grows to at most 90 % of the screen height and scrolls inside. The header stays fixed.

Acciones:

| N | Etiqueta | Icono | Habilitada | Qué hace | Estado aplicado |
| --- | --- | --- | --- | --- | --- |
| 1 | Copiar versículo | i-copy | always | Copies the selection in the format of "Formato de Copiar versículo", closes the sheet, clears the selection and shows the snackbar "Versículo copiado" or "Versículos copiados" (V-7). | none |
| 2 | Guardar | i-bookmark | always | Bookmarks every selected verse in one transaction. On success it closes the sheet, clears the selection, shows the ribbon on each verse and shows the snackbar "Versículo guardado" or "Versículos guardados". | Applied when every selected verse has a bookmark. The icon is filled, a trailing i-check is shown and the subtitle reads "Guardado". A tap opens S-10 for the bookmark. |
| 3 | Resaltar | i-highlight | always | Opens or closes the highlight strip. Choosing a color applies it to every selected verse in one transaction. On success it closes the sheet and clears the selection. Changing from one color to another needs no confirmation. | When every selected verse has the same color, the subtitle shows its name (for example "Amarillo") and the strip opens already expanded, with i-check on that swatch. A tap on the checked swatch or on Quitar opens S-10 for the highlight. |
| 4 | Añadir nota | i-note | A note highlights its words in Amarillo (2026-12-17). Enabled for one verse or a contiguous range. Disabled for a non-contiguous selection, with the subtitle "Selecciona versículos seguidos para añadir una nota" (V-5). | Opens S-09 for the selection, and closes S-08 first. | Applied when a note exists for exactly this verse or range. The subtitle reads "Tiene una nota", and the action opens S-09 with that note, which offers Quitar nota (S-10). |
| 5 | Preguntar a la IA | i-sparkle | always | Switches to Charlar and opens a new chat in S-13 with the reference of the selection (for example "Juan 3:16") in the input, not sent (screen decision Q1b). | none |
| 6 | Buscar pasajes relacionados | i-search | always | Switches to Buscar and opens S-11 with the text of the selection as the query, then runs it (screen decision Q1b; V-8 for long selections). | none |
| 7 | Añadir a sermón | i-plus | Disabled in Release 1 (group D Q11). | Nothing. The row is shown at opacity .45, with the subtitle "Llegará en una próxima versión" in --muted at full opacity so that it stays readable. It points ahead to FR-030 (Release 2). | none |
| 8 | Compartir | i-share | always | Opens the Android share sheet with the same text as Copiar versículo, then closes the menu and clears the selection. | none |

Rows 1 to 7 are the seven FR-010 labels verbatim in FR-010 order. Row 8 is the eighth action added by screen decision Q1.

Highlight strip:

- Five options in one row: Amarillo (--hl-y), Verde (--hl-g), Azul (--hl-b), Rosa (--hl-p) and Quitar. Each swatch is a 30 dp circle inside a 48 dp target, with a 1 dp --muted ring (WCAG 1.4.11) and its name under it in --type-caption --ink, so the color is never the only signal.
- The applied color shows i-check in --ink in the center of its swatch.
- Quitar is a --surface circle with a --muted ring and i-close in --muted. It is shown only when at least one selected verse is highlighted. It opens S-10 for the highlight.
- With a mixed selection (some verses highlighted, others not, or different colors), no swatch is checked. A chosen color applies to all selected verses, and Quitar removes the highlight from all of them after S-10.
- At 200 % the strip wraps to two lines.

Selection behaviour:

- With no selection, a tap on a verse selects it and opens the sheet.
- While the sheet is open, a tap on another verse adds it, and a tap on a selected verse removes it. When the last verse is removed, the sheet closes.
- The selection stays within the open chapter. While the sheet is open, the chapter swipe, the Anterior and Siguiente buttons and a long-press free selection do nothing (the sheet covers the buttons). While a free selection is shown, a tap clears it and opens no menu.
- The header and the applied states update after every change to the selection.
- The close button, a swipe down and system back close the sheet and clear the selection (Screen inventory row S-08).
- Mark rules for a selection of more than one verse: Guardar is applied only when every selected verse has a bookmark; otherwise Guardar bookmarks the verses that have none and removes nothing. Every write for a selection is one transaction: all verses or none (FR-012).

Timing (AC-FR010-01, FR-010): the eight labels must be on screen within 200 ms of the tap. The sheet therefore slides in with --motion-fast (150 ms) and not with --motion-sheet (250 ms) (V-1), and all rows are drawn at full opacity from the first frame, with no staggered fade. The applied states come from the annotations that were already loaded with the chapter, so opening the menu needs no read from the database. With reduced motion the sheet appears at once. The timing is measured in the app, not drawn in the mockup.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | Génesis 1 with the base marks; 1:3 selected; header "Génesis 1:3", "Reina Valera 1909"; the eight actions; Añadir a sermón disabled with its explanation | AC-FR010-01 |
| multi | 1:1 to 1:3 selected; header "Génesis 1:1-3", "Reina Valera 1909 · 3 versículos"; the strip opens with Resaltar and no swatch is checked (mixed) | AC-FR010-01 |
| non-contiguous (aprobada) | 1:1 and 1:3 selected; header "Génesis 1:1, 3"; Añadir nota disabled with its reason | AC-FR010-01 |
| highlight | default with the strip open: four swatches, no Quitar | AC-FR011-01 |
| applied | 1:6 selected (Rosa, bookmark and note), with the 2 dp --accent ring; Guardar "Guardado"; Resaltar "Rosa" with the strip open, Rosa checked and Quitar shown; Añadir nota "Tiene una nota" | AC-FR011-02 |
| copied | sheet closed, selection cleared; snackbar "Versículo copiado"; a chrome panel shows the exact clipboard text | AC-FR010-02 |
| indicators | sheet closed; Génesis 1:1-8 with every indicator (base marks) | AC-FR011-01 |
| juan-1909 | Juan 3:16 in Reina Valera 1909, highlighted Amarillo | AC-FR011-01 |
| juan-1858 | the same verse in Reina Valera 1858, still highlighted Amarillo | AC-FR011-01 |
| write-error | 1:3 still selected after a failed Guardar; no ribbon; snackbar "No se pudo guardar" with Reintentar | AC-FR012-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Acciones 1 a 7 | Copiar versículo, Guardar, Resaltar, Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, Añadir a sermón | SPEC (FR-010, verbatim, in order) |
| Acción 8 | Compartir | (aprobada; label from group D) |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Texto bíblico | Génesis 1:1-8 and Juan 3:16 from `bible/` | datos |
| Cabecera | Génesis 1:3; Reina Valera 1909 · 3 versículos | (aprobada) |
| Cerrar (TalkBack) | Cerrar menú | (aprobada) |
| Título del panel (TalkBack) | Menú del versículo, Génesis 1:3 | (aprobada) |
| Guardar aplicado | Guardado | (aprobada) |
| Colores | Amarillo, Verde, Azul, Rosa, Quitar | (aprobada; color names from group C and the Color tokens) |
| Quitar (TalkBack) | Quitar resaltado | (aprobada) |
| Nota aplicada | Tiene una nota | (aprobada) |
| Nota deshabilitada | Selecciona versículos seguidos para añadir una nota | (aprobada) |
| Añadir a sermón, explicación | Llegará en una próxima versión | (aprobada) |
| Añadir a sermón (TalkBack) | Añadir a sermón, no disponible. Llegará en una próxima versión. | (aprobada) |
| Snackbars | Versículo copiado; Versículos copiados; Versículo guardado; Versículos guardados | (aprobada) |
| Fallo de escritura | No se pudo guardar | SPEC (FR-012, verbatim) |
| Acción del snackbar de fallo | Reintentar | (aprobada) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR010-01 | Hoja inferior del menú del versículo; se abre al tocar un versículo y muestra todas sus acciones en menos de 200 ms. |
| 2 | AC-FR010-01 | Las siete acciones de FR-010, en su orden, más Compartir (Q1). |
| 3 | AC-FR010-01 | Selección de varios versículos: tocar otros versículos amplía la selección (grupo D). |
| 4 | AC-FR010-02 | Copiar versículo: texto, salto de línea, referencia y versión. |
| 5 | AC-FR011-01 | Resaltar: cuatro colores con nombre. |
| 6 | AC-FR011-02 | Una acción ya aplicada ofrece quitar la marca, con confirmación (S-10). |
| 7 | AC-FR010-01 | Añadir a sermón deshabilitado en la versión 1, con su explicación (grupo D Q11). |
| 8 | AC-FR011-01 | Indicadores: resaltado, cinta del marcador, punto de nota y anillo de selección. |
| 9 | AC-FR011-01 | La misma marca se ve en Reina Valera 1909 y en 1858. |
| 10 | AC-FR012-01 | "No se pudo guardar"; el versículo no cambia y no queda ningún dato parcial. |
| 11 | AC-FR010-01 | Preguntar a la IA y Buscar pasajes relacionados abren Charlar y Buscar (Q1b). |

Interactivo en la maqueta:

- A tap on a verse, or Enter on it, adds it to the selection or removes it, and the header updates. Removing the last verse closes the sheet. Escape and the close button clear the selection.
- Resaltar opens and closes the strip. A color shows the indicators state with that color on the selected verses (sample only, not persisted). The checked swatch, Quitar and an applied Guardar open note-editor.html in state remove-highlight or remove-bookmark.
- Copiar versículo opens the copied state. The mockup never writes the system clipboard: it shows the exact text in a `mk-` chrome panel.
- Añadir nota opens note-editor.html in state new, or in state existing for 1:6. Preguntar a la IA and Buscar pasajes relacionados show hints (charlar.html and buscar.html come in later tasks). Compartir shows a hint. Añadir a sermón does nothing.
- Reintentar in write-error returns to the indicators state with a ribbon on 1:3.
- Described only: the 200 ms timing, the transaction and the share sheet.

Changes from the preview: the preview's verse sheet had the five group D actions. It now has eight (screen decision Q1), with "Marcar" renamed Guardar and "Nota" renamed Añadir nota. The action text is 14 sp (--type-body), the radius is 12 dp, the swatches are 30 dp inside 48 dp targets, and the swatch ring is --muted (see "Changes from the approved preview"). SVG icons replace the emoji (Q-1).

### Formato de Copiar versículo

This is the format that AC-FR010-02 refers to. Compartir sends the same text.

A free selection in S-02 (FR-048) uses the same two lines: line 1 is exactly the selected characters, with verse numbers removed and the decorative initial put back, trimmed; the reference covers the first to the last verse touched.

- Line 1: the text of the selected verses, verbatim from the active version, with nothing removed or added. The capital letters of the source are kept, for example "EN el principio" in Reina Valera 1909. No verse numbers and no decorative initial are included; the verse number is not copyable (Verse number and decorative initial).
- Within a contiguous run, the verses are joined with one space.
- In a non-contiguous selection, the runs are in canonical order and are joined with " … " (a space, U+2026 and a space) (V-2).
- Line 2, after one line feed (U+000A): the reference, one space and the short version in parentheses. There is no trailing line feed.
- Reference: the book name from the version's own book table (the same name the reader shows), one space, the chapter, ":" and the verses. A contiguous range is "first-last" with a hyphen-minus, as in group D ("Génesis 1:1-3"). Runs are separated by ", " (for example "Génesis 1:1-3, 5" or "Génesis 1:1, 3"). The selection never spans two chapters (Selection behaviour).
- Short version: "RV 1909" for Reina Valera 1909 (group D example) and "RV 1858" for Reina Valera 1858, by the same pattern (V-3). For Reina Valera Gómez 2004 the proposal is "RVG 2004" (V-3). Everywhere else on screen the full name is used ("Reina Valera 1909"), as in TASK-035.
- The clipboard item is plain text with no formatting. Its label is "Versículo" (V-7).

Examples:

```text
EN el principio crió Dios los cielos y la tierra.
Génesis 1:1 (RV 1909)
```

```text
EN el principio crió Dios los cielos y la tierra. Y la tierra estaba desordenada y vacía, y las tinieblas estaban sobre la haz del abismo, y el Espíritu de Dios se movía sobre la haz de las aguas. Y dijo Dios: Sea la luz: y fué la luz.
Génesis 1:1-3 (RV 1909)
```

```text
EN el principio crió Dios los cielos y la tierra. … Y dijo Dios: Sea la luz: y fué la luz.
Génesis 1:1, 3 (RV 1909)
```

```text
Porque de tal manera amó Dios al mundo, que ha dado á su Hijo Unigénito, para que todo aquel que en él cree, no se pierda, mas tenga vida eterna.
Juan 3:16 (RV 1858)
```

Confirmation: the snackbar reads "Versículo copiado" for one verse and "Versículos copiados" for more than one (aprobada). Android 13 (API 33) and later shows its own clipboard confirmation. To avoid a double notice, the app shows the snackbar only on API 26 to 32 (V-7). The mockup shows the snackbar.

### Indicadores en el versículo

| Indicador | Forma | Tokens | Contraste (claro / oscuro / sepia) | Señal no cromática | TalkBack |
| --- | --- | --- | --- | --- | --- |
| Resaltado | --hl-* background behind the verse text, radius --radius-xs | --hl-y, --hl-g, --hl-b, --hl-p | reading text 10.93 / 9.25 / 7.85 at the lowest; verse number 7.13 / 4.65 / 6.00 | the color name in the strip and in TalkBack | "Resaltado en Amarillo" |
| Marcador | i-bookmark ribbon at 0.8 em, inline right after the verse number; aria-hidden | --accent | 9.50 / 7.30 / 8.06 on --bg; at least 7.13 / 4.65 / 6.00 on a highlight | a shape | "Guardado" |
| Nota | a 6 dp dot in the start margin (--reader-pad-x), aligned with the line where the verse starts; aria-hidden; not a touch target | --accent | 9.50 / 7.30 / 8.06 on --bg | a shape and a position | "Con nota" |
| Seleccionado | --selection background and a 2 dp ring in --selection | --selection | reading text 10.54 / 10.81 / 7.71 | the sheet header names the selection | "seleccionado" |
| Seleccionado y resaltado | keeps the --hl-* background and adds a 2 dp --accent ring (Q3 of the Visual system) | --hl-*, --accent | ring at least 7.13 / 4.65 / 6.00 against the highlight | the ring | "Resaltado en Amarillo, seleccionado" |

- Order of the TalkBack additions after the verse text: highlight, bookmark, note, then selection. Example: "Versículo 6. … Resaltado en Rosa. Guardado. Con nota. Seleccionado." (aprobada).
- In paragraph flow several verses can start on the same line. The ribbon is inline so that it always belongs to one verse. When two noted verses start on the same line, one margin dot stands for both, and TalkBack and the menu ("Tiene una nota") tell them apart (V-4).
- Highlights cover the selected words: in the version where they were made those words are painted, and in other versions the whole verses (FR-011, amended 2026-12-17).
- Marks are stored against the version-independent verse identifier (FR-011), so the same marks show in every version that contains the verse. In Reina Valera 1858, marks on Old Testament verses are kept but are not shown in the reader.
- A tap on a marked verse opens S-08 like any other verse. The marks that apply to the whole selection show as applied (Guardar "Guardado", the checked swatch, Añadir nota "Tiene una nota"). Removal is always the applied action followed by S-10 (AC-FR011-02). The ribbon and the dot are not touch targets.
- Highlight changes fade over --motion-medium (200 ms); with reduced motion they apply at once. An indicator appears only after the write is committed: there is no optimistic display (FR-012).

### S-09 y S-10: note-editor.html

Purpose and entry: the note editor, Screen inventory row S-09, and the remove confirmation, row S-10, which is a state of this file. S-09 opens from Añadir nota in S-08 or from a note row in S-07. S-10 opens from an applied action in S-08 or from Quitar nota in S-09.

- Background: the reader Génesis 1 with the base marks, behind --scrim. S-09 is a modal sheet.
- S-09 sheet: grab handle; the title "Nota"; a reference line in --type-caption --muted ("Génesis 1:3 · Reina Valera 1909"); the verse text in --font-read at 14 sp, clamped to two lines, indented 16 dp with a 2 dp --line rule on the start side; a multi-line text field with the label "Tu nota" and the placeholder "Escribe tu nota", at least 3 lines tall, which grows up to the space above the keyboard and then scrolls.
- S-09 actions: Cancelar (text button) and Guardar (filled --accent button with --on-accent text). For an existing note, a "Quitar nota" text button with i-trash in --error sits on the start side.
- S-09 rules:
  - The field gets focus and the keyboard opens when the sheet opens, and the sheet sits above the keyboard. It slides with --motion-sheet.
  - Guardar is disabled while the field is empty or unchanged. Clearing an existing note does not delete it; Quitar nota does.
  - The text is kept exactly as typed, up to 200,000 characters (V-6).
  - Saving is one transaction. While it runs, Guardar reads "Guardando…" and is disabled. The label appears only if the save takes over 300 ms.
  - On success the sheet closes, the dot appears on the verse and the snackbar reads "Nota guardada".
- Discard dialog: it opens when the text differs from the last saved text and the Reader presses back, taps the scrim, swipes the sheet down or taps Cancelar. Title "¿Descartar la nota?", body "Lo que escribiste no se guardará.", buttons "Seguir editando" and "Descartar" (filled --error with --on-error). Back and a tap outside mean Seguir editando. With no unsaved change, these gestures close the sheet at once.
- S-10 dialog: a centered dialog on --surface with --radius-lg, a title, one body line, and Cancelar (text button) and Quitar (filled --error with --on-error). Focus starts on Cancelar. Back and a tap outside mean Cancelar and return to the origin (S-08 with the selection kept, or S-09 with its text kept) (Screen inventory row S-10). Quitar removes the mark in one transaction. On success the dialog and the origin close, the selection is cleared and the indicator disappears; no snackbar is shown, because the change is visible. On failure, see "Fallo de escritura".
- At 200 % the dialog buttons stack vertically with the destructive button on top, and the S-09 actions wrap to two rows.

S-10 por tipo de marca:

| Tipo | Título | Cuerpo |
| --- | --- | --- |
| Marcador | ¿Quitar el marcador? | Génesis 1:6 dejará de estar en Marcadores y notas. |
| Resaltado, un color | ¿Quitar el resaltado? | Génesis 1:6 dejará de estar resaltado en Rosa. |
| Resaltado, colores mezclados | ¿Quitar el resaltado? | Génesis 1:1-3 dejará de estar resaltado. |
| Nota | ¿Quitar la nota? | La nota de Génesis 1:6 se borrará de este dispositivo. No se puede deshacer. |

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| new | an empty editor for Génesis 1:3; Guardar disabled | AC-FR011-01 |
| editing | typed text; Guardar enabled | AC-FR011-01 |
| existing | the note of Génesis 1:6; Quitar nota shown | AC-FR011-02 |
| saved | sheet closed; dot on 1:3; snackbar "Nota guardada" | AC-FR011-01 |
| discard | the discard dialog over editing | AC-FR011-01 |
| write-error | editing with the text kept and Guardar enabled again; snackbar "No se pudo guardar" with Reintentar | AC-FR012-01 |
| remove-note | S-10 for the note, over existing | AC-FR011-02 |
| remove-bookmark | S-10 for the bookmark, over a static copy of S-08 with 1:6 selected | AC-FR011-02 |
| remove-highlight | S-10 for the Rosa highlight, over the same copy | AC-FR011-02 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Título y referencia | Nota; Génesis 1:3 · Reina Valera 1909 | (aprobada) |
| Campo | Tu nota; Escribe tu nota | (aprobada) |
| Botones | Cancelar, Guardar, Guardando…, Quitar nota | (aprobada) |
| Guardado | Nota guardada | (aprobada) |
| Descarte | ¿Descartar la nota?; Lo que escribiste no se guardará.; Seguir editando; Descartar | (aprobada) |
| S-10 | the four rows of the table above; Cancelar; Quitar | (aprobada) |
| Fallo de escritura | No se pudo guardar | SPEC (FR-012, verbatim) |
| Acción del fallo | Reintentar | (aprobada) |
| Nota de ejemplo | Leer junto con Juan 1:1-5. | datos (sample user content) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR011-01 | Editor de nota en hoja inferior, con la referencia y el versículo (Q12 de pantallas). |
| 2 | AC-FR011-01 | Guardar guarda la nota localmente, unida al versículo e independiente de la versión. |
| 3 | AC-FR011-01 | Diálogo de descarte si hay texto sin guardar. |
| 4 | AC-FR011-02 | Quitar nota con confirmación (S-10). |
| 5 | AC-FR011-02 | S-10 para el marcador y el resaltado, desde una acción ya aplicada en S-08. |
| 6 | AC-FR012-01 | "No se pudo guardar"; el texto sigue en el editor y no queda ninguna nota parcial. |

Interactivo en la maqueta:

- Typing in new moves to editing. Guardar moves to saved. Cancelar, Escape and the scrim open discard from editing, and close to verse-menu.html from new. Seguir editando returns to editing and Descartar opens verse-menu.html.
- Quitar nota opens remove-note. In every S-10 state, Cancelar and Escape return to the origin (existing, or verse-menu.html in state applied), and Quitar opens verse-menu.html in state indicators without that mark.
- Reintentar in write-error moves to saved.
- Described only: the transaction, the keyboard and the 300 ms rule for "Guardando…".

Changes from the preview: the note editor and the dialogs are new in the mockups.

### Fallo de escritura (FR-012)

The same pattern covers every local write: saving or removing a bookmark, saving, changing or removing a highlight, and saving or removing a note.

- Every write is one transaction over the whole selection, so a failure leaves no partial data (FR-012, UC-003-EX1). Nothing on screen changes before the commit.
- The message is the snackbar "No se pudo guardar" (SPEC, verbatim) with an i-error icon and the action "Reintentar" (aprobada). It stays for 10 seconds, and with TalkBack on it stays until it is dismissed. It is announced as a polite live region.
- Bookmark and highlight: the verse shows no change, S-08 stays open with the same selection and Reintentar repeats the same write.
- Note: S-09 stays open with the text unchanged and Guardar enabled again. Reintentar repeats the save. Closing the sheet now opens the discard dialog, because the text is unsaved.
- Chat (WI-032, answers 72 to 74 of `docs/design/decisions.md`): when a reply cannot be saved in Charlar, the same snackbar "No se pudo guardar" appears above the text field, at the end of the conversation, so the Reader can keep writing. Reintentar saves the missing messages into the chat they belong to, also after the Reader has moved to another chat, and the notice closes when a later save succeeds.
- Removal: S-10 closes, the mark stays, the origin stays open and Reintentar repeats the removal.
- Storage full (US-003 SCENARIO 2) is one cause of this state, and the message is the same.

### S-07: annotations.html

Purpose and entry: the Marcadores y notas tab of the Leer drawer, Screen inventory row S-07 (screen decision Q2; group B Q12, confirmed again in TASK-068). It opens from the menu icon in the S-02 top bar and then the second tab. It closes with the scrim, the close button or Atrás.

- Background and drawer: the same as history.html (the dimmed, inert reader; the title "Leer", the close button and the tabs Historial and Marcadores y notas), with the second tab selected and underlined.
- Panel: a simple list with no groups and no filters, ordered by the last time each item was created or edited, newest first (V-9). One row per verse or note range. A verse with both a bookmark and a note is one row only when the note covers exactly that verse (2026-12-17).
- Row (at least 72 dp): leading icons (i-bookmark, i-note, or both) in --accent; the reference in --type-body, weight 600 (for example "Juan 3:16" or "Génesis 1:1-3"); under it a snippet:
  - a row with a note shows the note text in --type-body-sm --ink, clamped to two lines;
  - a bookmark-only row shows the first line of the verse in the active version in --font-read at 14 sp, clamped to one line, as in history.html.
- Highlights are not listed in Release 1 (group B Q12 lists bookmarks and notes; V-10).
- Passage not in the active version: with Reina Valera 1858 active, an Old Testament row keeps its reference and shows "No está en Reina Valera 1858" with i-info instead of the snippet. A tap opens S-04 with the S-05 banner (the same as Q-6 in history.html).
- Tap: a note row closes the drawer, opens S-02 at that verse and opens S-09 with the note. A bookmark-only row closes the drawer and opens S-02 at that verse, scrolled into view. The verse is briefly given the --selection background, which fades over --motion-medium and is static with reduced motion.
- Removal: there is no removal in the list in Release 1. A note is removed from S-09 (reached from its row), and a bookmark from S-08 on the verse. Both go through S-10 (V-11).
- Empty, loading (only if the load takes over 300 ms) and error blocks.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | four rows: Juan 3:16 (bookmark and note), Génesis 1:6 (bookmark and note), Génesis 1:4 (bookmark), Salmos 23:1 (bookmark) | AC-FR011-01 |
| nt-active | the same rows with Reina Valera 1858: Génesis and Salmos show "No está en Reina Valera 1858"; Juan 3:16 keeps its note | AC-FR011-01, AC-FR003-02 |
| empty (aprobada) | "Aún no tienes marcadores ni notas" | AC-FR011-01 |
| loading (aprobada) | four skeleton rows | AC-FR027-01 |
| error (aprobada) | "No se pudieron cargar tus marcadores y notas" with Reintentar | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Referencias y versículos | Juan 3:16, Génesis 1:4, Génesis 1:6 and Salmos 23:1 from `bible/` | datos |
| Cajón y pestañas | Leer, Cerrar, Historial, Marcadores y notas | (aprobada) |
| Notas de ejemplo | Para compartir con mi familia esta semana.; Leer junto con Juan 1:1-5. | datos (sample user content) |
| Etiquetas de las filas (TalkBack) | Juan 3:16, marcador y nota. Para compartir con mi familia esta semana.; Génesis 1:4, marcador. | (aprobada) |
| Entrada no disponible | No está en Reina Valera 1858 | (aprobada) |
| Vacío | Aún no tienes marcadores ni notas; Toca un versículo y elige Guardar o Añadir nota. | (aprobada) |
| Carga y error | Cargando marcadores y notas; No se pudieron cargar tus marcadores y notas; Reintentar | (aprobada) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR011-01 | Pestaña Marcadores y notas del cajón de Leer (Q2). |
| 2 | AC-FR011-01 | Fila: libro, capítulo y versículo, y el fragmento de la nota (Q12 del grupo B). |
| 3 | AC-FR011-01 | Tocar una fila abre el versículo en el lector, o el editor de nota. |
| 4 | AC-FR003-02 | Un versículo que no está en la versión activa abre el selector con el aviso S-05. |
| 5 | AC-FR011-01 | Estado vacío. |
| 6 | AC-FR027-01 | Error al cargar, con Reintentar. |

Interactivo en la maqueta:

- The Juan 3:16 and Génesis 1:6 rows open note-editor.html in state existing. The Génesis 1:4 row opens verse-menu.html in state indicators. Salmos 23:1 shows a hint. In nt-active, the Génesis and Salmos rows open picker.html in state na-book.
- The Historial tab opens history.html. The scrim, the close button and Escape open reader.html. Reintentar returns to default.
- Tamaño changes only the dimmed reader (Q-3).

Changes from the preview: the list is new in the mockups. It follows the 412 dp width, the 19.5:9 height, the SVG icons and the 48 dp targets of the conventions.

### Accesibilidad (TASK-036)

- TalkBack, verses: each verse is one focusable node labelled as in "Indicadores en el versículo". It has the custom action "Abrir menú del versículo", and while S-08 is open the actions "Añadir a la selección" and "Quitar de la selección" (aprobada). Verses use the WCAG 2.5.8 inline exception, and these actions are the accessible path.
- TalkBack, S-08: the pane title is "Menú del versículo, <referencia>". Each row is one node with its label, and its subtitle as the state description ("Guardado", "Amarillo", "Tiene una nota"). Añadir a sermón is announced as disabled, with its explanation. Swatches are radio buttons in a group labelled "Color de resaltado", with a check as the state. A change to the selection announces "<N> versículos seleccionados" (aprobada).
- TalkBack, S-09, S-10 and the discard dialog: focus moves to the title on opening and returns to the origin control on closing. The text field has the visible label "Tu nota", not just a placeholder.
- Snackbars are polite live regions, and a snackbar with an action stays until it is dismissed while TalkBack is on (Fallo de escritura).
- Touch targets: every row, button, swatch and close control is at least 48x48 dp. The ribbon and the note dot are not interactive.
- Font scale 200 %: the S-08 sheet scrolls under a fixed header, the strip wraps, row labels wrap and are never truncated, the dialog buttons stack, the S-09 field scrolls inside the sheet, and the S-07 snippets keep their 2-line and 1-line clamps while the references wrap.
- No color-only signal: highlights have names (strip, TalkBack, S-10 body); bookmarks and notes are shapes; the selection is named in the sheet header; the disabled action has words; errors have i-error and words; destructive buttons say "Quitar" or "Descartar" and are not shown only in red.
- Contrast: every pair used here is in the Contrast table (the lowest is 4.65, the dark --accent on --hl-y). The disabled row at opacity .45 is exempt (WCAG 1.4.3), and its explanation is drawn at full opacity in --muted (4.96 / 6.27 / 5.00 on --surface).

### Plan de maquetas (TASK-036)

These rules are for the later Code stage. The three files follow every rule in Mockup conventions, with the shared CSS, sprite and JavaScript copied byte for byte at v1.

- Bible data: reuse only rows that are already verbatim in `docs/design/reader.html` and `docs/design/history.html`: `rv_1909` Génesis 1:1-8, Salmos 23:1 and Juan 3:16, and `rv_1858` Juan 3:16. Any other verse must be copied from `bible/`, which is not in the current checkout.
- Base marks (the same in verse-menu.html and note-editor.html; annotations.html lists the bookmarks and notes among them): Génesis 1:2 Amarillo; 1:4 bookmark; 1:5 Azul; 1:6 Rosa, bookmark and the note "Leer junto con Juan 1:1-5."; 1:8 Verde; Juan 3:16 Amarillo, bookmark and the note "Para compartir con mi familia esta semana."; Salmos 23:1 bookmark. Génesis 1:1 and 1:3 have no marks. The saved and write-error states add to this data as described in their rows.
- verse-menu.html: the states default, multi, non-contiguous, highlight, applied, copied, indicators, juan-1909, juan-1858 and write-error, with annotations 1 to 11 as in its AC table. The clipboard panel is `mk-` chrome.
- note-editor.html: the states new, editing, existing, saved, discard, write-error, remove-note, remove-bookmark and remove-highlight, with annotations 1 to 6 as in its AC table. The S-08 background for remove-bookmark and remove-highlight is a static copy of the applied state.
- annotations.html: the states default, nt-active, empty, loading and error, with annotations 1 to 6 as in its AC table. The drawer markup is the same as in history.html.
- Each file's mockup note carries `data-ac="AC-FR027-03"`. The external-request grep of TASK-035 must print nothing, and `#audit=1` must report PASS at 412 and 360 dp.

### Cobertura de AC (TASK-036)

| AC | Archivo y elemento |
| --- | --- |
| AC-FR010-01 | verse-menu.html, the sheet with the seven FR-010 labels in order plus Compartir (annotations 1, 2 and 7); the 200 ms budget is in the S-08 Timing paragraph |
| AC-FR010-02 | verse-menu.html, Copiar versículo and the copied state with the clipboard panel (annotation 4); the format is in "Formato de Copiar versículo" |
| AC-FR011-01 | verse-menu.html, the highlight strip, the indicators and the juan-1909 and juan-1858 states (annotations 5, 8 and 9); note-editor.html, Guardar; annotations.html, rows |
| AC-FR011-02 | verse-menu.html, the applied state (annotation 6); note-editor.html, the remove-note, remove-bookmark and remove-highlight states (S-10) |
| AC-FR012-01 | note-editor.html, the write-error state; verse-menu.html, the write-error state; the "Fallo de escritura" rules |
| AC-FR027-03 | the note of every file and the approval in TASK-042 |

### Defaults to confirm at the TASK-042 review (TASK-036)

The user has not answered these questions. On 2026-12-16 the recommended option of each was applied, and each is "default, approved at the TASK-042 review".

- V-1 (timing): the verse menu slides in with --motion-fast (150 ms), not --motion-sheet, so the eight labels are on screen within the 200 ms of AC-FR010-01.
- V-2 (non-contiguous copy): the runs are joined with " … " in the text and with ", " in the reference ("Génesis 1:1, 3").
- V-3 (version in the copied reference): group D's short form "RV 1909" is kept, with "RV 1858" by the same pattern and "RVG 2004" for Reina Valera Gómez 2004. The full names stay on screen. The alternative is the full name in the copy, for example "(Reina Valera 1909)".
- V-4 (indicators in paragraph flow): the ribbon is inline after the verse number; the note dot stays in the margin (group C), with one dot per line when two noted verses start on the same line.
- V-5 (note anchor): a note belongs to one verse or to one contiguous range, stored as the version-independent IDs of its first and last verses. Añadir nota is disabled for a non-contiguous selection. Confirmed by the user on 2026-12-17 (WI-019).
- V-6 (note length): at most 200,000 characters, a technical cap approved by the user on 2026-12-17; beyond it the save fails.
- V-7 (copy confirmation): the "Versículo copiado" snackbar shows only on API 26 to 32, because Android 13 and later shows its own clipboard confirmation. The clipboard label is "Versículo".
- V-8 (related search for a long selection): the query is the joined text of the selection, trimmed by the search engine to its input limit (a detail for the search Work Item).
- V-9 (S-07 order): the last created or edited item first. The alternative is canonical Bible order.
- V-10 (highlights in S-07): not listed, as group B Q12 names only bookmarks and notes.
- V-11 (removal in S-07): no removal in the list. Removal goes through S-08 or S-09, then S-10.
- V-12 (light confirmations): Guardar and Nota show a snackbar ("Versículo guardado", "Nota guardada"); a highlight and a removal show none, because the change is visible on the verse.
- V-13 (after an action): Copiar versículo, Guardar, a highlight color, Compartir, Preguntar a la IA and Buscar pasajes relacionados close S-08 and clear the selection.
- V-14 (icon for Añadir a sermón): i-plus from the shared sprite, so the sprite stays at v1.

### Points for the user (TASK-036)

These are recorded for the user and are not edited here. SPEC.md and PRODUCT.md stay unchanged.

- Seven or eight actions: AC-FR010-01 says "the menu shows the seven actions of FR-010", and screen decision Q1 (confirmed by the user) adds Compartir as an eighth. The design meets the AC because the seven labels are present in order. On 2026-12-17 the user approved changing the AC text to "the seven actions of FR-010 and Compartir" (TASK-068); SPEC.md AC-FR010-01 was amended.
- Q11 and Q12 IDs: Decisions use Q11 for Añadir a sermón (group D, chosen by the user and "confirmed again in TASK-068") and Q12 for the bookmarks and notes list (group B, also "confirmed again in TASK-068"). The Screen decisions reuse Q11 for the back rule and Q12 for the note editor, both "default, approved at the TASK-042 review". The same ID carries two subjects with two different statuses. This section qualifies each reference. A later edit could rename the screen decisions (for example SQ11 and SQ12) if the user agrees.
- Release 1 sermon: group D Q11 and group B Q12 are both confirmed again in TASK-068, so the disabled Añadir a sermón and the S-07 list in these mockups depend on that later confirmation.

## Buscar y descarga de vectores (TASK-037)

> Retirada el 2026-12-18 (WI-039): S-11 está retirada y fusionada en S-13, modo Buscar; buscar.html se borra en WI-039. Las reglas de esta sección valen para el modo Buscar y para S-12 solo con los cambios de «Correcciones (WI-039)» y de «Charlar en una sola pantalla (WI-039)» (U-5, U-6). Se conserva como historial de la aprobación del 2026-12-16.

TASK-037 specifies and mocks up S-11 (buscar.html) and S-12 (vector-download.html), for AC-FR027-03, AC-FR013-01, AC-FR014-01, AC-FR015-01, AC-FR015-02, AC-FR016-01, AC-FR017-01, AC-FR038-01, AC-FR045-01, AC-FR045-02 and AC-FR046-01. The shared rules are in Mockup conventions above. All Bible text is Reina Valera 1909 or 1858, copied verbatim from rows that are already in the existing mockups (see "Plan de maquetas (TASK-037)"). The choices made here without a user answer are listed under "Defaults to confirm at the TASK-042 review (TASK-037)" as W-1 to W-21. This section adds no dependency, changes no ADR, changes no data or schema and changes no CI, hook or secret. It adds no icon to the shared sprite, which stays at v1. W-15 names a possible later dependency only as a question for a later Work Item.

### S-11: buscar.html

Purpose and entry: the Buscar tab root, Screen inventory row S-11. It opens from the Buscar tab, from Buscar pasajes relacionados in S-08 (screen decision Q1b) and from the S-18 status line when a version has no vectors (screen decision Q6).

- Top bar: the title "Buscar" in --type-title, and under it the full name of the active version in --type-label --muted ("Reina Valera 1909"). The title is not interactive, and the bar has no menu icon because Buscar has no drawer.
- Query box: a 56 dp field on --surface with a 1 dp --muted border and --radius-md, 16 dp from the screen edges. It has a leading i-search icon (decorative, aria-hidden), the text in --type-body, and the placeholder "Busca una idea, una referencia o unas palabras" (aprobada). A clear button (i-close, 40 dp visual in a 48 dp target, label "Borrar búsqueda") is shown only while the field has text.
- Submit: only through the keyboard's search action (Android imeAction Search; in the mockup an input of type search with enterkeyhint search, and Enter). The field has no separate submit button. An empty or blank query does nothing. Results are not updated while the Reader types (FR-013 "submits").
- Clear: empties the field, removes the results, shows the default content and moves the focus to the field with the keyboard open.
- Focus (W-20): when the tab opens with no query, the field takes focus and the keyboard opens. When the tab opens with a kept query, the field does not take focus. An arrival from S-08 fills the field, runs the query and keeps the keyboard closed.
- Content below the field, from top to bottom: the S-12 card when the active version has no vectors; the pinned reference row (Referencia directa); the "Coincidencias exactas" section; the "Por significado" section; and the note on the maximum number of results. Every block is optional and follows the rules below.
- Default content, with no query: the empty block (shared .empty) with i-search, the title "Busca por significado" (aprobada) and the body "Escribe una idea, como «El perdón de los enemigos», una referencia, como «Juan 3:16», o unas palabras exactas." (aprobada). The block has no recent searches, because SPEC.md does not ask for them.
- Back: at the tab root, back follows screen decision Q11 and goes to Leer. The query, the results and the scroll position are kept when the Reader leaves the tab and comes back.
- Version change: the results always belong to the active version. If the version changes in S-18, the kept query runs again for the new version when the Reader returns to Buscar.

### Resultados y relevancia

- Result row (FR-015): a list item at least 72 dp tall, 16 dp horizontal padding, with no dividers and 12 dp between rows.
- Line 1: the reference in --type-subtitle --ink (for example "Salmos 23:1"). The relevance indicator sits at the end of the line.
- Line 2: the verse text, verbatim from the active version, in --font-read at 14 sp (the .row-snippet face, without its 2-line clamp; W-9). The reader font step does not change it (Q-3).
- Line 3: the "coincidencia exacta" chip on the start side for exact matches, and an "Abrir capítulo" text button (.btn-text with i-chev-right, 48 dp tall) on the end side.
- Abrir capítulo (AC-FR015-02): switches to the Leer tab and opens S-02 at that verse in the active version. The verse scrolls into view and gets the --selection background for a moment, which fades over --motion-medium, as in S-07. Back returns to S-11 with everything kept (Q11). The button is the only interactive part of the row (W-8). The verse text opens no menu, because the verse menu opens only from the reader (screen decision Q1c).
- Relevance indicator (Decisions group E): a bar 48 dp wide and 4 dp tall, with --radius-full, a --line track and an --accent fill, followed by the label in --type-caption --muted. The bar fill is a fixed step for each label, not the raw score: 3/3 for "Muy relevante", 2/3 for "Relevante" and 1/3 for "Posible" (W-7). The bar is aria-hidden; the label carries the meaning, so color is never the only signal.
- Calibration (RSK-005, still open): e5 cosine scores fall in a narrow range, so the two thresholds that separate the three labels, and the floor below which a verse is not shown, are set on the approved test query set (AC-FR013-02, WI-026). The mockup labels are examples and do not come from any computed score.
- Maximum: the "Por significado" section shows at most the configured maximum, which is 15 by default (FR-013). It is changed in Ajustes > Buscar (S-20), not on this screen (group E). Under the last result, a note in --type-caption --muted reads "Se muestran hasta 15 resultados. Puedes cambiarlo en Ajustes > Buscar." (aprobada), with the number taken from the setting, followed by a text button "Ajustes de búsqueda" (aprobada) that opens S-20.
- Exact matches (FR-038, Decisions group E): the section "Coincidencias exactas" comes first, under a .list-h header, and lists the verses whose words match the query once accents, capitals and the old spellings of 1858 and 1909 are ignored. Each row carries the chip "coincidencia exacta" (SPEC, verbatim, lower case): --radius-full, a 1 dp --muted border, --accent text on --surface and a leading i-check icon at 18 dp. The rows are in canonical Bible order. The section shows at most 5 rows, followed by a text button "Ver las N coincidencias exactas" (aprobada) that expands the rest in place (W-5). The maximum setting applies only to "Por significado".
- Emphasis (W-6): in exact rows only, the matched words of the verse are set in weight 700, with no color change. Old spellings count, so "fue" emphasises "fué". This shows why the verse matched. Meaning rows show no emphasis, because they have no word match and emphasis there would mislead. The text itself is never changed.
- Duplicates (W-4): a verse that is both an exact match and a meaning result is shown once, in "Coincidencias exactas", with its chip and its relevance label. It is removed from "Por significado", which then fills up to the maximum with the next results. The vector scan scores every verse, so every exact row has a relevance label. When the version has no vectors, exact rows show the chip and no relevance indicator.
- "Por significado" (aprobada) is the .list-h header of the meaning results. It is shown only when the "Coincidencias exactas" section or the pinned reference row is also on screen.
- Searching: if results take longer than 300 ms, three skeleton rows (shared .skel) are shown and a polite live region announces "Buscando…" (aprobada). The 2-second budget of FR-013 is measured in the app with the model warm (AC-FR013-05) and is not drawn in the mockup.
- Preparing (screen decision Q7, W-11): while the model is still loading in the background, a submitted query shows its exact matches at once, because they need no model. The meaning section shows the shared .spinner and "Preparando la búsqueda…" (aprobada, Q7) in a polite live region. The query is kept and runs on its own as soon as the model is ready.
- Empty: when nothing is above the floor and there are no exact matches, the .empty block shows i-search, "No se encontraron pasajes" (aprobada) and "Prueba con otras palabras o con una referencia, como «Juan 3:16»." (aprobada).
- Offline (FR-014): search shows no network notice and makes no network request. The only network use in Buscar is the S-12 download, which never carries the query.

### Referencia directa (FR-016)

- Detection: the query is a reference when it is a book name from the active version's book table (accents and capitals ignored), then a chapter, and optionally ":" with a verse or a range ("Juan 3:16", "Juan 3", "Juan 3:16-18") (W-3). A book name on its own is searched as words. Abbreviations are left to the search Work Item.
- Submit (W-1): a valid reference opens S-02 at once, in the Leer tab, at that verse, with the same brief --selection fade as Abrir capítulo. This meets US-004 scenario 2 ("Juan 3:16 opens"). Back returns to S-11 (Q11), which then shows the pinned row and the meaning results.
- Pinned row: the first row, a full-width .row on --surface with --radius-lg and a 1 dp --line border. It has the leading icon i-book in --accent, the title "Ir a Juan 3:16" (aprobada) in --type-subtitle, a single line of the verse text clamped to one line in --font-read at 14 sp, and a trailing i-chev-right. A tap opens S-02 at that verse again.
- Meaning results for a reference (W-2): "Por significado" lists passages related to the referenced verses, using their text as the query (trimmed to the engine's input limit, as in V-8) and leaving out the referenced verses. The typed reference string is not embedded. The header reads "Relacionados con Juan 3:16" (aprobada).
- A passage missing from the active version (for example "Juan 22", or an Old Testament reference with Reina Valera 1858 active) opens S-04 with the S-05 banner, as in the picker.html states na-chapter and na-book. S-11 keeps the query and shows no pinned row.
- Related search from S-08 (screen decision Q1b, W-21): the query is the text of the selection, and the selected verses are left out of the results, so the query does not find itself.

### No disponible (FR-017)

- Trigger: the embedding model, or the index of the bundled version (Reina Valera Gómez 2004), cannot be loaded. A downloaded version whose index fails its check is shown with the S-12 check-failed card instead (AC-FR045-02).
- A .banner.is-error sits under the query box. It has i-error, the title "La búsqueda no está disponible" (SPEC, verbatim) and the body "Puedes seguir leyendo. Las coincidencias exactas siguen funcionando." (aprobada). The actions are "Ir a Leer" (aprobada, .btn-outline), which switches to the Leer tab, and "Reintentar" (aprobada, .btn-text), which tries to load again.
- The banner is shown as soon as the load fails and again with each search (AC-FR017-01: "when the Reader searches"). The query box stays enabled, and exact matches still show under the banner (W-10). The app does not crash, and the reader is not affected.

### S-12: vector-download.html

Purpose and entry: the one-time vector download, Screen inventory row S-12. It is a card inside S-11 (Decisions group E), shown while the active version's vectors are not installed: Reina Valera 1909 (about 12 MB) or Reina Valera 1858 (about 3 MB; RSK-007, ADR-004). The sizes are approximate. The app shows the real size from the remote file's metadata (W-17). The S-18 status line "Búsqueda por significado: requiere descarga" (Q6) opens S-11 with this card, and the download starts only from the card. The card is not a back entry and cannot be dismissed while the vectors are missing.

- Placement: the shared .card, directly under the query box. With a query, the "Coincidencias exactas" section is still shown, and the card stands in place of "Por significado" (FR-046: exact-text search stays available). No pinned meaning results are shown, because semantic search for that version stays off (AC-FR045-01).
- Card anatomy: a leading 24 dp icon; the title in .card-title; the body in --type-body-sm; a status line; then a progress area or actions in .banner-actions. User copy never says "vectores". It says "búsqueda por significado" and "archivo".
- Offer, on Wi-Fi: i-download in --accent; the title "Búsqueda por significado" (aprobada); the body "Para buscar por significado en Reina Valera 1909 hace falta descargar un archivo de unos 12 MB, una sola vez. Mientras tanto puedes leer y buscar coincidencias exactas." (aprobada); the status line i-wifi with "Conectado a Wi-Fi" (aprobada) in --muted; and the button "Descargar" (.btn). The tap on Descargar is the confirmation of AC-FR045-01. No extra dialog is shown, because group I keeps dialogs for destructive or blocking choices.
- Offer, on mobile data (W-12): the same card, with the status line in --warning, i-wifi and "Estás usando datos móviles. La descarga usa unos 12 MB de tu plan." (aprobada). The button reads "Descargar con datos móviles" (aprobada), so the confirmation is explicit. No rule in SPEC.md or any ADR limits the download to Wi-Fi.
- Offline: the status line i-alert with "Sin conexión. Conéctate a internet para descargar." (aprobada), and "Descargar" disabled at opacity .45, with the status line at full opacity.
- Downloading: the title "Descargando la búsqueda por significado" (aprobada); a determinate bar 4 dp tall, full width, with an --line track and an --accent fill and --radius-full (per-file CSS with tokens only; the shared CSS has no progress class); the status line "4,8 MB de 12 MB · 40 %" (aprobada, decimal comma); and the actions "Pausar" (.btn-outline, i-pause) and "Cancelar" (.btn-text).
- Paused: the bar stops; the status line reads "En pausa · 4,8 MB de 12 MB" (aprobada); the actions are "Reanudar" (.btn, i-download, because the sprite has no play icon) and "Cancelar". A paused download keeps its partial file.
- Cancel (W-14): no dialog. It deletes the partial file and returns to the offer.
- Verifying: when the bytes are all received, the title reads "Comprobando el archivo…" (aprobada), the bar is indeterminate (static with reduced motion) and the card has no actions. The check compares the file header (model ID, dimension and preprocessing version; ADR-004, RSK-004) with the app's model, and the file's size and checksum with the remote metadata. Semantic search for the version stays off until the check passes (AC-FR045-01).
- Done (W-18): the icon is i-check in --success; the title "Búsqueda por significado lista" (aprobada); and the body "Ya puedes buscar por significado en Reina Valera 1909." (aprobada). If a query is on screen, it runs again and "Por significado" appears. The card has a close button (i-close, label "Cerrar aviso") and goes away on the next query.
- Interrupted (FR-046): the icon is i-error in --error; the title "La descarga se interrumpió" (aprobada); the reason line "Motivo: se perdió la conexión." (aprobada); the line "Puedes seguir leyendo y buscar coincidencias exactas." (aprobada); and the actions "Reanudar" (.btn) and "Cancelar". Reanudar continues from the partial file. If the server cannot resume, the download starts again from zero without a new prompt.
- Failed: the same pattern with the title "No se pudo descargar" (aprobada) and "Reintentar" (.btn, i-retry), which starts again from zero.
- Check failed (AC-FR045-02, W-16): the title "El archivo no es válido" (aprobada); the reason "Motivo: el archivo no corresponde a esta versión de la app y se descartó." (aprobada); the same "Puedes seguir leyendo…" line; and the action "Reintentar". The file is deleted and semantic search for that version stays off. The same card is shown when an installed index for 1909 or 1858 fails the header check on a later load. When the Reader taps Reintentar on the unavailable banner, the damaged file is deleted and its download starts at once, unless another download is running; then the card above stays and its Reintentar starts it.
- Lifetime (W-15): the download continues while the app is running, on any tab. Only one download runs at a time. If the app is closed, the download is shown as interrupted on the next opening, with the reason "Motivo: la app se cerró." (aprobada). It does not resume by itself.
- Wi-Fi lost during a download (W-13): when a download started on Wi-Fi and only mobile data remains, the download pauses. The card shows interrupted with "Motivo: se perdió la conexión Wi-Fi." (aprobada) and the button "Reanudar con datos móviles" (aprobada).

Motivos:

| Causa | Estado | Motivo (aprobada) | Acción |
| --- | --- | --- | --- |
| Sin conexión durante la descarga | interrupted | Motivo: se perdió la conexión. | Reanudar |
| Wi-Fi perdido, solo datos móviles | interrupted | Motivo: se perdió la conexión Wi-Fi. | Reanudar con datos móviles |
| App cerrada | interrupted | Motivo: la app se cerró. | Reanudar |
| Servidor no disponible o error HTTP | failed | Motivo: el servidor no respondió. | Reintentar |
| Sin espacio | failed | Motivo: no hay espacio suficiente en el dispositivo. | Reintentar |
| Cabecera, tamaño o suma no coinciden | check-failed | Motivo: el archivo no corresponde a esta versión de la app y se descartó. | Reintentar |

### Estados de buscar.html

| id | Qué muestra | AC |
| --- | --- | --- |
| default | an empty field with focus; the "Busca por significado" block; Reina Valera 1909 active with vectors | AC-FR013-01 |
| preparing | the query "fue la luz"; Génesis 1:3 under "Coincidencias exactas"; the meaning section with the spinner and "Preparando la búsqueda…" | AC-FR013-01, AC-FR038-01 |
| searching (aprobada) | the query "El Señor es mi pastor"; three skeleton rows | AC-FR013-01 |
| results | airplane mode; the query "El Señor es mi pastor"; 7 meaning rows (Salmos 23:1 Muy relevante; 23:2, 23:3 and 23:4 Relevante; 23:6, 23:5 and Juan 3:16 Posible); the note on the maximum | AC-FR013-01, AC-FR014-01, AC-FR015-01, AC-FR015-02 |
| exact | the query "fue la luz"; Génesis 1:3 with "coincidencia exacta", "fué la luz" in bold and Muy relevante; "Por significado": Génesis 1:4 and 1:5 Relevante, 1:2 and 1:1 Posible | AC-FR038-01, AC-FR015-01 |
| reference | the query "Juan 3:16" after returning from the reader; the pinned row "Ir a Juan 3:16"; "Relacionados con Juan 3:16": Mateo 1:1 and Salmos 23:1 Posible | AC-FR016-01 |
| related | an arrival from S-08 with the text of Génesis 1:3 as the query; Génesis 1:4 Muy relevante, 1:5 Relevante and 1:2 Posible; 1:3 left out | AC-FR015-01 |
| empty | the query "qwerty"; "No se encontraron pasajes" | AC-FR013-01 |
| unavailable | the query "fue la luz"; the banner "La búsqueda no está disponible" with Ir a Leer and Reintentar; Génesis 1:3 still under "Coincidencias exactas" | AC-FR017-01 |
| no-vectors | Reina Valera 1909 with no vectors and no query; the S-12 card in its offer state (Wi-Fi) | AC-FR045-01 |

### Estados de vector-download.html

The background is always S-11 with Reina Valera 1909 active and the query "fue la luz" (Génesis 1:3 under "Coincidencias exactas"). The only exception is offer-1858, which uses Reina Valera 1858 with the query "engendró" (Mateo 1:2 and 1:3).

| id | Qué muestra | AC |
| --- | --- | --- |
| offer | the card on Wi-Fi, "unos 12 MB", Descargar | AC-FR045-01 |
| offer-mobile | the --warning mobile-data line; "Descargar con datos móviles" | AC-FR045-01 |
| offer-offline | "Sin conexión…"; Descargar disabled | AC-FR046-01 |
| offer-1858 | the card for Reina Valera 1858, "unos 3 MB" | AC-FR045-01 |
| downloading | the bar at 40 %, "4,8 MB de 12 MB · 40 %", Pausar and Cancelar; no meaning results | AC-FR045-01 |
| paused | "En pausa · 4,8 MB de 12 MB", Reanudar and Cancelar | AC-FR046-01 |
| verifying | "Comprobando el archivo…", an indeterminate bar, no actions; semantic search still off | AC-FR045-01, AC-FR045-02 |
| done | "Búsqueda por significado lista"; "Por significado" now shown under the exact match | AC-FR045-01 |
| interrupted | "La descarga se interrumpió", "Motivo: se perdió la conexión.", Reanudar; exact match still shown | AC-FR046-01 |
| failed | "No se pudo descargar", "Motivo: no hay espacio suficiente en el dispositivo.", Reintentar | AC-FR046-01 |
| check-failed | "El archivo no es válido", its reason, Reintentar; semantic search off | AC-FR045-02 |

### Textos (TASK-037)

| Elemento | Texto | Estado |
| --- | --- | --- |
| No disponible | La búsqueda no está disponible | SPEC (FR-017, verbatim) |
| Marca exacta | coincidencia exacta | SPEC (FR-038, verbatim) |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Acción de S-08 | Buscar pasajes relacionados | SPEC (FR-010) |
| Texto bíblico | Génesis 1:1-5, Salmos 23:1-6, Juan 3:16 and Mateo 1:1 (1909); Mateo 1:2-3 (1858), from existing mockups | datos |
| Título y campo | Buscar; Busca una idea, una referencia o unas palabras; Borrar búsqueda | (aprobada) |
| Secciones | Coincidencias exactas; Por significado; Relacionados con Juan 3:16 | (aprobada; the first from Decisions group E) |
| Relevancia | Muy relevante, Relevante, Posible | (aprobada; Decisions group E) |
| Botones de fila | Abrir capítulo; Ver las N coincidencias exactas | (aprobada; Abrir capítulo as in S-15, Q10) |
| Referencia | Ir a Juan 3:16 | (aprobada) |
| Máximo | Se muestran hasta 15 resultados. Puedes cambiarlo en Ajustes > Buscar.; Ajustes de búsqueda | (aprobada) |
| Carga | Preparando la búsqueda…; Buscando… | (aprobada; the first from screen decision Q7) |
| Inicio y vacío | Busca por significado; Escribe una idea, como «El perdón de los enemigos», una referencia, como «Juan 3:16», o unas palabras exactas.; No se encontraron pasajes; Prueba con otras palabras o con una referencia, como «Juan 3:16». | (aprobada) |
| No disponible, cuerpo y acciones | Puedes seguir leyendo. Las coincidencias exactas siguen funcionando.; Ir a Leer; Reintentar | (aprobada) |
| Consultas de ejemplo | El Señor es mi pastor; fue la luz; engendró; qwerty | datos (sample queries) |
| S-12 oferta | Búsqueda por significado; the body of the offer; Conectado a Wi-Fi; Estás usando datos móviles. La descarga usa unos 12 MB de tu plan.; Sin conexión. Conéctate a internet para descargar.; Descargar; Descargar con datos móviles | (aprobada) |
| S-12 progreso | Descargando la búsqueda por significado; 4,8 MB de 12 MB · 40 %; En pausa · 4,8 MB de 12 MB; Pausar; Reanudar; Cancelar; Comprobando el archivo… | (aprobada) |
| S-12 resultado | Búsqueda por significado lista; Ya puedes buscar por significado en Reina Valera 1909.; Cerrar aviso | (aprobada) |
| S-12 fallos | La descarga se interrumpió; No se pudo descargar; El archivo no es válido; the six reasons in "Motivos"; Puedes seguir leyendo y buscar coincidencias exactas.; Reintentar; Reanudar con datos móviles | (aprobada) |
| Estado en S-18 | Búsqueda por significado: requiere descarga | (aprobada; screen decision Q6) |
| Anuncios (TalkBack) | Descarga de la búsqueda por significado, 40 %; 7 resultados; 1 coincidencia exacta | (aprobada) |

### AC de las maquetas (TASK-037)

buscar.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR013-01 | Una sola caja para significado, referencia y palabras exactas; se envía con la tecla de búsqueda (grupo E). |
| 2 | AC-FR015-01 | Fila: referencia, texto del versículo, relevancia y Abrir capítulo. |
| 3 | AC-FR015-01 | Relevancia: barra fina y etiqueta Muy relevante, Relevante o Posible (grupo E). |
| 4 | AC-FR015-02 | Abrir capítulo abre el lector en ese versículo. |
| 5 | AC-FR038-01 | Sección "Coincidencias exactas" arriba, con la marca "coincidencia exacta". |
| 6 | AC-FR016-01 | Una referencia abre el pasaje; al volver, la fila "Ir a Juan 3:16" y los resultados relacionados. |
| 7 | AC-FR014-01 | Funciona en modo avión: ningún aviso de red y ninguna petición. |
| 8 | AC-FR013-01 | Hasta 15 resultados por defecto; se cambia en Ajustes > Buscar. |
| 9 | AC-FR013-01 | "Preparando la búsqueda…" mientras carga el modelo (Q7). |
| 10 | AC-FR017-01 | "La búsqueda no está disponible"; la lectura sigue disponible. |
| 11 | AC-FR045-01 | Versión sin vectores: tarjeta S-12 (Q6); las coincidencias exactas siguen. |
| 12 | AC-FR013-01 | Sin resultados. |

vector-download.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR045-01 | Tarjeta: tamaño aproximado y tipo de red. |
| 2 | AC-FR045-01 | Descargar confirma; con datos móviles la confirmación es explícita. |
| 3 | AC-FR045-01 | Progreso con Pausar y Cancelar. |
| 4 | AC-FR045-01 | "Comprobando el archivo…": la búsqueda por significado sigue apagada hasta pasar la comprobación. |
| 5 | AC-FR046-01 | Interrumpida: motivo y Reanudar; lectura y coincidencias exactas disponibles. |
| 6 | AC-FR046-01 | Fallida: motivo y Reintentar. |
| 7 | AC-FR045-02 | Archivo no válido: se descarta y la búsqueda por significado sigue apagada. |
| 8 | AC-FR045-01 | Lista: aparecen los resultados por significado. |

### Accesibilidad (TASK-037)

- TalkBack, the field: the accessible name is "Buscar" with the placeholder as a hint. The keyboard action is announced as "Buscar". The clear button is labelled "Borrar búsqueda" (aprobada).
- TalkBack, results: each section header is a heading. A result row is one node that reads the reference, the relevance label, "coincidencia exacta" when present, and the verse text. Abrir capítulo is a separate node labelled "Abrir capítulo, Salmos 23:1" (aprobada). The pinned row reads "Ir a Juan 3:16". The bar is aria-hidden.
- Live regions (polite): "Buscando…", "Preparando la búsqueda…", the result count when results arrive ("7 resultados", "1 coincidencia exacta"), the unavailable banner, and the S-12 changes (download started, 25, 50 and 75 %, verifying, done, and each failure with its reason). The bar is a progressbar with the name "Descarga de la búsqueda por significado" and its value, and it does not announce every tick.
- Focus: after a submit the focus stays in the field. After back from S-02 it returns to the Abrir capítulo button or the pinned row that was used. When the S-12 card changes state, focus stays on the card's primary action.
- Touch targets: the field, the clear button, Abrir capítulo, the pinned row, "Ver las N coincidencias exactas", the note button and every card button are at least 48x48 dp. The chip and the bar are not interactive.
- Font scale 200 %: the relevance indicator moves under the reference, line 3 wraps with Abrir capítulo on its own line, the verse text is never truncated (the pinned row may wrap to two lines), the card actions wrap, and the status line wraps.
- No color-only signal: the relevance has words; the exact match is a chip with words and an icon; the mobile-data notice has i-wifi and words; errors have i-error and words; the progress has a percent and MB text.
- Contrast: every pair is in the Contrast table: --accent on --surface (chip) 9.98 / 6.74 / 8.65; --muted on --surface 4.96 / 6.27 / 5.00; --warning on --surface 5.83 / 9.96 / 6.02; --success on --surface 6.30 / 9.42 / 5.46; --error on --surface 6.43 / 9.38 / 5.57. The bar and the progress fill are decorative next to their text, so WCAG 1.4.11 does not apply to them.
- Reduced motion: the spinner, the skeletons and the indeterminate bar are static, and the --selection fade on arrival in S-02 is replaced by a static highlight.

### Plan de maquetas (TASK-037)

These rules are for the later Code stage. Both files follow every rule in Mockup conventions, with the shared CSS, sprite and JavaScript copied byte for byte at v1. The titles are "Evangeliza · S-11 Buscar (maqueta)" and "Evangeliza · S-12 Descarga de vectores (maqueta)". The tab bar shows Buscar as current. The progress bar and the relevance bar are per-file CSS that uses tokens only.

- Bible data: reuse only rows that are already verbatim in `docs/design/reader.html` and `docs/design/history.html`: `rv_1909` Génesis 1:1-8, Salmos 23:1-6, Juan 3:16 and Mateo 1:1, and `rv_1858` Juan 3:16 and Mateo 1:1-3. No other scripture text appears.
- Example queries: the AC queries "Jesús lloró" (AC-FR038-01) and "El perdón de los enemigos" (US-004) match verses that are not in the allowed rows. So "fue la luz" stands in for the exact case (it also shows that "fue" matches "fué"), and "El Señor es mi pastor" stands in for the meaning case. "El perdón de los enemigos" appears only as an example in the default text. The state captions say this, and they say that the relevance labels are examples and not computed.
- Annotations: buscar.html carries 1 to 12 and vector-download.html carries 1 to 8, as in "AC de las maquetas". The mockup note of each file carries `data-ac="AC-FR027-03"`.
- Handoffs, buscar.html: Enter in the field moves an empty or new query to the matching sample state ("fue la luz" to exact, "Juan 3:16" to reference, any other text to results), and the clear button returns to default. Abrir capítulo on a Génesis 1 row opens reader.html in state default. On a Salmos 23 row it opens reader.html in state resume. On Juan 3:16 and on the pinned row it opens verse-menu.html in state juan-1909, which shows Juan 3:16 in Reina Valera 1909 with its sample Amarillo highlight. On Mateo 1:1 it shows a hint. In reference, a chrome caption explains that the reader opened first. "Ajustes de búsqueda", "Ir a Leer" and Reintentar show hints, or open reader.html for Ir a Leer. In no-vectors, Descargar opens vector-download.html in state downloading. A chrome link opens picker.html in state na-chapter, for the "Juan 22" case.
- Handoffs, vector-download.html: Descargar goes to downloading, Pausar to paused, Reanudar to downloading, Cancelar to offer, Reintentar to downloading, and the close button in done to buscar.html in state exact. The states are static, with no timer, so the audit can step through them. verifying and done are reached from the state selector.
- Each file has no external resource. The external-request grep of TASK-035 must print nothing, and `#audit=1` must report PASS at 412 and 360 dp.

### Cobertura de AC (TASK-037)

| AC | Archivo y elemento |
| --- | --- |
| AC-FR013-01 | buscar.html, the field, the results state, the note on the maximum, preparing, searching and empty (annotations 1, 8, 9 and 12); the 2-second budget is measured in the app |
| AC-FR014-01 | buscar.html, the results state in airplane mode with no network notice (annotation 7) |
| AC-FR015-01 | buscar.html, the result row and the relevance indicator (annotations 2 and 3) |
| AC-FR015-02 | buscar.html, Abrir capítulo to reader.html or verse-menu.html (annotation 4) |
| AC-FR016-01 | buscar.html, the reference state and the pinned row (annotation 6); "Referencia directa" |
| AC-FR017-01 | buscar.html, the unavailable state (annotation 10) |
| AC-FR038-01 | buscar.html, the exact state with the "coincidencia exacta" chip (annotation 5), using the stand-in query |
| AC-FR045-01 | buscar.html, no-vectors (annotation 11); vector-download.html, offer to done (annotations 1 to 4 and 8) |
| AC-FR045-02 | vector-download.html, the check-failed state (annotation 7) |
| AC-FR046-01 | vector-download.html, interrupted, failed and offer-offline, with the exact match still shown (annotations 5 and 6) |
| AC-FR027-03 | the note of each file and the approval in TASK-042 |

### Defaults to confirm at the TASK-042 review (TASK-037)

The user has not answered these questions. On 2026-12-16 the recommended option of each was applied, and each is "default, approved at the TASK-042 review".

- W-1 (reference on submit): S-02 opens at once at the verse, and S-11 keeps the pinned row and the related results for the return. The alternative is to stay in S-11 with only the pinned row, which does not meet "Juan 3:16 opens" literally.
- W-2 (meaning results for a reference): the related passages of the referenced verses, with those verses left out. The alternative is to embed the typed reference text.
- W-3 (reference form): full book names from the version's book table, with accents and capitals ignored; chapter, verse and range. A book name alone is searched as words. Abbreviations go to the search Work Item.
- W-4 (duplicates): a verse is shown once, in "Coincidencias exactas", with its relevance label.
- W-5 (exact section): at most 5 rows in canonical order, then "Ver las N coincidencias exactas". The maximum setting counts only meaning results.
- W-6 (emphasis): the matched words are bold in exact rows only.
- W-7 (relevance): three labels with a fixed bar fill of 3/3, 2/3 and 1/3, and a floor below which a verse is not shown. The thresholds are set on the test query set (RSK-005). The alternative is to show only the rank.
- W-8 (row tap): only Abrir capítulo is interactive; the verse text is not.
- W-9 (verse text in results): not clamped.
- W-10 (unavailable): exact matches still show under the banner. The alternative is to hide all results.
- W-11 (preparing): exact matches show at once, and the meaning results run when the model is ready.
- W-12 (network): no Wi-Fi-only rule. On mobile data the card warns, and the button reads "Descargar con datos móviles". Offline disables the button. The alternatives are Wi-Fi only with an override in Ajustes > Buscar, or no network notice.
- W-13 (Wi-Fi lost): the download pauses and offers "Reanudar con datos móviles".
- W-14 (cancel): no dialog; the partial file is deleted. Pausar keeps it.
- W-15 (lifetime): the download continues while the app runs, and a closed app shows interrupted on the next opening. A download that continues after the app closes would need a background mechanism, possibly a new dependency, which needs the user's approval in its Work Item.
- W-16 (check failed): the file is deleted, semantic search stays off, and Reintentar starts from zero.
- W-17 (sizes): shown from the remote metadata. The mockup shows "unos 12 MB" and "unos 3 MB".
- W-18 (done): the card stays until the next query or until it is closed, and a query on screen runs again.
- W-19 (source): the card does not name the hosting repository. S-18 or S-23 may name it.
- W-20 (focus): the field takes focus with the keyboard open only when the tab opens with no query.
- W-21 (related search): the selected verses are left out of their own results.

### Points for the user (TASK-037)

These are recorded for the user and are not edited here. SPEC.md and PRODUCT.md stay unchanged.

- Wi-Fi: no requirement or ADR limits the vector download to Wi-Fi. W-12 is a proposal, and the user decides between it, Wi-Fi only, or no notice.
- Relevance thresholds: the three labels need thresholds calibrated on the approved test query set (RSK-005, AC-FR013-02). Until then the mockup labels are examples only.
- Example queries: the verses for "Jesús lloró" and "El perdón de los enemigos" are not in the mockup data, so stand-ins are used. The mockups show the layout and say nothing about search quality.
- FR-017 and exact search: W-10 shows exact matches under "La búsqueda no está disponible". The user decides whether that message should hide every result instead.
- FR-045 trigger: FR-045 says the offer comes when the Reader selects a version. The design shows it as the S-18 status line (Q6) and the S-12 card, not as a prompt at the moment of selection. The user confirms that this meets FR-045.
- Network state: telling Wi-Fi from mobile data needs the Android normal permission ACCESS_NETWORK_STATE (no runtime prompt) in the later Work Item. It is not a dependency, but it is a manifest change for that Work Item.
- AC-FR045-02 speaks of loading an index. The design applies the same check right after the download as well.

## Charlar, vista previa de cita y hoja de la respuesta (TASK-038)

> Ampliada en WI-039: ver «Charlar en una sola pantalla (WI-039)» y «Correcciones (WI-039)».

TASK-038 specifies and mocks up S-13 and S-14 (charlar.html), S-15 (citation-preview.html) and S-24 (answer-sheet.html), for AC-FR027-03, AC-FR019-01, AC-FR020-01, AC-FR021-01 and AC-FR021-03, plus two ACs added here that the screens also meet: AC-FR021-02 (timeout) and AC-FR025-02 (no key in any message). The shared rules are in Mockup conventions above. All Bible text is Reina Valera 1909, copied verbatim from `bible/rv_1909.csv` (Efesios 2:8-10 and Santiago 2:17; see "Plan de maquetas (TASK-038)"). The text of Reina Valera Gómez 2004 never appears. The choices made here without a user answer are listed under "Defaults to confirm at the TASK-042 review (TASK-038)" as C-1 to C-20. This section adds no dependency, changes no ADR, changes no data or schema and changes no CI, hook or secret. It adds no icon to the shared sprite, which stays at v1.

### S-13: charlar.html

Purpose and entry: the Charlar tab root, Screen inventory row S-13. It opens from the Charlar tab, from Preguntar a la IA in S-08 (screen decision Q1b: a new chat with the reference in the field, not sent) and from S-16 (the saved chats drawer, TASK-039).

- Top bar: a menu icon button (i-menu, label "Abrir chats guardados") that opens the S-16 drawer (TASK-039), and the title block: "Charlar" in --type-title and under it "Reina Valera 1909" in --type-label --muted. The title block is not interactive.
- Message layout (group F): the question of the Reader is a bubble on the end side, at most 85 % of the width, on --surface with a 1 dp --line border and --radius-lg (the corner next to the Reader is --radius-xs). The answer uses the whole width, with no bubble. The chat scrolls inside the screen (role log, name "Conversación"), and long words wrap.
- Input: a multi-line field above the tab bar (.compose): a textarea of 48 dp minimum height that grows up to 5 lines, with the label "Pregunta" and the placeholder "Escribe tu pregunta sobre la Biblia" (aprobada), and a Send icon button (i-send, label "Enviar pregunta") in --accent. Send, or Enter without Shift, sends a non-empty text. An empty or blank text does nothing.
- Empty chat: the shared .empty block with i-chat, the title "Pregunta sobre la Biblia" (aprobada) and the body "La IA responde con versículos de Reina Valera 1909 que la app comprueba. Las citas comprobadas llevan la marca «Verificada»." (aprobada).
- From a verse (Q1b): the empty chat with the reference in the field, "Juan 3:16 " in the mockup, and nothing sent.
- Sending (C-16): the question stays in its bubble, and one status line, the shared .spinner with "Buscando versículos y esperando la respuesta…" (aprobada), is read in a polite live region. The Send button is disabled. There is no Cancelar. The wait is at most 60 seconds (FR-021). After that the timeout state is shown. The 60 s appears only in the mockup note, never in the copy of the app.
- Back: at the tab root, back follows screen decision Q11 and goes to Leer. The chat is kept when the Reader leaves the tab and comes back.

### Estructura de la respuesta

An answer is a block of the full width, from top to bottom:

- Label (C-17): i-sparkle at 18 dp and "Análisis bíblico" (SPEC, group F) in --type-label --muted.
- Explanation: paragraphs in normal text (--type-body). The explanation is the model's own words and is never styled as scripture (FR-022).
- Quote: a verse the app verified is an indented block (blockquote) with a 2 dp --line rule on the start side, in the reading face at --type-read-quote (17 sp, C-13), with the verse number as sup.v. TalkBack reads "Cita, Efesios 2:8." and then "Versículo 8." before the text.
- Citation chips (C-8): the chips of a paragraph or quote are a row (.cites) directly under the block that holds their tags. A chip is a 48 dp pill with the reference and "Verificada" with i-check in --success. It is a button named "Efesios 2:8, Verificada. Ver vista previa". Chips are never inline in the sentence, which keeps the 48 dp target and the 200 % layout.
- Consecutive tags (C-9): two verified tags in a row in one paragraph merge into one range chip, "Efesios 2:9-10". The preview then shows both verses.
- Interpretación (FR-022, group F): a heading (h3) "Interpretación" followed by the part of the answer that is the model's reading and not the text itself. In the sample, it is a paragraph that opens with "Muchos lectores entienden que…".
- Tradiciones (UC-005-ALT1, C-5): when traditions disagree, a note with i-info, the title "Tradiciones" and the model's own text; the sentence in the mockup is sample text (WI-031). The note is a plain card on --surface with a --line border.
- Footer: an icon button (i-more, label "Acciones de la respuesta") at the end of every answer that opens S-24 (C-14).

The sample answer in the mockups is written for the mockup (datos, respuesta de ejemplo). It is not the output of a model and says nothing about the quality of any model.

### Citas: verificadas, omitidas y sin etiqueta

- Verified (AC-FR019-01, adr-008): the app sends the model a closed set of verses, each with a tag, and the model cites only with those tags. A tag that is in the set is shown as a quote or a chip with "Verificada". A tap on a chip opens S-15.
- Dropped (AC-FR020-01): a tag that is not in the set is removed from the text. It is never a link and never has "Verificada". The answer then ends with a note: i-info and "Se omitieron 2 citas que no pudieron verificarse" (SPEC, group F), with the text button "Detalles". When one citation is dropped, the note reads "Se omitió 1 cita que no pudo verificarse" (aprobada, C-20).
- Details (C-10): "Detalles" expands in place a line that explains the omission without naming the dropped references: "La IA citó 2 versículos que no estaban entre los que la app le envió. Para que no veas citas inventadas, solo se muestran como enlace las citas comprobadas." (aprobada). The button then reads "Ocultar detalles", and its aria-expanded is true.
- Reference without a tag (C-11): adr-008 rejected parsing written references, so a reference the model writes in prose ("Gálatas 2" in the sample) stays plain text, with no chip, link or "Verificada". This meets FR-020 literally and is Point Q9.2 below.
- No dropped citation ever appears in S-24 or in the copied text.

### Fallos, reintento y tiempo agotado

A failure shows a banner (.banner.is-error, role alert) right under the question, with i-error and the title "No se pudo obtener la respuesta" (aprobada, C-3). The question stays in its bubble, and Reintentar sends the same question again (C-16). No message shows the key or any part of it (AC-FR025-02).

| Causa | Estado | Motivo (aprobada) | Acción |
| --- | --- | --- | --- |
| Sin conexión (AC-FR021-01) | offline | Motivo: no hay conexión a internet. | Reintentar |
| Clave rechazada (AC-FR021-03) | auth | Motivo: el proveedor de IA rechazó la clave. | Abrir ajustes de IA; Reintentar |
| Límite de uso (UC-005-EX1) | rate-limit | Motivo: se alcanzó el límite de uso del proveedor de IA. | Reintentar |
| Sin respuesta a tiempo (AC-FR021-02) | timeout | Motivo: el proveedor de IA no respondió a tiempo. | Reintentar |

- Offline also shows the "Modo avión activado" system bar line above the top bar. The body reads "Tu pregunta sigue aquí. Conéctate y vuelve a intentarlo." (aprobada).
- Auth: the body reads "Revisa la clave en Ajustes > IA. Tu pregunta sigue aquí." (aprobada). "Abrir ajustes de IA" (.btn with i-key) opens S-21 (C-2). Back from S-21 returns to this chat with the question (Q11).
- Rate limit: "Espera unos minutos y vuelve a intentarlo. Tu pregunta sigue aquí." (aprobada).
- Timeout: "Tu pregunta sigue aquí. Puedes volver a intentarlo." (aprobada).
- The reason line is a block of its own under the title. The final texts of the reasons are settled with the error handling in TASK-040.

### S-14: aviso al proveedor

Purpose (FR-027 via the inventory, Q9, C-4): before the first question, the Reader is told that the question and the verses the app finds are sent to the AI provider. Entry: the first time the Charlar tab opens.

- A shared .card between the chat and the input: i-info in --accent, the title "Antes de preguntar" (aprobada) and the body "Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA elegido en Ajustes > IA. Este aviso también está en Ajustes > IA." (aprobada). The action is "Entendido" (.btn).
- It is shown once (C-12): Entendido closes it, and sending the first question closes it too, so the Reader is never blocked. The card does not name a provider (C-18), because SPEC.md and the ADRs name no default provider; TASK-039 shows which is preselected.

### S-15: citation-preview.html

Purpose and entry (Q10): the preview of a verified citation. It opens from a chip in S-13 and is a sheet over the conversation.

- Sheet: a bottom sheet with a grab handle, role dialog and aria-modal true, over a scrim. The conversation behind it is inert. A tap on the scrim, the close button (i-close, label "Cerrar vista previa") or back returns to the conversation.
- Head: the reference as h3 ("Efesios 2:8"), under it "Reina Valera 1909" and "Verificada" with i-check in --success.
- Text: the verse in the reading face at --type-read-body, so it follows the Tamaño control (C-13), with the verse number as sup.v.
- Range: for the merged chip, the head reads "Efesios 2:9-10" and the sheet shows both verses.
- Abrir capítulo: a full-width .btn with i-book. It opens S-02 at that chapter and verse in the active version, and highlights the verse for a moment when that is the version of the answer (WI-031), as Abrir capítulo does in S-11. Back returns to the conversation (Q11).

### S-24: answer-sheet.html

Purpose and entry (Q10, C-14): the sheet for one answer. It opens from the "Acciones de la respuesta" button at the end of an answer.

- Sheet: a bottom sheet with the head "Respuesta" (aprobada) and the caption "Análisis bíblico · Reina Valera 1909". The body shows the question ("Pregunta: …") and the answer with its quotes and verified chips, with no dropped citation, no footer and no "Gálatas 2" mention. The chips here are plain labels and not buttons.
- Actions: two .btn-outline buttons in a row that wraps: Copiar (i-copy) and Compartir (i-share). Compartir closes the sheet (WI-031).
- Copiar puts the text of "Formato de Copiar la respuesta" on the clipboard. The "Respuesta copiada" snackbar is shown only on API 26 to 32, as in V-7 (C-19).
- Compartir opens the Android share menu with the same text.

#### Formato de Copiar la respuesta

Blocks are separated by a blank line (C-15), in this order:

1. The question.
2. The first paragraph.
3. Each verified quote, the verse text, then a new line with its reference and version: "Efesios 2:8 (RV 1909)".
4. A paragraph whose chip is a range ends with the reference in parentheses: " (Efesios 2:9-10, RV 1909)". A paragraph with a single chip ends the same way.
5. "Interpretación", a new line and its paragraph.
6. "Tradiciones: " followed by the note.
7. "Análisis bíblico · Evangeliza".

Dropped citations are never in the copy. The mockup writes this text in a box that stands for the clipboard and writes nothing to the system.

### Estados de charlar.html

| id | Qué muestra | AC |
| --- | --- | --- |
| notice | an empty chat and the S-14 card "Antes de preguntar" | AC-FR027-01 |
| empty | an empty chat after the notice | AC-FR027-03 |
| from-verse | an empty chat with "Juan 3:16 " in the field | AC-FR027-03 |
| sending | the question, the status line "Buscando versículos y esperando la respuesta…", Send disabled | AC-FR021-02 |
| answer | the question and the answer with three chips, Interpretación, Tradiciones and the footer | AC-FR019-01, AC-FR027-03 |
| dropped | the answer, the mention "Gálatas 2" as plain text and the note "Se omitieron 2 citas que no pudieron verificarse" | AC-FR020-01 |
| dropped-details | the same, with the details open | AC-FR020-01 |
| offline | the "Modo avión activado" line and the banner with its reason | AC-FR021-01 |
| auth | the banner with "Abrir ajustes de IA" and Reintentar | AC-FR021-03, AC-FR025-02 |
| rate-limit | the banner with the usage-limit reason | AC-FR021-01 |
| timeout | the banner with the timeout reason | AC-FR021-02 |

### Estados de citation-preview.html

| id | Qué muestra | AC |
| --- | --- | --- |
| chip | the S-13 answer with its chips, nothing open | AC-FR019-01 |
| default | the sheet for Efesios 2:8 over the conversation | AC-FR019-01 |
| range | the sheet for Efesios 2:9-10 with both verses | AC-FR019-01 |

### Estados de answer-sheet.html

| id | Qué muestra | AC |
| --- | --- | --- |
| default | the sheet with the answer, its verified chips and the three actions | AC-FR019-01, AC-FR027-03 |
| copied | the clipboard box with the C-15 text and the snackbar "Respuesta copiada" | AC-FR027-03 |
| saved | the snackbar "Respuesta guardada" | AC-FR027-03 |

### Textos (TASK-038)

| Elemento | Texto | Estado |
| --- | --- | --- |
| Marca de cita | Verificada | SPEC (group F, AC-FR019-01, verbatim) |
| Etiqueta de la respuesta | Análisis bíblico | SPEC (group F, verbatim) |
| Encabezado | Interpretación | SPEC (group F, FR-022, verbatim) |
| Citas omitidas | Se omitieron 2 citas que no pudieron verificarse | SPEC (group F, verbatim) |
| Citas omitidas, uno | Se omitió 1 cita que no pudo verificarse | (aprobada, C-20) |
| Detalles | Detalles; Ocultar detalles; La IA citó 2 versículos que no estaban entre los que la app le envió. Para que no veas citas inventadas, solo se muestran como enlace las citas comprobadas. | (aprobada) |
| Tradiciones | Tradiciones; Las tradiciones cristianas no coinciden en cómo se relacionan la fe y las obras en la justificación. Esta respuesta no presenta ninguna de esas posturas como enseñanza universal de la Biblia. | (aprobada) |
| Título y entrada | Charlar; Reina Valera 1909; Abrir chats guardados; Pregunta; Escribe tu pregunta sobre la Biblia; Enviar pregunta | (aprobada; the title from the tab) |
| Chat vacío | Pregunta sobre la Biblia; La IA responde con versículos de Reina Valera 1909 que la app comprueba. Las citas comprobadas llevan la marca «Verificada». | (aprobada) |
| Enviando | Buscando versículos y esperando la respuesta… | (aprobada) |
| Aviso S-14 | Antes de preguntar; the body of the notice; Entendido | (aprobada) |
| Fallos | No se pudo obtener la respuesta; the four reasons in "Fallos, reintento y tiempo agotado"; the four bodies; Reintentar; Abrir ajustes de IA | (aprobada) |
| Anuncio | Respuesta lista | (aprobada) |
| Vista previa | Efesios 2:8; Efesios 2:9-10; Cerrar vista previa; Abrir capítulo | (aprobada; Abrir capítulo as in S-11, Q10) |
| Hoja | Respuesta; Análisis bíblico · Reina Valera 1909; Pregunta: …; Cerrar; Copiar; Compartir; Guardar | (aprobada) |
| Avisos de la hoja | Respuesta copiada; Respuesta guardada | (aprobada; C-19, C-6) |
| Acciones | Acciones de la respuesta | (aprobada) |
| Respuesta de ejemplo | the question, the five paragraphs, the quotes and the references of the sample | datos (respuesta de ejemplo) |
| Texto bíblico | Efesios 2:8-10 and Santiago 2:17 (1909), from `bible/rv_1909.csv` | datos |

### AC de las maquetas (TASK-038)

charlar.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR019-01 | La pregunta del Lector va en burbuja; la respuesta ocupa todo el ancho (grupo F). |
| 2 | AC-FR019-01 | Chip de cita con «Verificada»: solo en citas que la app comprobó entre los versículos enviados; al tocarlo se abre la vista previa con Abrir capítulo (S-15). |
| 3 | AC-FR027-03 | Cita textual: bloque sangrado en letra de lectura con su referencia; la explicación va en texto normal (FR-022, UC-005 paso 6). |
| 4 | AC-FR027-03 | «Interpretación»: encabezado propio para lo que es interpretación (FR-022). |
| 5 | AC-FR027-03 | Desacuerdo entre tradiciones (UC-005-ALT1): nota «Tradiciones» (aprobada). |
| 6 | AC-FR020-01 | Las citas no verificadas no se muestran como enlace; nota «Se omitieron N citas que no pudieron verificarse» con Detalles. |
| 7 | AC-FR020-01 | Una referencia escrita sin etiqueta queda como texto normal, sin chip ni «Verificada» (C-11). |
| 8 | AC-FR021-01 | Sin conexión: el motivo en español; la pregunta se queda para Reintentar. |
| 9 | AC-FR021-02 | Tiempo agotado: el motivo en español y Reintentar. |
| 10 | AC-FR021-03 | Error de autenticación: «Abrir ajustes de IA» lleva a Ajustes > IA (S-21). |
| 11 | AC-FR025-02 | Ni el chat ni ningún mensaje muestran la clave, ni parte de ella. |
| 12 | AC-FR021-01 | Límite de uso: el motivo y Reintentar. |
| 13 | AC-FR027-01 | Aviso único antes de la primera pregunta: la pregunta y los versículos se envían al proveedor (S-14, Q9). |
| 14 | AC-FR021-02 | Enviando: la espera dura como máximo 60 s; después sale el estado de tiempo agotado. |
| 15 | AC-FR027-03 | Acciones de la respuesta: abre la hoja con Copiar, Compartir y Guardar (S-24, Q10). |

citation-preview.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR019-01 | Tocar un chip «Verificada» abre la vista previa. |
| 2 | AC-FR019-01 | Vista previa: el versículo verificado con su referencia y su versión. |
| 3 | AC-FR019-01 | Abrir capítulo abre el lector en ese capítulo y versículo (S-02). |
| 4 | AC-FR019-01 | Versículos seguidos en una sola vista previa. |

answer-sheet.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR019-01 | La hoja muestra la respuesta solo con sus citas verificadas; las omitidas no aparecen. |
| 2 | AC-FR027-03 | Copiar, Compartir y Guardar (grupo F, Q10). |
| 3 | AC-FR027-03 | Texto copiado: la respuesta y las citas con referencia y versión (C-15). |
| 4 | AC-FR027-03 | Guardar: aviso «Respuesta guardada»; el almacenamiento se decide en TASK-039 (C-6). |

### Accesibilidad (TASK-038)

- TalkBack, the chat: the list of messages is a log named "Conversación". "Respuesta lista" (aprobada) is announced in a polite live region when an answer arrives. The "Buscando versículos y esperando la respuesta…" line is announced as a status.
- Banners are role alert, so a failure is announced with its reason.
- Chips are named "Efesios 2:8, Verificada. Ver vista previa" (aprobada). A quote reads "Cita, Efesios 2:8." and then "Versículo 8." before the text. The verse number is aria-hidden. "Interpretación" is a heading (h3).
- Touch targets: the menu, the field, Send, every chip, the footer button, Detalles, every banner and card button, and the three sheet actions are at least 48x48 dp. The chips are in rows and not inline in the sentence (C-8).
- Font scale 200 %: the chips, the banner actions and the sheet actions wrap, the bubble stays at most 85 % of the width, and the field grows up to 5 lines. A chip that is wider than the screen wraps its "Verificada" under the reference.
- No color-only signal: "Verificada" is an icon and a word, and the errors are i-error and words.
- Contrast: every pair is in the Contrast table: --success on --surface 6.30 / 9.42 / 5.46 ("Verificada"); --accent on --surface (the chip reference); --muted on --surface and on --bg (captions and the label); --error on --surface (the banner icon); --ink on --surface (the bubble and the quotes).
- Reduced motion: the spinner is static.

### Plan de maquetas (TASK-038)

These rules are for the later Code stage, and the three files follow every rule in Mockup conventions, with the shared CSS, sprite and JavaScript copied byte for byte at v1. The titles are "Evangeliza · S-13 Charlar (maqueta)", "Evangeliza · S-15 Vista previa de cita (maqueta)" and "Evangeliza · S-24 Hoja de la respuesta (maqueta)". The tab bar shows Charlar as current. The per-file CSS uses tokens only, with no hex and no rgba.

- Bible data: only verbatim rows of `bible/rv_1909.csv`: Efesios 2:8, 2:9 and 2:10, and Santiago 2:17. Romanos 3:28 is only a chip, and its text is never shown. Verse text is written only by `verseText` from the BIBLE array and never in the markup. charlar.html and answer-sheet.html carry Efesios 2:8 and Santiago 2:17. citation-preview.html carries all four verses.
- Data rows: the answer is one builder in each file (label, paragraphs, quotes, chip rows, Interpretación, Tradiciones, footer), so the three files show the same answer.
- Annotations: charlar.html carries 1 to 15, citation-preview.html carries 1 to 4 and answer-sheet.html carries 1 to 4, as in "AC de las maquetas". The mockup note of each file carries `data-ac="AC-FR027-03"`.
- Handoffs, charlar.html: Send or Enter on a non-empty field goes to sending; Entendido goes to empty; Reintentar goes to sending; the Efesios 2:8 chip opens citation-preview.html in state default and the Efesios 2:9-10 chip opens it in state range; the other chips and "Abrir ajustes de IA" and the menu show hints; the footer button opens answer-sheet.html in state default; Detalles toggles dropped-details; Back opens reader.html.
- Handoffs, citation-preview.html: in chip, the two chips go to default and range; the scrim, the close button and Back return to chip; Back in chip opens charlar.html in state answer; Abrir capítulo shows a hint.
- Handoffs, answer-sheet.html: Copiar goes to copied; Compartir shows a hint; Guardar shows the snackbar; the scrim, the close button and Back open charlar.html in state answer.
- No timers: the states are static, so the audit can step through them. sending to timeout is reached from the state selector.
- Each file has no external resource. The external-request grep of TASK-035 must print nothing, and `#audit=1` must report PASS at 412 and 360 dp.

### Cobertura de AC (TASK-038)

| AC | Archivo y elemento |
| --- | --- |
| AC-FR019-01 | charlar.html, the bubble and the chip (annotations 1 and 2); citation-preview.html (annotations 1 to 4); answer-sheet.html (annotation 1) |
| AC-FR020-01 | charlar.html, the dropped note and the unlinked mention (annotations 6 and 7) |
| AC-FR021-01 | charlar.html, the offline and rate-limit banners (annotations 8 and 12) |
| AC-FR021-02 | charlar.html, the timeout banner and the sending line (annotations 9 and 14) |
| AC-FR021-03 | charlar.html, the auth banner (annotation 10) |
| AC-FR025-02 | charlar.html, the reason line of the auth banner (annotation 11) |
| AC-FR027-01 | charlar.html, the S-14 card (annotation 13) |
| AC-FR027-03 | the note of each file, the FR-022 elements (charlar.html annotations 3, 4, 5 and 15) and answer-sheet.html annotations 2 to 4, with the approval in TASK-042 |

Not annotated, with the reason: AC-FR020-02 (it is the hermetic test set of the later Work Item), AC-FR022-01 (it is about the content of the request, WI-029), AC-FR034-02 (the S-16 list, TASK-039) and AC-FR034-01 (TASK-039). AC-FR034-01 is not annotated in S-24 either.

### Defaults to confirm at the TASK-042 review (TASK-038)

The user has not answered these questions. On 2026-12-16 the recommended option of each was applied, and each is "default, approved at the TASK-042 review".

- C-1 (extra ACs): AC-FR021-02 and AC-FR025-02 are annotated, and AC-FR020-02 and AC-FR034-02 are not.
- C-2 ("Abrir ajustes de IA"): a hint to settings-ai.html (S-21).
- C-3 (failure copy): all of it is (aprobada), uses "tú" and has four failure states.
- C-4 (provider notice): S-14 is the notice.
- C-5 (Tradiciones): the note shown when traditions disagree.
- C-6 (Guardar): it shows only the snackbar in the mockup.
- C-7 (Charlar tab): no change of reachability.
- C-8 (chips): grouped in a row under the paragraph or quote that holds their tags, for 48 dp and for 200 %.
- C-9 (consecutive tags): verified tags that follow in one paragraph merge into one range chip.
- C-10 (details): the text explains the omission and does not name the dropped references.
- C-11 (reference without a tag): it stays plain text.
- C-12 (S-14 and sending): sending is allowed while S-14 is shown, and the first send also closes it.
- C-13 (preview text): it uses --type-read-body and follows Tamaño; the S-13 quote stays at --type-read-quote, 17 sp.
- C-14 (S-24): it opens from an i-more button at the end of each answer.
- C-15 (copy): the format in "Formato de Copiar la respuesta".
- C-16 (sending): one status line and no Cancelar.
- C-17 (label): "Análisis bíblico" above each answer.
- C-18 (S-14): it does not name the provider ("el proveedor de IA elegido en Ajustes > IA").
- C-19 (copy snackbar): "Respuesta copiada" only on API 26 to 32, as in V-7.
- C-20 (dropped note): the singular form "Se omitió 1 cita que no pudo verificarse".

### Points for the user (TASK-038)

These are recorded for the user and are not edited here. SPEC.md and PRODUCT.md stay unchanged.

- Q9.1 (Guardar with "Guardar historial" off): AC-FR034-01 says a finished conversation is not stored when saving is off, and Q10 says Guardar saves the answer as a note attached to the chat. Options: (A) Guardar disabled, with "Activa Guardar historial para guardar respuestas" (aprobada); (B) Guardar stores only that answer as a standalone note; (C) Guardar hidden while saving is off. The mockup shows saving on. This is decided in TASK-039 or TASK-042.
- Q9.2 (references written without a tag): adr-008 rejected parsing written references. Options: (A) keep them as plain text with no chip, link or "Verificada" (the mockup default, C-11, which meets FR-020 literally); (B) instruct the model never to write references outside tags (a prompt rule for WI-029, with A as the fallback); (C) detect and remove references in prose, which needs the parsing that adr-008 rejected and so an ADR change.
- FR-022 has no visual AC, so its elements carry AC-FR027-03, and the inventory maps S-14 to AC-FR027-01.
- SPEC.md and the ADRs name no default provider. TASK-039 shows which one is preselected.
- The sample answer is illustrative and says nothing about model quality.
## Primer arranque, chats guardados y Ajustes (TASK-039)

TASK-039 specifies and mocks up S-01 (first-run.html), S-16 (saved-chats.html), S-18 (settings-versions.html), S-19 (settings-reading.html), S-21 (settings-ai.html) and S-22 (settings-privacy.html) for AC-FR027-03, AC-FR002-01, AC-FR006-01, AC-FR007-01, AC-FR008-01, AC-FR009-01, AC-FR023-01, AC-FR024-01, AC-FR034-01 and AC-FR035-01. Where an element shows them, it also covers AC-FR004-01, AC-FR004-02, AC-FR007-02, AC-FR021-03, AC-FR024-02, AC-FR025-02, AC-FR026-01, AC-FR034-02, AC-FR035-02, AC-FR035-03 and AC-FR045-01. The shared rules are in Mockup conventions above. The only Bible text is Reina Valera 1909 Génesis 1:1-2 in the S-19 preview, copied from `docs/design/reader.html`. The choices made here without a user answer are listed under "Defaults to confirm at the TASK-042 review (TASK-039)" as X-1 to X-28. This section adds no dependency, changes no ADR and changes no CI, hook or secret. It adds no icon to the shared sprite, which stays at v1. Two items are data shapes for later Work Items and need the user's confirmation before those Work Items use them: X-15 (one key per provider, WI-028) and X-22 (the scope of Borrar todo).

S-17 (settings.html), S-20 (settings-search.html), S-23 (settings-about.html) and S-24 (answer-sheet.html) are not built in this task. In these mockups a tap toward them shows a hint ("En la app: …"). See "Points for the user (TASK-039)".

### Controles comunes de Ajustes (TASK-039)

The shared CSS has no switch, radio list, text field or progress bar. Each file that needs one declares it in its per-file style block, using tokens only. The six files use the same markup so that a later shared v2 can absorb it.

- Sub-screen top bar: i-back (40 dp visual in a 48 dp target, label "Volver a Ajustes") and the title in --type-title. No action on the right. The tab bar stays visible with Ajustes current (screen decision Q5). In the mockup, back shows the hint that S-17 opens (settings.html is not built).
- Section header: the shared .list-h, which is a heading for TalkBack.
- Switch row: one `button role="switch" aria-checked` that spans the whole row (at least 56 dp). It holds the label in --type-body, an optional subtitle in --type-caption --muted, and the switch visual at the end. Track 52x32 dp with --radius-full. When on, the track is filled with --accent and the 24 dp thumb is --on-accent, at the end, with i-check at 16 dp in --accent. When off, the track is --surface with a 2 dp --muted border, and the 16 dp thumb is --muted, at the start. The thumb position and the check carry the state, so color is not the only signal. It moves over --motion-fast, and instantly with reduced motion.
- Radio list: a `role="radiogroup"` labelled by its .list-h. Each row is `role="radio" aria-checked`, at least 56 dp tall. The 20 dp circle has a 2 dp --muted ring. When checked, the ring turns --accent, a 10 dp --accent dot appears, and the label weight is 600.
- Text field: the visible label above it in --type-caption --muted, then a 56 dp box on --surface with a 1 dp --muted border and --radius-md. The focus ring is 2 dp --accent. Trailing buttons are 48 dp targets.
- Progress bar: 4 dp tall, full width, --line track, --accent fill, --radius-full. It is the same as the S-12 bar.
- Dialogs use the shared .dialog, .dialog-actions, .btn-text and .btn-danger. Focus starts on Cancelar in destructive dialogs. Back and a tap outside mean Cancelar. At 200 % the buttons stack, with the main button on top.
- Snackbars with an icon and an action are built per file, as in verse-menu.html write-error: i-error, the text and a .btn-text action. They are polite live regions. An error snackbar stays 10 s, and stays until dismissed while TalkBack is on.

### S-01: first-run.html

Purpose and entry: the first import, Screen inventory row S-01. It is shown on the first launch when no version is in the database (First-run flow, steps 1 to 2). It is full screen, with no top bar and no tab bar (`data-tabbar="off"`). There is no in-app back. System back leaves the app, and the import continues while the process lives (X-3).

- Layout: one centered column on --bg, with --space-2xl padding.
- App mark (group L): a 72 dp square, --radius-lg, filled --accent, with the "E" in --font-black at 48 sp in --on-accent. It is aria-hidden. The final art is approved in TASK-042.
- Under it: the name "Evangeliza" in --type-title-lg; the title "Preparando tu Biblia" in --type-subtitle; and a body in --type-body --muted: "Solo ocurre la primera vez y no necesita internet." There is no verse text (group H).
- Steps (group H): an ordered list of two rows, each at least 48 dp, with an icon and a label in --type-body: "Copiando el texto" and "Preparando el índice". A done step shows i-check in --success, the current step the shared .spinner (static with reduced motion), and a pending step a 20 dp --muted ring. The current step has weight 600 and `aria-current="step"`.
- Progress: the bar, then a line in --type-caption --muted: "Paso 1 de 2 · 35 %". The estimate is the percent. No time is shown, because no import time is measured (X-1).
- Error: the steps and bar are replaced by the shared .banner.is-error: i-error, the title "No se pudo preparar tu Biblia", a reason line (see Motivos de S-01), the line "No quedó nada a medias.", and the action "Reintentar" (.btn, i-retry), which starts again from zero. The importer is transactional, so no partial version exists (PLAN.md:280).
- Done: the steps all show i-check, the bar is full, and the title reads "Tu Biblia está lista". After about 800 ms the reader opens at Génesis 1 in the default version, Reina Valera Gómez 2004 (adr.md:174), with S-03 (X-2). This step uses no network: the reader reads the chapter from the local database (AC-FR002-01). In the mockup, a chrome link "Abrir el lector (reader.html, estado first-run)" stands in for the timer. The caption says the mockup reader shows Reina Valera 1909, because Gómez 2004 text never appears in a mockup.

Motivos de S-01:

| Causa | Motivo (aprobada) | Acción |
| --- | --- | --- |
| Sin espacio | Motivo: no hay espacio suficiente en el dispositivo. | Reintentar |
| Datos de la app dañados | Motivo: los datos de la Biblia de la app están dañados. Reinstala la app. | Reintentar |

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| copying | step 1 current; "Paso 1 de 2 · 35 %"; chrome caption "Modo avión" | AC-FR002-01 |
| indexing | step 1 done, step 2 current; "Paso 2 de 2 · 80 %" | AC-FR002-01 |
| error | the error banner with "Motivo: no hay espacio suficiente en el dispositivo." and Reintentar | AC-FR027-01 |
| done | both steps done; "Tu Biblia está lista"; chrome link to reader.html first-run; caption: offline, read from the local database | AC-FR002-01 |

### S-16: saved-chats.html

Purpose and entry: the Charlar drawer, Screen inventory row S-16 (group B). It opens from the top-left menu icon of S-13. It closes with the scrim, the close button or Atrás, and an open dialog closes first.

- Background: a static, inert copy of the Charlar top bar (i-menu and the title "Charlar") over an empty --bg area, with the tab bar showing Charlar current, all behind the shared .scrim. Elements of S-13 (bubbles, chips, notes) are not drawn here. Opening a chat goes to charlar.html (TASK-038), which is shown only as a hint.
- Drawer (shared .drawer): the head with the title "Chats guardados" and i-close ("Cerrar"); then a "Nuevo chat" row (i-plus, 56 dp); then the list.
- List: grouped by Hoy, Ayer and Esta semana (.list-h), newest first. Each row is at least 64 dp. The title in --type-body, weight 600, is the first question, clamped to two lines (X-25), and the time is in .row-meta. The open chat has `aria-current="true"`, the --selection background and weight 700. A trailing i-more button ("Opciones de <título>") opens a popup menu (per-file: --surface, --shadow, --radius-md, 48 dp items) with "Cambiar nombre" (i-edit) and "Borrar" (i-trash in --error, with the text in --error).
- Rename (X-25): the row title becomes a text field with the current title. i-check ("Guardar nombre") saves and i-close ("Cancelar") cancels. A failed save shows the snackbar "No se pudo guardar" (FR-012) and keeps the old title.
- Footer, fixed at the bottom of the drawer above a 1 dp --line border; at 200 % it scrolls with the list:
- the switch row "Guardar historial", with the subtitle "Guarda tus chats en este dispositivo." It is the same setting as in S-22 and is on by default (X-20);
- "Borrar todo" (.btn-text in --error, with i-trash), which is disabled at opacity .45 when there are no chats (X-26).
- Saving off (AC-FR034-01): the chats already saved stay listed (X-21). A --muted note under the switch reads "Los chats nuevos no se guardarán." Turning the switch on or off opens no dialog (group I).
- Delete one (AC-FR035-02): Borrar opens a dialog. Title "¿Borrar este chat?"; body "«<título>» se borrará de este dispositivo. No se puede deshacer."; buttons Cancelar and Borrar (.btn-danger). On success the row disappears and a polite live region says "Chat borrado". No snackbar is shown, because the change is visible (X-23). If it was the open chat, S-13 shows a new, empty chat.
- Borrar todo (AC-FR035-01): a dialog. Title "¿Borrar todos los chats?"; body "Se borrarán 3 chats de este dispositivo. No se puede deshacer." (the number comes from the data); buttons Cancelar and Borrar todo (.btn-danger). Only chats are deleted (X-22). On success the empty block is shown.
- Delete failure (AC-FR035-03): the dialog closes, every row stays, and the snackbar shows i-error, "No se pudo borrar" and Reintentar, which repeats the same deletion (X-24).
- Empty: the shared .empty block with i-chat, "Aún no tienes chats guardados" and "Tus preguntas en Charlar aparecerán aquí.". When saving is off, the body reads "Guardar historial está desactivado." instead.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | three chats (Hoy, Ayer, Esta semana), the first one open; Guardar historial on | AC-FR034-02 |
| menu | the options popup open on the second row | AC-FR035-02 |
| confirm-delete | the delete dialog for the second chat | AC-FR035-02 |
| deleted | two rows remain | AC-FR035-02 |
| confirm-delete-all | the Borrar todo dialog, "Se borrarán 3 chats…" | AC-FR035-01 |
| empty | no chats; Borrar todo disabled | AC-FR035-01 |
| saving-off | the switch off, the note, and the three chats still listed | AC-FR034-01 |
| delete-error | three rows kept; snackbar "No se pudo borrar" with Reintentar | AC-FR035-03 |
| rename (aprobada) | the chosen row (the first one when opened from the state selector) as a field with Guardar nombre and Cancelar | AC-FR034-02 |

- Additions (WI-032, answers 61 to 71 of `docs/design/decisions.md`): a fourth group "Anteriores" holds chats seven days old or more, with the date as "d MMM" ("12 dic."); a chat that cannot be read, or whose Bible version is no longer on the phone, shows the notice "No se pudo abrir el chat" with Reintentar and the drawer stays open; opening another chat or Nuevo chat while an answer is awaited cancels that question and does not save it. In S-13, a chat that cannot be saved shows "No se pudo guardar" with Reintentar. In Ajustes > Privacidad, Borrar todo says "Borra el chat guardado." when there is one chat. Deviation (WI-032, approved by the user on 2026-12-31, answers 61 to 71): the additions above override `screens/saved-chats.html`, `screens/charlar.html` and `screens/settings-privacy.html`, which stay as drawn until the build tasks update them if the user asks. Everywhere else the page applies: with saving off, "Los chats nuevos no se guardarán." is the subtitle of the switch. The group "Esta semana" keeps the rule of the reading history (`ui/history`: 2 to 6 days back); the list-load error is "No se pudieron cargar tus chats" with Reintentar; the sentence "Al crear una prédica, también se envían los mensajes que elijas." is left out of S-22 until WI-050 (answer 52). Answers 86 to 99 (TASK-194, TASK-198): the delete dialog stays open with its buttons off until the deletion ends and cuts the name at about 80 characters; a failed rename keeps the field open with the typed text; a screen reader reads "Se borraron todos los chats" after Borrar todo; the rename button reads "Cancelar el cambio de nombre".

### S-18: settings-versions.html

Purpose and entry: the version list, Screen inventory row S-18. It opens from S-17 (Ajustes > Versiones; PRODUCT.md:90).

- Deviation (WI-018, approved 2026-12-17): the meaning-search status line and "Ver la descarga" are not built yet; they arrive with WI-025/TASK-088. If the list itself cannot be read, a block shows "No se pudieron cargar las versiones", "Inténtalo de nuevo." and a Reintentar button (approved 2026-12-17).

- Body: a .list-h "Versión de la Biblia", then a radio list of three rows in this order: Reina Valera Gómez 2004, Reina Valera 1909 and Reina Valera 1858 (X-5).
- Row (at least 96 dp, the radio on the start side): the name in --type-subtitle; the coverage in --type-caption --muted ("Biblia completa" or "Solo Nuevo Testamento"); the license note in --type-body-sm --ink, never clamped (AC-FR008-01; X-6); and the status line of the meaning search in --type-caption, with i-check in --success for "Búsqueda por significado: lista", or i-download in --muted for "Búsqueda por significado: requiere descarga" (screen decision Q6). The whole row is the radio target. The license text is not a separate control.
- Download button (Q6, X-11): only the active row, when its vectors are missing, shows "Ver la descarga" (.btn-outline, i-download). It opens S-11 with the S-12 card. The download starts only from that card.
- Selecting (X-8): a tap on another version keeps the current one checked and active while the new one loads. After 300 ms the tapped row shows the .spinner in place of its radio and "Cargando…". The other rows are disabled until the load ends.
- Applied (AC-FR006-01): the new version is checked. The snackbar "Ahora lees en <versión>" is shown (X-10). The reader and Charlar use it (WI-039: Buscar is a mode of Charlar), and it persists (AC-FR006-02, which is not visual). The reader shows the same passage in the new version within 2 seconds (US-001 scenario 1; limit decided 2026-12-17). That timing is measured in the app and is not drawn.
- Reina Valera 1858 (AC-FR007-01, X-7): a tap opens a confirmation dialog before the load starts. Title "Solo Nuevo Testamento"; body "Reina Valera 1858 contiene solo el Nuevo Testamento. Los selectores de libros mostrarán solo sus 27 libros." When the reading position is in the Old Testament, a second line is added: "Tu lectura pasará a Mateo 1." (AC-FR007-02). The buttons are Cancelar and "Usar Reina Valera 1858" (.btn, not destructive). Focus starts on the title. Cancelar and back keep the current version. While 1858 is active, its row shows "Solo Nuevo Testamento" in its coverage line.
- Load failure (AC-FR009-01): the previous version stays checked and active, and the tapped row returns to unchecked. The snackbar shows i-error, "No se pudo cargar esta versión" (SPEC, verbatim) and Reintentar, which repeats the load (X-9).

Notas de licencia: the app text is the title-and-license header of each CSV, verbatim (X-6). Approved 2026-12-17 (Q13): the app shows `bible_version.license_note` as imported, in full, with the version name from the catalog above it; the CSV title line is not stored, so it is not shown. The mockup (an approved artifact, not edited) shows marked placeholders taken from PRODUCT.md:26-28 instead of the CSV text: "Dominio público (texto de la licencia, aprobada)" for 1909 and 1858, and "Gratis solo para uso sin fines de lucro; la app debe seguir siendo gratuita (texto de la licencia, aprobada)" for Gómez 2004.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | Reina Valera 1909 active (caption: the reader is on Juan 3); 1909 and Gómez 2004 "lista", 1858 "requiere descarga"; three license notes | AC-FR008-01 |
| loading | Gómez 2004 tapped and showing the spinner with "Cargando…"; 1909 still checked | AC-FR006-01 |
| switched | Gómez 2004 checked; snackbar "Ahora lees en Reina Valera Gómez 2004"; caption: Juan 3 is shown in Gómez 2004 within 2 s (decided 2026-12-17), and the mockup shows no Gómez text | AC-FR006-01 |
| confirm-1858 | the 1858 dialog over default | AC-FR007-01 |
| active-1858 | 1858 checked, "Solo Nuevo Testamento", "requiere descarga" and "Ver la descarga" | AC-FR007-01, AC-FR045-01 |
| load-error | 1909 still checked; snackbar "No se pudo cargar esta versión" with Reintentar | AC-FR009-01 |

### S-19: settings-reading.html

Purpose and entry: theme, font size and line spacing, Screen inventory row S-19. It opens from S-17, and from the "Aa" shortcut in S-02 (Q-2). Back returns to where it came from. Deviation (WI-017, approved 2026-12-17): when S-19 is opened from "Aa", the back button reads "Volver al lector" and returns to S-02 with the chapter as it was.

- Tema: a radio list laid out as three cards in one row (two rows at 200 %). Each card is 48 dp or more, with --radius-lg and a 1 dp --muted border. The card carries its own `data-theme`, so it always shows that theme's --bg with "Aa" in --font-read and --ink. The name sits under it: "Claro", "Oscuro", "Sepia" (X-13). The checked card has a 2 dp --accent border and i-check. A choice applies to the whole app at once (AC-FR004-01).
- Tamaño de letra: a stepper. "A−" and "A+" are .btn-outline at 48 dp, labelled "Reducir la letra" and "Aumentar la letra". Between them, the value "Paso 4 de 7" in --type-body and seven 8 dp dots: the current one filled --accent, the others with a --muted ring. The steps are 14, 16, 18, 19 (default), 22, 26 and 30 sp (AC-FR004-02). The button at each end is disabled.
- Interlineado: a three-option radio row of 48 dp segments: "Ajustado", "Normal" and "Amplio" (Visual system).
- Vista previa: a .card with the reference line "Génesis 1:1-2 · Reina Valera 1909" in --type-caption --muted, then the text in --type-read-body with the decorative initial (group C). In the app it shows the active version. It follows the size and spacing at once.
- Write failure: the control returns to the previous value, and the snackbar shows "No se pudo guardar" (FR-012) with Reintentar.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | the theme, step and spacing from the toolbar; the preview | AC-FR004-01, AC-FR004-02 |
| write-error | the previous value kept; snackbar "No se pudo guardar" with Reintentar | AC-FR027-01 |

### S-21: settings-ai.html

Purpose and entry: provider and key, Screen inventory row S-21. It opens from S-17 (Ajustes > IA), and from the authentication error in S-13 (AC-FR021-03 target). Back returns to where it came from (screen decision Q11); when it opens from Charlar the back button is named "Volver a Charlar" (answer 22).

- Proveedor: a radio list with DeepSeek, OpenAI, Google Gemini and Anthropic Claude (SPEC FR-023, in this order). Each row shows only the name. No URL and no model are shown, and they are not in TalkBack labels either (AC-FR023-01). The default is DeepSeek (PRODUCT.md:1217; X-14). A tap selects and saves at once, with the snackbar "Ahora usas <proveedor>". The preset URL and model are set from the preset table (adr.md:214). On a write failure the previous provider stays and "No se pudo guardar" is shown.
- Estado de la clave (group G): a line under the list, with i-key and the status in --type-body-sm: "Usando la clave incluida", or "Usando tu clave" with i-check in --success. For a provider other than the default with no key of the user's: "Este proveedor necesita tu clave" with i-info (X-16).
- Field "Tu clave de API" (text field, `type=password`, no autocorrect, no suggestions, no autofill). A trailing i-eye or i-eye-off toggle has `aria-pressed`, labelled "Mostrar clave" or "Ocultar clave". It reveals only the text being typed. A saved key is never read back into the field (X-17). When a key is saved, the field is empty with the placeholder "Escribe una clave nueva para reemplazarla". Without one, the placeholder is "Déjalo vacío para usar la clave incluida" only when the included key serves the provider, and "Escribe tu clave de API" otherwise (answer 29).
- Buttons: "Guardar clave" (.btn), enabled when the field has text; on success the snackbar reads "Clave guardada" and the status changes to "Usando tu clave". When a key is saved, or a saved key cannot be read (answer 19), "Quitar mi clave" (.btn-text in --error, i-trash) opens a dialog: title "¿Quitar tu clave?"; body "Se borrará tu clave de este dispositivo y se usará la clave incluida." for DeepSeek, and "Se borrará tu clave de este dispositivo. Este proveedor necesita tu clave." for OpenAI, Gemini and Anthropic (answer 18); Cancelar (focused) and Quitar (.btn-danger). Removing is confirmed by the status line, which TalkBack announces; there is no snackbar (answer 23). There is no online check on save (X-18).
- Caption under the field, in --type-caption --muted: "Tu clave se guarda cifrada en este dispositivo y nunca aparece en los chats ni en los registros." (AC-FR024-02, AC-FR025-02).
- Privacy line (group F), at the bottom: "Al preguntar, se envían tu pregunta y los versículos encontrados a <proveedor>." Its wording is aligned with S-14 in TASK-040.
- Arrival from an authentication error: a .banner.is-error at the top with "El proveedor rechazó la clave" and "Revisa tu clave o vuelve a la clave incluida." for DeepSeek, or "Revisa tu clave." for the other three providers (answer 28). The field takes focus. The banner goes after a key is saved or removed, or the provider changes (answer 25).

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | DeepSeek checked; "Usando la clave incluida"; an empty field | AC-FR023-01, AC-FR024-02 |
| gemini | Google Gemini checked; snackbar "Ahora usas Google Gemini"; no URL or model anywhere; "Este proveedor necesita tu clave" | AC-FR023-01 |
| typing | a masked key in the field; Guardar clave enabled | AC-FR024-01 |
| revealed | the same key shown as "clave-de-ejemplo-1234"; the eye pressed | AC-FR024-01 |
| own-key | "Usando tu clave"; an empty field with the replace placeholder; Quitar mi clave | AC-FR024-01 |
| confirm-remove | the remove dialog over own-key | AC-FR024-01 |
| confirm-remove-other | the remove dialog of a provider without an included key | AC-FR024-01 |
| auth-error | the error banner; the field focused; back named "Volver a Charlar" | AC-FR021-03 |
| auth-error-other | the banner "Revisa tu clave." for OpenAI, Gemini or Anthropic | AC-FR021-03 |
| key-unreadable | "Este proveedor necesita tu clave", an empty field and Quitar mi clave | AC-FR024-01 |
| provider-read-failed | the list with none marked, no status line, the key controls disabled | AC-FR023-01 |

### S-22: settings-privacy.html

Purpose and entry: Screen inventory row S-22 (PRODUCT.md:464). It opens from S-17.

- Tus datos: a .card with i-info and four lines in --type-body-sm (constitution, User Data and Privacy; X-27): "Tus marcadores, resaltados, notas, chats y ajustes se guardan solo en este dispositivo."; "No necesitas una cuenta."; "Al preguntar en Charlar, solo se envían tu pregunta y el texto de los versículos encontrados al proveedor que elegiste."; "Tus búsquedas no salen del dispositivo." (FR-014).
- Chats: .list-h "Chats"; the switch row "Guardar historial" (the same setting as S-16, on by default; X-20), whose subtitle reads "Guarda tus chats en este dispositivo." when on and "Los chats nuevos no se guardarán." when off; and the row "Borrar todo" (i-trash and text in --error) with the subtitle "Borra los 3 chats guardados." It is disabled with "No hay chats guardados" when there are none.
- Borrar todo opens the same dialog as S-16. On success the snackbar reads "Se borraron todos los chats", because the list is not on this screen (X-23). On failure the snackbar "No se pudo borrar" with Reintentar is shown, and the data is kept (AC-FR035-03).

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | the card; Guardar historial on; Borrar todo with 3 chats | AC-FR026-01, AC-FR034-01 |
| saving-off | the switch off, with its subtitle | AC-FR034-01 |
| confirm-delete-all | the dialog | AC-FR035-01 |
| deleted-all | snackbar "Se borraron todos los chats"; Borrar todo disabled | AC-FR035-01 |
| delete-error | snackbar "No se pudo borrar" with Reintentar; "Borra los 3 chats guardados." unchanged | AC-FR035-03 |

### Textos (TASK-039)

| Elemento | Texto | Estado |
| --- | --- | --- |
| Fallo de carga de versión | No se pudo cargar esta versión | SPEC (FR-009, verbatim) |
| Interruptor | Guardar historial | SPEC (FR-034, verbatim) |
| Borrar todo | Borrar todo | SPEC (FR-035, verbatim) |
| Fallo de escritura | No se pudo guardar | SPEC (FR-012, verbatim) |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Versión por defecto | Reina Valera Gómez 2004 | PRODUCT (US-001) |
| Proveedores | DeepSeek, OpenAI, Google Gemini, Anthropic Claude | SPEC (FR-023) |
| Estado de la clave | Usando la clave incluida; Usando tu clave | (aprobada; Decisions group G) |
| Texto bíblico | Génesis 1:1-2 from `docs/design/reader.html` (rv_1909) | datos |
| Títulos de chats | ¿Qué enseña la Biblia sobre la fe y las obras?; El perdón de los enemigos; ¿Qué significa nacer de nuevo? | datos (sample user content; the first two from PRODUCT.md US-005 and US-004) |
| Clave de ejemplo | clave-de-ejemplo-1234 | datos (not a real key) |
| S-01 | Evangeliza; Preparando tu Biblia; Solo ocurre la primera vez y no necesita internet.; Copiando el texto; Preparando el índice; Paso 1 de 2 · 35 %; Tu Biblia está lista | (aprobada) |
| S-01 error | No se pudo preparar tu Biblia; the two reasons in Motivos de S-01; No quedó nada a medias.; Reintentar | (aprobada) |
| S-16 | Chats guardados; Nuevo chat; Hoy; Ayer; Esta semana; Opciones de <título>; Cambiar nombre; Borrar; Guardar nombre; Cancelar; Cerrar | (aprobada) |
| S-16 interruptor y vacío | Guarda tus chats en este dispositivo.; Los chats nuevos no se guardarán.; Aún no tienes chats guardados; Tus preguntas en Charlar aparecerán aquí.; Guardar historial está desactivado. | (aprobada) |
| Diálogos de borrado | ¿Borrar este chat?; «<título>» se borrará de este dispositivo. No se puede deshacer.; ¿Borrar todos los chats?; Se borrarán N chats de este dispositivo. No se puede deshacer.; Cancelar; Borrar | (aprobada) |
| Resultado de borrado | Chat borrado; Se borraron todos los chats; No se pudo borrar; Reintentar | (aprobada) |
| S-18 | Versión de la Biblia; Biblia completa; Solo Nuevo Testamento; Búsqueda por significado: lista; Búsqueda por significado: requiere descarga; Ver la descarga; Cargando…; Ahora lees en <versión> | (aprobada; the "requiere descarga" line from screen decision Q6) |
| Aviso de 1858 | Solo Nuevo Testamento; Reina Valera 1858 contiene solo el Nuevo Testamento. Los selectores de libros mostrarán solo sus 27 libros.; Tu lectura pasará a Mateo 1.; Usar Reina Valera 1858 | (aprobada; the first sentence as in the picker.html note) |
| Notas de licencia | Dominio público (texto de la licencia, aprobada); Gratis solo para uso sin fines de lucro; la app debe seguir siendo gratuita (texto de la licencia, aprobada) | placeholder; the final text is each CSV header, verbatim |
| S-19 | Tema; Claro; Oscuro; Sepia; Tamaño de letra; A−; A+; Reducir la letra; Aumentar la letra; Paso 4 de 7; Interlineado; Ajustado; Normal; Amplio; Vista previa | (aprobada; the spacing labels from the Visual system) |
| S-21 | Proveedor; Ahora usas <proveedor>; Este proveedor necesita tu clave; Tu clave de API; Mostrar clave; Ocultar clave; Déjalo vacío para usar la clave incluida; Escribe tu clave de API; Escribe una clave nueva para reemplazarla; Guardar clave; Clave guardada; Quitar mi clave | (aprobada) |
| S-21 avisos | Tu clave se guarda cifrada en este dispositivo y nunca aparece en los chats ni en los registros.; Al preguntar, se envían tu pregunta y los versículos encontrados a <proveedor>.; ¿Quitar tu clave?; Se borrará tu clave de este dispositivo y se usará la clave incluida.; Quitar; El proveedor rechazó la clave; Revisa tu clave o vuelve a la clave incluida. | (aprobada) |
| S-22 | Privacidad; Tus datos; the four lines of the card; Chats; Borra los 3 chats guardados.; No hay chats guardados | (aprobada) |
| Títulos de subpantalla | Versiones; Lectura; IA; Privacidad; Volver a Ajustes | (aprobada; the section names from Decisions group G) |

### AC de las maquetas (TASK-039)

first-run.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR002-01 | Pasos y progreso estimado de la importación (grupo H); sin texto bíblico. |
| 2 | AC-FR002-01 | La importación no usa internet; el texto queda en la base de datos local. |
| 3 | AC-FR027-01 | Error con motivo y Reintentar; no queda ninguna versión a medias. |
| 4 | AC-FR002-01 | Lista: el lector abre Génesis 1 desde la base de datos local, también sin conexión. |
| 5 | AC-FR027-01 | Sin barra inferior; Atrás sale de la app. |

saved-chats.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR034-02 | Cajón de Charlar con los chats guardados por fecha (grupo B). |
| 2 | AC-FR035-02 | Borrar un chat desde sus opciones, con confirmación; solo se borra ese. |
| 3 | AC-FR035-01 | Borrar todo con confirmación; no queda ningún chat. |
| 4 | AC-FR034-01 | Guardar historial apagado: los chats nuevos no se guardan. |
| 5 | AC-FR035-03 | Fallo al borrar: los datos se conservan y se muestra un error. |
| 6 | AC-FR034-02 | Estado vacío. |
| 7 | AC-FR034-02 | Nuevo chat y Cambiar nombre (grupo B); abrir un chat lleva a Charlar. |

settings-versions.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR008-01 | Cada versión muestra su nota de licencia. |
| 2 | AC-FR006-01 | La versión elegida se aplica al lector, Buscar y Charlar; el pasaje se muestra en menos de 1 segundo. |
| 3 | AC-FR006-01 | Mientras carga, la versión anterior sigue activa. |
| 4 | AC-FR007-01 | Reina Valera 1858: aviso de que contiene solo el Nuevo Testamento, con confirmación. |
| 5 | AC-FR007-01, AC-FR007-02 | Con 1858 activa, los selectores muestran solo el Nuevo Testamento; una lectura del Antiguo pasa a Mateo 1. |
| 6 | AC-FR009-01 | "No se pudo cargar esta versión"; la versión anterior sigue activa. |
| 7 | AC-FR045-01 | Estado de la búsqueda por significado y botón a la tarjeta de descarga (Q6). |

settings-reading.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR004-01 | Tema Claro, Oscuro o Sepia; se aplica al instante. |
| 2 | AC-FR004-02 | Tamaño de letra en 7 pasos de 14 a 30 sp. |
| 3 | AC-FR004-02 | Interlineado Ajustado, Normal o Amplio. |
| 4 | AC-FR004-01, AC-FR004-02 | Vista previa con el texto de la versión activa. |

settings-ai.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR023-01 | Lista de proveedores; al elegir uno, la URL y el modelo se fijan sin mostrarse. |
| 2 | AC-FR024-01 | Campo de clave enmascarado con el ojo (grupo G). |
| 3 | AC-FR024-01 | "Usando la clave incluida" o "Usando tu clave" (grupo G). |
| 4 | AC-FR024-02 | La clave se guarda cifrada; vacío usa la clave incluida. |
| 5 | AC-FR025-02 | La clave nunca aparece en los chats ni en los mensajes. |
| 6 | AC-FR024-01 | Quitar mi clave, con confirmación. |
| 7 | AC-FR021-03 | Llegada desde un error de autenticación. |
| 8 | AC-FR026-01 | Solo la pregunta y los versículos van al proveedor (grupo F). |

settings-privacy.html:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR026-01 | Los datos se quedan en el dispositivo; no hace falta una cuenta. |
| 2 | AC-FR034-01 | Guardar historial. |
| 3 | AC-FR035-01 | Borrar todo con confirmación. |
| 4 | AC-FR035-03 | Fallo al borrar: los datos se conservan. |

### Accesibilidad (TASK-039)

- Switches: `role="switch"` with `aria-checked` on the whole row, and the label and subtitle as its name and description. In Compose: Modifier.toggleable(role = Role.Switch) on the row. TalkBack reads "Guardar historial, activado, interruptor".
- Radios: a radiogroup named by its heading, with each row a radio. In Compose: selectableGroup and selectable(role = Role.RadioButton). The S-18 row label is the name, the coverage, the license note and the search status. The S-21 label is the provider name only.
- Key field: the visible label "Tu clave de API". The eye is a toggle button with `aria-pressed` and a label that changes. Its text is never announced while masked; TalkBack says "N caracteres". The keyboard is a password keyboard with no suggestions, so the IME does not learn the key.
- Live regions (polite): the S-01 step changes, the S-01 percent at 25, 50 and 75 %, the S-01 error and done; the S-18 "Cargando…"; "Chat borrado"; and every snackbar. The S-01 bar is a progressbar named "Progreso de la preparación". In the done state, focus moves to the reader.
- Focus: a dialog moves focus to its title (S-18) or to Cancelar (destructive dialogs). It returns to the control that opened it. After a deletion, focus goes to the next row, or to "Nuevo chat" when the list is empty.
- Touch targets: every row, switch, radio, stepper button, eye, i-more, menu item and dialog button is at least 48x48 dp. The S-18 license text is not a separate target.
- Font scale 200 %: the S-18 license notes wrap and are never clamped; the S-19 theme cards wrap to two rows and the stepper value goes under the buttons; the drawer footer scrolls with the list; the dialog buttons stack; the S-01 column scrolls.
- No color-only signal: switches have the thumb position and a check, radios a dot, the checked theme card a check, the stepper dots a "Paso N de 7" text, errors i-error and words, destructive actions i-trash and words.
- Contrast: every pair is in the Contrast table: --accent on --surface 9.98 / 6.74 / 8.65; --muted on --surface 4.96 / 6.27 / 5.00 (also the 3:1 boundary of the off switch, the radio ring and the field); --on-accent on --accent 9.57 / 7.08 / 9.32 (the app mark); --error on --surface 6.43 / 9.38 / 5.57; --success on --surface 6.30 / 9.42 / 5.46. The theme cards use the pairs of their own theme.
- Reduced motion: the spinner and the switch thumb are static, and the drawer and dialogs appear without a slide.

### Plan de maquetas (TASK-039)

These rules are for the later Code stage. The six files follow every rule in Mockup conventions, with the shared CSS, sprite and JavaScript copied byte for byte at v1. The titles are "Evangeliza · S-01 Preparando tu Biblia (maqueta)", "Evangeliza · S-16 Chats guardados (maqueta)", "Evangeliza · S-18 Versiones (maqueta)", "Evangeliza · S-19 Lectura (maqueta)", "Evangeliza · S-21 IA (maqueta)" and "Evangeliza · S-22 Privacidad (maqueta)". The per-file style blocks hold the controls of "Controles comunes de Ajustes", with tokens only.

- Bible data: settings-reading.html holds only `rv_1909` Génesis 1:1-2, copied from `docs/design/reader.html`. The other five files have `const BIBLE = [];`. Reina Valera Gómez 2004 text never appears.
- States and annotations: each file declares the state ids of its Estados table, in that order, and carries the annotations 1 to N of its AC table. Each mockup note carries `data-ac="AC-FR027-03"`. States are static, with no timer.
- first-run.html: Reintentar goes to copying. The chrome link in done opens reader.html in state first-run. Escape shows the hint "Atrás sale de la app".
- saved-chats.html: i-more goes to menu, Borrar to confirm-delete, Borrar there to deleted, and Cancelar back to default. Borrar todo goes to confirm-delete-all, and Borrar todo there to empty. The switch toggles between default and saving-off. Reintentar in delete-error goes to deleted. Cambiar nombre goes to rename. A chat row and Nuevo chat show the hint that charlar.html opens (TASK-038). The scrim, close and Escape show the hint that the drawer closes to S-13. A chrome link opens delete-error.
- settings-versions.html: Gómez 2004 goes to loading, and a chrome "Terminar la carga" link to switched or load-error. 1858 goes to confirm-1858, its main button to active-1858, and Cancelar to default. "Ver la descarga" opens vector-download.html in state offer-1858. A chrome link opens picker.html in state nt-only. Reintentar in load-error goes to loading.
- settings-reading.html: a theme card calls `MK.open('settings-reading.html', {state: MK.state(), theme: …})`, and the stepper and spacing call the same with `fs` or `lh`. This way the choice applies to the whole page through the shared toolbar values, and the shared JS is unchanged. onState reads the current values to set the checked card, the step and the spacing.
- settings-ai.html: a provider row goes to gemini (DeepSeek back to default). Typing goes to typing, the eye toggles typing and revealed, Guardar clave goes to own-key, Quitar mi clave goes to confirm-remove, and Quitar there goes to default.
- settings-privacy.html: the switch toggles default and saving-off. Borrar todo goes to confirm-delete-all, and Borrar todo there to deleted-all. A chrome link opens delete-error.
- Sub-screen back, and any link to S-17, S-20, S-23 or S-24, shows a hint naming the screen and noting that no task builds it yet. The Leer, Buscar and Charlar tabs open reader.html, buscar.html and a hint for charlar.html.
- Verify: the external-request grep of TASK-035 prints nothing, and `#audit=1` reports PASS at 412 and 360 dp for each file.

### Cobertura de AC (TASK-039)

| AC | Archivo y elemento |
| --- | --- |
| AC-FR002-01 | first-run.html, the done state: the reader opens Génesis 1 from the local database offline (annotations 2 and 4); reader.html, offline (TASK-035) |
| AC-FR006-01 | settings-versions.html, loading and switched (annotations 2 and 3); the 1-second timing is measured in the app |
| AC-FR007-01 | settings-versions.html, confirm-1858 and active-1858 (annotations 4 and 5); picker.html nt-only |
| AC-FR008-01 | settings-versions.html, the license note of each row (annotation 1) |
| AC-FR009-01 | settings-versions.html, load-error (annotation 6) |
| AC-FR023-01 | settings-ai.html, the provider list and the gemini state (annotation 1) |
| AC-FR024-01 | settings-ai.html, the field, the eye, the status and own-key (annotations 2, 3 and 6); "the request uses their key" is not visual |
| AC-FR034-01 | saved-chats.html, saving-off (annotation 4); settings-privacy.html, the switch (annotation 2) |
| AC-FR034-02 | saved-chats.html, the list (annotation 1) |
| AC-FR035-01 | saved-chats.html, confirm-delete-all and empty (annotation 3); settings-privacy.html (annotation 3) |
| AC-FR035-02 | saved-chats.html, confirm-delete and deleted (annotation 2) |
| AC-FR035-03 | saved-chats.html and settings-privacy.html, delete-error |
| AC-FR027-03 | the note of every file and the approval in TASK-042 |

### Defaults to confirm at the TASK-042 review (TASK-039)

The user has not answered these questions. On 2026-12-16 the recommended option of each was applied, and each is "default, approved at the TASK-042 review".

- X-1 (S-01 progress): two steps, "Copiando el texto" and "Preparando el índice", with a percent and no time estimate, because no import time is measured.
- X-2 (S-01 done): "Tu Biblia está lista" for about 800 ms, then the reader opens by itself at Génesis 1 with S-03. There is no button.
- X-3 (S-01 interrupted): if the app is closed during the import, the transaction is rolled back and the next launch shows S-01 from zero.
- X-4 (S-01 errors): two reasons (no space, damaged app data), with Reintentar from zero.
- X-5 (S-18 order): Gómez 2004, 1909, 1858 (the default first, then by year).
- X-6 (license notes): the CSV header of each version, verbatim and never clamped. The mockup shows marked placeholders until `bible/` is available.
- X-7 (1858 alert): a confirmation dialog before the load (inventory row S-18), plus "Solo Nuevo Testamento" in the row while the version is active. The alternative is to switch at once and then show a non-blocking banner.
- X-8 (switch in progress): the previous version stays active until the new one loads, with the spinner after 300 ms and the other rows disabled.
- X-9 (load failure): a snackbar with Reintentar. The alternative is an inline error on the row.
- X-10 (switch confirmation): the snackbar "Ahora lees en <versión>".
- X-11 (vector status): a status line on every row, and "Ver la descarga" only on the active row, because S-12 serves the active version.
- X-12 (S-19 controls): theme cards drawn in their own theme, an "A−"/"A+" stepper with "Paso N de 7", and the spacing as three segments.
- X-13 (theme names): Claro, Oscuro, Sepia.
- X-14 (default provider): DeepSeek (PRODUCT.md:1217). A provider choice saves at once and confirms with a snackbar (UC-006 step 6).
- X-15 (key per provider): each provider keeps its own encrypted key. This is a data shape for WI-028 and needs the user's confirmation there. The alternative is one key field for all providers.
- X-16 (included key with another provider): the included key belongs to the default provider only, so another provider without a key of the user's shows "Este proveedor necesita tu clave".
- X-17 (saved key display): a saved key is never read back into the UI. The eye reveals only the text being typed, and a new key replaces the old one.
- X-18 (key check): no online check on save. The authentication error in S-13 points back here (UC-006-EX1).
- X-19 (remove key): a destructive dialog. After it, the included key is used.
- X-20 (Guardar historial default): on. The alternative is off, which is more private but leaves the S-16 list empty until the user turns it on.
- X-21 (saving off): the chats already saved are kept, and there is no dialog.
- X-22 (Borrar todo scope): only saved chats, in both S-16 and S-22. Bookmarks, highlights and notes are not affected. The alternative, in S-22 only, is to delete all personal data.
- X-23 (deletion feedback): S-16 shows no snackbar and makes a polite announcement; S-22 shows "Se borraron todos los chats".
- X-24 (deletion failure): the snackbar "No se pudo borrar" with Reintentar, with all data kept.
- X-25 (chat rows): the title is the first question, clamped to two lines. Cambiar nombre and Borrar are in an i-more menu, and rename is inline.
- X-26 (empty list): Borrar todo is disabled when there are no chats.
- X-27 (privacy card): four lines from the constitution's User Data and Privacy rules. Sermons are left out until Release 2.
- X-28 (mockup mechanics): S-19 applies a choice by reopening its own file with MK.open, so the shared JS stays v1.

### Points for the user (TASK-039)

These are recorded for the user and are not edited here. SPEC.md and PRODUCT.md stay unchanged.

- Screens with no task: S-17 (settings.html), S-20 (settings-search.html), S-23 (settings-about.html) and S-24 (answer-sheet.html) are in the inventory (screen decisions Q5 and Q10), but no task in TASKS.md builds them. TASK-041 expects 21 HTML files. The user decides whether to add a task, widen TASK-039 or TASK-041, or drop the rows.
- 1858 order: AC-FR007-01 puts the alert after the selection is confirmed, while UC-002-ALT1 shows the alert and then asks for confirmation. X-7 merges them into one dialog. The user confirms that this meets AC-FR007-01.
- Timing: US-001 asks for the passage within 1 second, and UC-002 allows 2 seconds for the switch. The design states 1 second. The user decides whether UC-002 should later say 1 second.
- Borrar todo scope (X-22) and the default of Guardar historial (X-20) affect privacy, and only the user can decide them.
- Included key: the build has one default key, for DeepSeek. With any other provider, AI answers need the Reader's own key (X-16). The user confirms this, or asks for one included key per provider.
- License notes: `bible/` is not in this checkout, so the notes are placeholders. The final text must be copied verbatim from each CSV header in the Work Item that has the files. AC-FR008-02 (the Play listing) is out of scope here.
- Shortcuts that still show hints: the "Aa" button in reader.html (S-19) and "Ajustes de búsqueda" in buscar.html (S-20) stay as hints, because TASK-039 changes only its six files. TASK-041 can link them.
- Shared controls: the switch, radio, field and progress bar are now repeated in several files. A later shared CSS v2 could absorb them, and that bump touches every file.
- Rename in S-16 comes from Decisions group B, although TASK-039 names only deletion. The user may drop it from Release 1.
- S-21 privacy line and S-14: both say what goes to the provider. Their wording is aligned in TASK-040 with the copy chosen in TASK-038.

## Estados, textos y accesibilidad (TASK-040)

TASK-040 writes the state matrix of every screen, the rules of the Spanish copy inventory and the accessibility requirements, for AC-FR027-03 and AC-FR027-01. It checks the 17 mockups that exist under `docs/design/` (TASK-035 to TASK-039). TASK-038 was merged after the first version of this section, and its mockups (charlar.html, citation-preview.html and answer-sheet.html) are included. It does not change any mockup. Missing states and known problems are proposals for TASK-041 or for the user. The choices made here without a user answer are listed under "Defaults to confirm at the TASK-042 review (TASK-040)" as Y-1 to Y-16. This section adds no dependency, changes no ADR, changes no data or schema and changes no CI, hook or secret.

TASK-038 (S-13 charlar.html, S-14 as the `notice` state of charlar.html, S-15 citation-preview.html and S-24 answer-sheet.html) is on master, and its rows and strings are filled in below. No task builds S-17, S-20 or S-23 (Points for the user (TASK-039)).

The "Textos (TASK-038)" table of the TASK-038 section keeps its own status column. Where it differs from the inventory below, the inventory wins (see the TASK-038 items in the list of inconsistencies under "Reglas de redacción (TASK-040)").

### Matriz de estados (TASK-040)

Each cell gives the state id that shows the state in the mockup, or "n/a" with the reason, or "falta (aprobada)" when the state is needed and no mockup shows it. "Sin conexión" means the device has no network. The state ids are those declared in each file's `MK.init`.

| Pantalla | Carga | Vacío | Error | Sin conexión | Archivo y estados |
| --- | --- | --- | --- | --- | --- |
| S-01 Preparando tu Biblia | copying, indexing | n/a: no hay lista | error | copying y done (pie "Modo avión"; la importación no usa red) | first-run.html: copying, indexing, error, done |
| S-02 Lector | loading (aprobada) | n/a: todo capítulo tiene versículos | error (aprobada) | offline (sin aviso: el texto es local) | reader.html: default, first-run, resume, offline, loading, error |
| S-03 Tarjeta de las cuatro pestañas | n/a: tarjeta estática | n/a: tarjeta estática | n/a: no muestra datos | n/a: no usa red | reader.html: first-run |
| S-04 Selector de libro y capítulo | loading (aprobada) | n/a: siempre hay al menos 27 libros | error (aprobada) | n/a: datos locales | picker.html: books, chapters, verses, nt-only, na-book, na-chapter, loading, error |
| S-05 Pasaje no disponible | n/a: aviso dentro de S-04 | n/a: aviso dentro de S-04 | n/a: el aviso es informativo | n/a: no usa red | picker.html: na-book, na-chapter |
| S-06 Historial de lectura | loading | empty | error | n/a: datos locales | history.html: default, nt-active, empty, loading, error |
| S-07 Marcadores y notas | loading (aprobada) | empty (aprobada) | error (aprobada) | n/a: datos locales | annotations.html: default, nt-active, empty, loading, error |
| S-08 Menú del versículo | n/a: las marcas llegan con el capítulo (V-1) | n/a: siempre hay una selección | write-error | n/a: datos locales | verse-menu.html: default, multi, non-contiguous, highlight, applied, copied, indicators, juan-1909, juan-1858, write-error |
| S-09 Editor de nota | falta (aprobada): "Guardando…" tras 300 ms | new (campo vacío, Guardar deshabilitado) | write-error | n/a: datos locales | note-editor.html: new, editing, existing, saved, discard, write-error |
| S-10 Confirmar quitar marca | n/a: diálogo | n/a: diálogo | falta (aprobada): fallo al quitar ("Fallo de escritura": S-10 se cierra, la marca sigue, "No se pudo guardar") | n/a: datos locales | note-editor.html: remove-note, remove-bookmark, remove-highlight |
| S-11 Buscar | preparing, searching (aprobada) | default (sin consulta), empty | unavailable | results (modo avión, sin aviso) | buscar.html: default, preparing, searching, results, exact, reference, related, empty, unavailable, no-vectors |
| S-12 Descarga de vectores | downloading, verifying | n/a: la tarjeta existe solo mientras faltan los vectores | interrupted, failed, check-failed | offer-offline; interrupted ("Motivo: se perdió la conexión.") | vector-download.html: offer, offer-mobile, offer-offline, offer-1858, downloading, paused, verifying, done, interrupted, failed, check-failed |
| S-13 Charlar | sending ("Buscando versículos y esperando la respuesta…", aprobada; el campo queda desactivado) | empty (sin conversación), from-verse (pregunta con versículo) | auth, rate-limit, timeout (un banner con "Motivo: …", la pregunta se conserva, FR-021); dropped y dropped-details (citas omitidas, no es un error) | offline ("Modo avión activado"; banner "Motivo: no hay conexión a internet." con Reintentar, porque la pregunta va al proveedor, FR-018) | charlar.html: notice, empty, from-verse, sending, answer, dropped, dropped-details, offline, auth, rate-limit, timeout |
| S-14 Aviso de privacidad | n/a: texto fijo | n/a: es un aviso | n/a: no tiene acciones que fallen | n/a: se muestra sin conexión igual | charlar.html: estado notice (diálogo "Antes de preguntar" con "Entendido") |
| S-15 Vista previa de cita | n/a: el versículo ya está en la respuesta | n/a: solo se abre desde una cita verificada | n/a: sin red; "Abrir capítulo" abre el lector local | n/a: igual sin conexión | citation-preview.html: chip, default, range |
| S-16 Chats guardados | falta (aprobada): carga de la lista tras 300 ms, como S-06 | empty | delete-error; falta (aprobada): error al cargar la lista | n/a: datos locales | saved-chats.html: default, menu, confirm-delete, deleted, confirm-delete-all, empty, saving-off, delete-error, rename |
| S-17 Ajustes | sin asignar | sin asignar | sin asignar | sin asignar | settings.html: ninguna tarea lo construye |
| S-18 Versiones | loading | n/a: las tres versiones se importan en el primer arranque | load-error | n/a: cambiar de versión es local; la descarga se ve en S-12 offer-offline | settings-versions.html: default, loading, switched, confirm-1858, active-1858, load-error |
| S-19 Lectura | n/a: ajustes locales que se aplican al instante | n/a: siempre hay valores | write-error | n/a: datos locales | settings-reading.html: default, write-error |
| S-20 Buscar (ajustes) | sin asignar | sin asignar | sin asignar | sin asignar | settings-search.html: ninguna tarea lo construye |
| S-21 IA | n/a: no hay comprobación en línea (X-18) | n/a: el campo vacío es el uso de la clave incluida (default) | auth-error (llegada); falta (aprobada): fallo al guardar el proveedor o la clave ("No se pudo guardar") | n/a: guardar no usa red (X-18) | settings-ai.html: default, gemini, typing, revealed, own-key, confirm-remove, auth-error |
| S-22 Privacidad | n/a: datos locales | deleted-all ("No hay chats guardados", Borrar todo desactivado) | delete-error | n/a: datos locales | settings-privacy.html: default, saving-off, confirm-delete-all, deleted-all, delete-error |
| S-23 Licencias y acerca de | sin asignar | sin asignar | sin asignar | sin asignar | settings-about.html: ninguna tarea lo construye |
| S-24 Hoja de la respuesta | n/a: la respuesta ya está en el teléfono | n/a: solo se abre desde una respuesta | n/a: Copiar, Compartir y Guardar son locales; falla solo si el portapapeles o el menú de compartir no responden (no dibujado; aprobada para TASK-041) | n/a: igual sin conexión | answer-sheet.html: default, copied ("Respuesta copiada", solo API 26 a 32), saved ("Respuesta guardada") |

Comprobación (each of the 17 files, read from its `MK.init` state list and its markup):

- first-run.html: shows Carga (copying, indexing), Error (error) and Sin conexión (the "Modo avión" caption of copying and done). Vacío does not apply. Nothing is missing.
- reader.html: shows Carga (loading), Error (error) and Sin conexión (offline, identical to default by design). Vacío does not apply. Nothing is missing.
- picker.html: shows Carga (loading) and Error (error). Vacío and Sin conexión do not apply (local data). Nothing is missing.
- history.html: shows Carga, Vacío and Error. Sin conexión does not apply. Nothing is missing. Its chrome state labels ("Vacío", "Cargando", "Error al cargar") lack the "(aprobada)" mark that annotations.html uses; TASK-041 aligns them.
- annotations.html: shows Carga, Vacío and Error. Sin conexión does not apply. Nothing is missing.
- verse-menu.html: shows Error (write-error, a failed Guardar). Carga, Vacío and Sin conexión do not apply. A failed highlight shows the same snackbar and needs no extra state.
- note-editor.html: shows Vacío (new) and Error (write-error). Missing: the "Guardando…" label of S-09 (proposed state saving) and the removal failure of S-10 (proposed state remove-error: the origin stays open with the mark kept and the snackbar "No se pudo guardar" with Reintentar).
- buscar.html: shows Carga (preparing, searching), Vacío (default, empty), Error (unavailable) and Sin conexión (results). Nothing is missing.
- vector-download.html: shows Carga (downloading, verifying), Error (interrupted, failed, check-failed) and Sin conexión (offer-offline, interrupted). Vacío does not apply. Nothing is missing.
- charlar.html (S-13, S-14): shows Carga (sending), Vacío (empty, from-verse), Error (auth, rate-limit, timeout, each with its own "Motivo: …" and the question kept) and Sin conexión (offline). The dropped and dropped-details states are a notice and not an error. S-14 is the notice state. Nothing is missing. Its answer text, the question and the verse texts are sample data.
- citation-preview.html (S-15): shows chip, default and range. Carga, Vacío, Error and Sin conexión do not apply, because the verse is already in the answer and no network is used. Nothing is missing.
- answer-sheet.html (S-24): shows default, copied and saved. Carga, Vacío and Sin conexión do not apply (local actions). Missing: a failure of Copiar, Compartir or Guardar is not drawn. It is a rare case and TASK-041 may add it as a proposed state or the user drops it (Y-9).
- saved-chats.html: shows Vacío (empty) and a write Error (delete-error). Missing: a loading state (proposed state loading, skeleton rows after 300 ms, as in S-06 and S-07) and a read error (proposed state load-error, "No se pudieron cargar tus chats" with Reintentar). The rename failure ("No se pudo guardar", old title kept) and a failed write of the Guardar historial switch are specified or implied but not shown; TASK-041 may show them as one rename-error state and a note.
- settings-versions.html: shows Carga (loading) and Error (load-error). Vacío and Sin conexión do not apply. Nothing is missing.
- settings-reading.html: shows Error (write-error). The other three do not apply. Nothing is missing.
- settings-ai.html: shows the auth-error arrival. Missing: the write failure of a provider choice or of Guardar clave (proposed state write-error, snackbar "No se pudo guardar" with the previous provider or key kept).
- settings-privacy.html: shows Vacío (deleted-all) and Error (delete-error). Nothing is missing. A failed write of the switch is the same open item as in saved-chats.html.

The proposed states (saving and remove-error in note-editor.html, loading and load-error in saved-chats.html, write-error in settings-ai.html) are not built here. TASK-041 adds them as "(aprobada)" states, or the user drops them (Y-9).

### Inventario de textos (TASK-040)

This inventory lists every visible app string of the 17 mockups, with its screen ID (AC-FR027-01). The rules:

- One table per mockup file, in the file order of the matrix above, with the columns Pantalla | Texto | Tipo | Estado.
- Pantalla is the screen ID (S-NN) whose element shows the string. A file with two screens (reader.html, picker.html, note-editor.html) uses both IDs.
- Tipo is one of: visible (text drawn on screen, including snackbars, dialog text and disabled labels); etiqueta TalkBack (an accessible name, a hidden prefix or a live-region announcement that is not drawn); marcador de posición (a text field placeholder).
- Estado is one of three values. SPEC: the string is verbatim in SPEC.md and is used for the element SPEC.md names. aprobada: every other UI string, in the register of group I; it was a proposal until the user approved it in TASK-042 (2026-12-16). datos: sample content that is not UI copy: Bible text, book names, sample queries, chat titles, note text, the sample key, sample times and counts, and the license-note placeholders (the final license text is each CSV header, verbatim; X-6).
- A word that is SPEC in one role is aprobada in another role, for example Guardar is SPEC as the S-08 action (FR-010) and aprobada as the S-09 button (Y-1).
- Version names (Reina Valera 1909, Reina Valera 1858, Reina Valera Gómez 2004), the four provider names (FR-023), Charlar (FR-018), the seven FR-010 actions, "No se pudo cargar esta versión", "No se pudo guardar", "La búsqueda no está disponible", "Guardar historial", "Borrar todo" and "coincidencia exacta" are SPEC. Leer, Buscar and Ajustes as tab labels are aprobada (group B).
- Register: "tú" (group I), neutral Latin American Spanish (group I), calm and respectful (group A). No string uses "usted", "vosotros" or Spain-only words; a grep of the 14 files for these found none.
- Bible verse rows and the 66 book names are counted, not listed: each table gives one datos row with the number of verses and books it shows and their source (`bible/rv_1909.csv` or `bible/rv_1858.csv`, through the `BIBLE` array).
- Variables are written in angle brackets, as in the earlier sections: <título>, <versión>, <proveedor>, <referencia>, N.
- Mockup chrome is excluded: the toolbar, state labels and captions, the legend, the mockup note, `MK.hint` texts ("En la app: …") and `mk-` panels are not app copy. The strip "Modo avión activado" of buscar.html (state results) and the "Modo avión" caption of first-run.html show the device state in the mockup. They are not app copy: the app shows no offline notice in either screen.
- Datos also covers the references and times that the mockups build from sample data ("Salmos 23:1", "Génesis 1:1-3", "9:41 a. m.", "lun."), and the fragments of verse text that the mockups emphasize or quote. The labels that are patterns with a variable ("Capítulo 1", "Paso 2 de 2 · 80 %") are aprobada.
- The tables were generated once from the visible text of every state of the 17 mockups, by a script that needs a browser and is not committed. The counts are not checked by any test. TASK-041 checks that every visible string of a mockup is in the inventory, and regenerates the tables if a mockup changes.
- System UI is excluded: the Android share sheet, the Android 13 clipboard confirmation, the keyboard and the system dialogs are not in the inventory.

Total de las 17 maquetas: 802 textos, 65 SPEC, 579 aprobada, 158 datos.

#### S-01: first-run.html

20 textos: 0 SPEC, 20 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-01 | E | visible | aprobada |
| S-01 | Evangeliza | visible | aprobada |
| S-01 | Preparando tu Biblia | visible | aprobada |
| S-01 | Solo ocurre la primera vez y no necesita internet. | visible | aprobada |
| S-01 | Copiando el texto | visible | aprobada |
| S-01 | Preparando el índice | visible | aprobada |
| S-01 | Paso 1 de 2 · 35 % | visible | aprobada |
| S-01 | Copiando el texto. Paso 1 de 2, 35 %. | visible | aprobada |
| S-01 | Pasos de la preparación | etiqueta TalkBack | aprobada |
| S-01 | Progreso de la preparación | etiqueta TalkBack | aprobada |
| S-01 | Paso 2 de 2 · 80 % | visible | aprobada |
| S-01 | Preparando el índice. Paso 2 de 2, 80 %. | visible | aprobada |
| S-01 | No se pudo preparar tu Biblia | visible | aprobada |
| S-01 | Motivo: no hay espacio suficiente en el dispositivo. | visible | aprobada |
| S-01 | No quedó nada a medias. | visible | aprobada |
| S-01 | Reintentar | visible | aprobada |
| S-01 | No se pudo preparar tu Biblia. Motivo: no hay espacio suficiente en el dispositivo. No quedó nada a medias. | visible | aprobada |
| S-01 | Tu Biblia está lista | visible | aprobada |
| S-01 | Paso 2 de 2 · 100 % | visible | aprobada |
| S-01 | Tu Biblia está lista. | visible | aprobada |

#### S-02, S-03: reader.html

53 textos: 2 SPEC, 36 aprobada, 15 datos. Además, 14 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-02, S-03 | Génesis 1 | visible | datos |
| S-02, S-03 | Reina Valera 1909 | visible | SPEC |
| S-02, S-03 | Aa | visible | aprobada |
| S-02, S-03 | Génesis | visible | aprobada |
| S-02, S-03 | Capítulo 1 | visible | aprobada |
| S-02, S-03 | E | visible | datos |
| S-02, S-03 | 1 | visible | datos |
| S-02, S-03 | Versículo 1. E | visible | datos |
| S-02, S-03 | 2 | visible | datos |
| S-02, S-03 | Versículo 2. | visible | aprobada |
| S-02, S-03 | 3 | visible | datos |
| S-02, S-03 | Versículo 3. | visible | aprobada |
| S-02, S-03 | 4 | visible | datos |
| S-02, S-03 | Versículo 4. | visible | aprobada |
| S-02, S-03 | 5 | visible | datos |
| S-02, S-03 | Versículo 5. | visible | aprobada |
| S-02, S-03 | 6 | visible | datos |
| S-02, S-03 | Versículo 6. | visible | aprobada |
| S-02, S-03 | 7 | visible | datos |
| S-02, S-03 | Versículo 7. | visible | aprobada |
| S-02, S-03 | 8 | visible | datos |
| S-02, S-03 | Versículo 8. | visible | aprobada |
| S-02, S-03 | Anterior | visible | aprobada |
| S-02, S-03 | Génesis 2 | visible | datos |
| S-02, S-03 | Leer | visible | aprobada |
| S-02, S-03 | Buscar | visible | aprobada |
| S-02, S-03 | Charlar | visible | SPEC |
| S-02, S-03 | Ajustes | visible | aprobada |
| S-02, S-03 | Abrir historial y marcadores | etiqueta TalkBack | aprobada |
| S-02, S-03 | Génesis 1, Reina Valera 1909. Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-02, S-03 | Ajustes de lectura | etiqueta TalkBack | aprobada |
| S-02, S-03 | Génesis, capítulo 1 | etiqueta TalkBack | aprobada |
| S-02, S-03 | Capítulos | etiqueta TalkBack | aprobada |
| S-02, S-03 | Capítulo anterior | etiqueta TalkBack | aprobada |
| S-02, S-03 | Capítulo siguiente: Génesis 2 | etiqueta TalkBack | aprobada |
| S-02, S-03 | Navegación principal | etiqueta TalkBack | aprobada |
| S-02, S-03 | Cuatro pestañas | visible | aprobada |
| S-02, S-03 | Leer, Buscar, Charlar y Ajustes. Toca un versículo para guardarlo, resaltarlo o preguntar a la IA. | visible | aprobada |
| S-02, S-03 | Entendido | visible | aprobada |
| S-02, S-03 | Salmos 23 | visible | datos |
| S-02, S-03 | Salmos | visible | aprobada |
| S-02, S-03 | Capítulo 23 | visible | aprobada |
| S-02, S-03 | Versículo 1. | visible | aprobada |
| S-02, S-03 | Salmos 22 | visible | datos |
| S-02, S-03 | Salmos 24 | visible | datos |
| S-02, S-03 | Salmos 23, Reina Valera 1909. Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-02, S-03 | Salmos, capítulo 23 | etiqueta TalkBack | aprobada |
| S-02, S-03 | Capítulo anterior: Salmos 22 | etiqueta TalkBack | aprobada |
| S-02, S-03 | Capítulo siguiente: Salmos 24 | etiqueta TalkBack | aprobada |
| S-02, S-03 | Cargando Génesis 1 | visible | aprobada |
| S-02, S-03 | No se pudo abrir este capítulo | visible | aprobada |
| S-02, S-03 | Tu posición de lectura no cambió. Inténtalo de nuevo. | visible | aprobada |
| S-02, S-03 | Reintentar | visible | aprobada |

#### S-04, S-05: picker.html

30 textos: 2 SPEC, 28 aprobada, 0 datos. Los nombres de los 66 libros de la lista de libros (datos de la versión) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-04, S-05 | Elegir libro | visible | aprobada |
| S-04, S-05 | Reina Valera 1909 | visible | SPEC |
| S-04, S-05 | Libro | visible | aprobada |
| S-04, S-05 | Capítulo | visible | aprobada |
| S-04, S-05 | Versículo (opcional) | visible | aprobada |
| S-04, S-05 | Antiguo Testamento | visible | aprobada |
| S-04, S-05 | Nuevo Testamento | visible | aprobada |
| S-04, S-05 | Cerrar el selector | etiqueta TalkBack | aprobada |
| S-04, S-05 | Pasos | etiqueta TalkBack | aprobada |
| S-04, S-05 | Elegir capítulo | visible | aprobada |
| S-04, S-05 | Juan · Reina Valera 1909 | visible | aprobada |
| S-04, S-05 | Juan · 21 capítulos | visible | aprobada |
| S-04, S-05 | Volver a los libros | etiqueta TalkBack | aprobada |
| S-04, S-05 | Capítulos | etiqueta TalkBack | aprobada |
| S-04, S-05 | Elegir versículo | visible | aprobada |
| S-04, S-05 | Juan 3 · Reina Valera 1909 | visible | aprobada |
| S-04, S-05 | Leer Juan 3 completo | visible | aprobada |
| S-04, S-05 | El versículo es opcional. | visible | aprobada |
| S-04, S-05 | Volver a los capítulos | etiqueta TalkBack | aprobada |
| S-04, S-05 | Versículos | etiqueta TalkBack | aprobada |
| S-04, S-05 | Reina Valera 1858 | visible | SPEC |
| S-04, S-05 | Reina Valera 1858 contiene solo el Nuevo Testamento. | visible | aprobada |
| S-04, S-05 | Este pasaje no está en Reina Valera 1858 | visible | aprobada |
| S-04, S-05 | Salmos 23 no existe en esta versión. Elige un libro disponible; tu lectura sigue en Mateo 1. | visible | aprobada |
| S-04, S-05 | Juan no tiene capítulo 22 | visible | aprobada |
| S-04, S-05 | En Reina Valera 1909, Juan tiene 21 capítulos. Elige uno; tu lectura sigue en Génesis 1. | visible | aprobada |
| S-04, S-05 | Cargando libros | visible | aprobada |
| S-04, S-05 | No se pudo cargar la lista de libros | visible | aprobada |
| S-04, S-05 | Inténtalo de nuevo. | visible | aprobada |
| S-04, S-05 | Reintentar | visible | aprobada |

#### S-06: history.html

48 textos: 3 SPEC, 30 aprobada, 15 datos. Además, 12 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-06 | Génesis 1 | visible | datos |
| S-06 | Reina Valera 1909 | visible | SPEC |
| S-06 | Aa | visible | aprobada |
| S-06 | E | visible | datos |
| S-06 | 1 | visible | datos |
| S-06 | Versículo 1. E | visible | datos |
| S-06 | 2 | visible | datos |
| S-06 | Versículo 2. | visible | aprobada |
| S-06 | 3 | visible | datos |
| S-06 | Versículo 3. | visible | aprobada |
| S-06 | Leer | visible | aprobada |
| S-06 | Buscar | visible | aprobada |
| S-06 | Charlar | visible | SPEC |
| S-06 | Ajustes | visible | aprobada |
| S-06 | Historial | visible | aprobada |
| S-06 | Marcadores y notas | visible | aprobada |
| S-06 | Hoy | visible | aprobada |
| S-06 | 9:41 a. m. | visible | datos |
| S-06 | Salmos 23 | visible | datos |
| S-06 | 8:15 a. m. | visible | datos |
| S-06 | Ayer | visible | aprobada |
| S-06 | Juan 3:16 | visible | datos |
| S-06 | 9:02 p. m. | visible | datos |
| S-06 | Esta semana | visible | aprobada |
| S-06 | Anteriores | visible | aprobada |
| S-06 | 12 dic. | visible | datos |
| S-06 | Mateo 1 | visible | datos |
| S-06 | lun. | visible | datos |
| S-06 | Abrir historial y marcadores | etiqueta TalkBack | aprobada |
| S-06 | Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-06 | Ajustes de lectura | etiqueta TalkBack | aprobada |
| S-06 | Lectura | etiqueta TalkBack | aprobada |
| S-06 | Navegación principal | etiqueta TalkBack | aprobada |
| S-06 | Cerrar | etiqueta TalkBack | aprobada |
| S-06 | Contenido del cajón | etiqueta TalkBack | aprobada |
| S-06 | Génesis 1, hoy, 9:41 a. m. | etiqueta TalkBack | aprobada |
| S-06 | Salmos 23, hoy, 8:15 a. m. | etiqueta TalkBack | aprobada |
| S-06 | Juan 3:16, ayer, 9:02 p. m. | etiqueta TalkBack | aprobada |
| S-06 | Mateo 1, lunes | etiqueta TalkBack | aprobada |
| S-06 | Reina Valera 1858 | visible | SPEC |
| S-06 | L | visible | datos |
| S-06 | Versículo 1. L | visible | datos |
| S-06 | No está en Reina Valera 1858 | visible | aprobada |
| S-06 | Génesis 1, hoy, 9:41 a. m., no está en Reina Valera 1858 | etiqueta TalkBack | aprobada |
| S-06 | Salmos 23, hoy, 8:15 a. m., no está en Reina Valera 1858 | etiqueta TalkBack | aprobada |
| S-06 | Tu historial está vacío | visible | aprobada |
| S-06 | Los capítulos que leas aparecerán aquí. | visible | aprobada |
| S-06 | Cargando historial | visible | aprobada |
| S-06 | No se pudo cargar el historial | visible | aprobada |
| S-06 | Reintentar | visible | aprobada |

#### S-07: annotations.html

46 textos: 3 SPEC, 28 aprobada, 15 datos. Además, 8 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-07 | Génesis 1 | visible | datos |
| S-07 | Reina Valera 1909 | visible | SPEC |
| S-07 | Aa | visible | aprobada |
| S-07 | E | visible | datos |
| S-07 | 1 | visible | datos |
| S-07 | Versículo 1. E | visible | datos |
| S-07 | 2 | visible | datos |
| S-07 | Versículo 2. | visible | aprobada |
| S-07 | 3 | visible | datos |
| S-07 | Versículo 3. | visible | aprobada |
| S-07 | Leer | visible | aprobada |
| S-07 | Buscar | visible | aprobada |
| S-07 | Charlar | visible | SPEC |
| S-07 | Ajustes | visible | aprobada |
| S-07 | Historial | visible | aprobada |
| S-07 | Marcadores y notas | visible | aprobada |
| S-07 | Juan 3:16 | visible | datos |
| S-07 | Para compartir con mi familia esta semana. | visible | datos |
| S-07 | Génesis 1:6 | visible | datos |
| S-07 | Leer junto con Juan 1:1-5. | visible | datos |
| S-07 | Génesis 1:4 | visible | datos |
| S-07 | Salmos 23:1 | visible | datos |
| S-07 | Abrir historial y marcadores | etiqueta TalkBack | aprobada |
| S-07 | Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-07 | Ajustes de lectura | etiqueta TalkBack | aprobada |
| S-07 | Lectura | etiqueta TalkBack | aprobada |
| S-07 | Navegación principal | etiqueta TalkBack | aprobada |
| S-07 | Cerrar | etiqueta TalkBack | aprobada |
| S-07 | Contenido del cajón | etiqueta TalkBack | aprobada |
| S-07 | Juan 3:16, marcador y nota. Para compartir con mi familia esta semana. | etiqueta TalkBack | aprobada |
| S-07 | Génesis 1:6, marcador y nota. Leer junto con Juan 1:1-5. | etiqueta TalkBack | aprobada |
| S-07 | Génesis 1:4, marcador. | etiqueta TalkBack | aprobada |
| S-07 | Salmos 23:1, marcador. | etiqueta TalkBack | aprobada |
| S-07 | Mateo 1 | visible | datos |
| S-07 | Reina Valera 1858 | visible | SPEC |
| S-07 | L | visible | datos |
| S-07 | Versículo 1. L | visible | datos |
| S-07 | No está en Reina Valera 1858 | visible | aprobada |
| S-07 | Génesis 1:6, marcador y nota. No está en Reina Valera 1858. | etiqueta TalkBack | aprobada |
| S-07 | Génesis 1:4, marcador. No está en Reina Valera 1858. | etiqueta TalkBack | aprobada |
| S-07 | Salmos 23:1, marcador. No está en Reina Valera 1858. | etiqueta TalkBack | aprobada |
| S-07 | Aún no tienes marcadores ni notas | visible | aprobada |
| S-07 | Toca un versículo y elige Guardar o Añadir nota. | visible | aprobada |
| S-07 | Cargando marcadores y notas | visible | aprobada |
| S-07 | No se pudieron cargar tus marcadores y notas | visible | aprobada |
| S-07 | Reintentar | visible | aprobada |

#### S-08: verse-menu.html

92 textos: 11 SPEC, 62 aprobada, 19 datos. Además, 11 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-08 | Génesis 1 | visible | datos |
| S-08 | Reina Valera 1909 | visible | SPEC |
| S-08 | Aa | visible | aprobada |
| S-08 | Génesis | visible | aprobada |
| S-08 | Capítulo 1 | visible | aprobada |
| S-08 | E | visible | datos |
| S-08 | 1 | visible | datos |
| S-08 | Versículo 1. E | visible | datos |
| S-08 | 2 | visible | datos |
| S-08 | Versículo 2. | visible | aprobada |
| S-08 | Resaltado en Amarillo. | visible | aprobada |
| S-08 | 3 | visible | datos |
| S-08 | Versículo 3. | visible | aprobada |
| S-08 | Seleccionado. | visible | aprobada |
| S-08 | 4 | visible | datos |
| S-08 | Versículo 4. | visible | aprobada |
| S-08 | Guardado. | visible | aprobada |
| S-08 | 5 | visible | datos |
| S-08 | Versículo 5. | visible | aprobada |
| S-08 | Resaltado en Azul. | visible | aprobada |
| S-08 | 6 | visible | datos |
| S-08 | Versículo 6. | visible | aprobada |
| S-08 | Resaltado en Rosa. Guardado. Con nota. | visible | aprobada |
| S-08 | 7 | visible | datos |
| S-08 | Versículo 7. | visible | aprobada |
| S-08 | 8 | visible | datos |
| S-08 | Versículo 8. | visible | aprobada |
| S-08 | Resaltado en Verde. | visible | aprobada |
| S-08 | Anterior | visible | aprobada |
| S-08 | Génesis 2 | visible | datos |
| S-08 | Leer | visible | aprobada |
| S-08 | Buscar | visible | aprobada |
| S-08 | Charlar | visible | SPEC |
| S-08 | Ajustes | visible | aprobada |
| S-08 | Génesis 1:3 | visible | datos |
| S-08 | Copiar versículo | visible | SPEC |
| S-08 | Guardar | visible | SPEC |
| S-08 | Resaltar | visible | SPEC |
| S-08 | Añadir nota | visible | SPEC |
| S-08 | Preguntar a la IA | visible | SPEC |
| S-08 | Buscar pasajes relacionados | visible | SPEC |
| S-08 | Añadir a sermón | visible | SPEC |
| S-08 | Llegará en una próxima versión | visible | aprobada |
| S-08 | Compartir | visible | aprobada |
| S-08 | Abrir historial y marcadores | etiqueta TalkBack | aprobada |
| S-08 | Génesis 1, Reina Valera 1909. Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-08 | Ajustes de lectura | etiqueta TalkBack | aprobada |
| S-08 | Génesis, capítulo 1 | etiqueta TalkBack | aprobada |
| S-08 | Capítulos | etiqueta TalkBack | aprobada |
| S-08 | Capítulo anterior | etiqueta TalkBack | aprobada |
| S-08 | Capítulo siguiente: Génesis 2 | etiqueta TalkBack | aprobada |
| S-08 | Navegación principal | etiqueta TalkBack | aprobada |
| S-08 | Menú del versículo, Génesis 1:3 | etiqueta TalkBack | aprobada |
| S-08 | Cerrar menú | etiqueta TalkBack | aprobada |
| S-08 | Añadir a sermón, no disponible. Llegará en una próxima versión. | etiqueta TalkBack | aprobada |
| S-08 | Resaltado en Amarillo. Seleccionado. | visible | aprobada |
| S-08 | Génesis 1:1-3 | visible | datos |
| S-08 | Reina Valera 1909 · 3 versículos | visible | aprobada |
| S-08 | Menú del versículo, Génesis 1:1-3 | etiqueta TalkBack | aprobada |
| S-08 | Génesis 1:1, 3 | visible | datos |
| S-08 | Reina Valera 1909 · 2 versículos | visible | aprobada |
| S-08 | Selecciona versículos seguidos para añadir una nota | visible | aprobada |
| S-08 | Menú del versículo, Génesis 1:1, 3 | etiqueta TalkBack | aprobada |
| S-08 | Amarillo | visible | aprobada |
| S-08 | Verde | visible | aprobada |
| S-08 | Azul | visible | aprobada |
| S-08 | Rosa | visible | aprobada |
| S-08 | Color de resaltado | etiqueta TalkBack | aprobada |
| S-08 | Resaltado en Rosa. Guardado. Con nota. Seleccionado. | visible | aprobada |
| S-08 | Génesis 1:6 | visible | datos |
| S-08 | Guardado | visible | aprobada |
| S-08 | Quitar | visible | aprobada |
| S-08 | Tiene una nota | visible | aprobada |
| S-08 | Menú del versículo, Génesis 1:6 | etiqueta TalkBack | aprobada |
| S-08 | Quitar resaltado | etiqueta TalkBack | aprobada |
| S-08 | Versículo copiado | visible | aprobada |
| S-08 | Juan 3 | visible | datos |
| S-08 | Juan | visible | aprobada |
| S-08 | Capítulo 3 | visible | aprobada |
| S-08 | 16 | visible | aprobada |
| S-08 | Versículo 16. | visible | aprobada |
| S-08 | Resaltado en Amarillo. Guardado. Con nota. | visible | aprobada |
| S-08 | Juan 2 | visible | datos |
| S-08 | Juan 4 | visible | datos |
| S-08 | Juan 3, Reina Valera 1909. Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-08 | Juan, capítulo 3 | etiqueta TalkBack | aprobada |
| S-08 | Capítulo anterior: Juan 2 | etiqueta TalkBack | aprobada |
| S-08 | Capítulo siguiente: Juan 4 | etiqueta TalkBack | aprobada |
| S-08 | Reina Valera 1858 | visible | SPEC |
| S-08 | Juan 3, Reina Valera 1858. Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-08 | No se pudo guardar | visible | SPEC |
| S-08 | Reintentar | visible | aprobada |

#### S-09, S-10: note-editor.html

67 textos: 9 SPEC, 46 aprobada, 12 datos. Además, 8 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-08 | Génesis 1 | visible | datos |
| S-08 | Reina Valera 1909 | visible | SPEC |
| S-08 | Aa | visible | aprobada |
| S-08 | E | visible | datos |
| S-08 | 1 | visible | datos |
| S-08 | Versículo 1. E | visible | datos |
| S-08 | 2 | visible | datos |
| S-08 | Versículo 2. | visible | aprobada |
| S-08 | 3 | visible | datos |
| S-08 | Versículo 3. | visible | aprobada |
| S-08 | 4 | visible | datos |
| S-08 | Versículo 4. | visible | aprobada |
| S-08 | 5 | visible | datos |
| S-08 | Versículo 5. | visible | aprobada |
| S-08 | 6 | visible | datos |
| S-08 | Versículo 6. | visible | aprobada |
| S-08 | 7 | visible | datos |
| S-08 | Versículo 7. | visible | aprobada |
| S-08 | 8 | visible | datos |
| S-08 | Versículo 8. | visible | aprobada |
| S-08 | Leer | visible | aprobada |
| S-08 | Buscar | visible | aprobada |
| S-08 | Charlar | visible | SPEC |
| S-08 | Ajustes | visible | aprobada |
| S-09, S-10 | Nota | visible | aprobada |
| S-09, S-10 | Génesis 1:3 · Reina Valera 1909 | visible | aprobada |
| S-09, S-10 | Tu nota | visible | aprobada |
| S-09, S-10 | Cancelar | visible | aprobada |
| S-09, S-10 | Guardar | visible | aprobada |
| S-08 | Abrir historial y marcadores | etiqueta TalkBack | aprobada |
| S-08 | Génesis 1, Reina Valera 1909. Cambiar libro y capítulo | etiqueta TalkBack | aprobada |
| S-08 | Ajustes de lectura | etiqueta TalkBack | aprobada |
| S-08 | Génesis, capítulo 1 | etiqueta TalkBack | aprobada |
| S-08 | Navegación principal | etiqueta TalkBack | aprobada |
| S-09, S-10 | Tu nota | etiqueta TalkBack | aprobada |
| S-09, S-10 | Escribe tu nota | marcador de posición | aprobada |
| S-09, S-10 | Génesis 1:6 · Reina Valera 1909 | visible | aprobada |
| S-09, S-10 | Quitar nota | visible | aprobada |
| S-09, S-10 | Nota guardada | visible | aprobada |
| S-09, S-10 | ¿Descartar la nota? | visible | aprobada |
| S-09, S-10 | Lo que escribiste no se guardará. | visible | aprobada |
| S-09, S-10 | Seguir editando | visible | aprobada |
| S-09, S-10 | Descartar | visible | aprobada |
| S-08 | No se pudo guardar | visible | SPEC |
| S-08 | Reintentar | visible | aprobada |
| S-09, S-10 | ¿Quitar la nota? | visible | aprobada |
| S-09, S-10 | La nota de Génesis 1:6 se borrará de este dispositivo. No se puede deshacer. | visible | aprobada |
| S-08 | Quitar | visible | aprobada |
| S-08 | Génesis 1:6 | visible | datos |
| S-08 | Copiar versículo | visible | SPEC |
| S-08 | Guardado | visible | aprobada |
| S-08 | Resaltar | visible | SPEC |
| S-08 | Rosa | visible | aprobada |
| S-08 | Amarillo | visible | aprobada |
| S-08 | Verde | visible | aprobada |
| S-08 | Azul | visible | aprobada |
| S-08 | Añadir nota | visible | SPEC |
| S-08 | Tiene una nota | visible | aprobada |
| S-08 | Preguntar a la IA | visible | SPEC |
| S-08 | Buscar pasajes relacionados | visible | SPEC |
| S-08 | Añadir a sermón | visible | SPEC |
| S-08 | Llegará en una próxima versión | visible | aprobada |
| S-08 | Compartir | visible | aprobada |
| S-09, S-10 | ¿Quitar el marcador? | visible | aprobada |
| S-09, S-10 | Génesis 1:6 dejará de estar en Marcadores y notas. | visible | aprobada |
| S-09, S-10 | ¿Quitar el resaltado? | visible | aprobada |
| S-09, S-10 | Génesis 1:6 dejará de estar resaltado en Rosa. | visible | aprobada |

#### S-11: buscar.html

66 textos: 4 SPEC, 47 aprobada, 15 datos. Además, 13 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-11 | Buscar | visible | aprobada |
| S-11 | Reina Valera 1909 | visible | SPEC |
| S-11 | Busca por significado | visible | aprobada |
| S-11 | Escribe una idea, como «El perdón de los enemigos», una referencia, como «Juan 3:16», o unas palabras exactas. | visible | aprobada |
| S-11 | Leer | visible | aprobada |
| S-11 | Charlar | visible | SPEC |
| S-11 | Ajustes | visible | aprobada |
| S-11 | Buscar | etiqueta TalkBack | aprobada |
| S-11 | Busca una idea, una referencia o unas palabras | marcador de posición | aprobada |
| S-11 | Navegación principal | etiqueta TalkBack | aprobada |
| S-11 | Coincidencias exactas | visible | aprobada |
| S-11 | Génesis 1:3 | visible | datos |
| S-11 | fué la luz | visible | datos |
| S-11 | . | visible | datos |
| S-11 | coincidencia exacta | visible | SPEC |
| S-11 | Abrir capítulo | visible | aprobada |
| S-11 | Por significado | visible | aprobada |
| S-11 | Preparando la búsqueda… | visible | aprobada |
| S-11 | Borrar búsqueda | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Génesis 1:3 | etiqueta TalkBack | aprobada |
| S-11 | Buscando… | visible | aprobada |
| S-11 | Salmos 23:1 | visible | datos |
| S-11 | Muy relevante | visible | aprobada |
| S-11 | Salmos 23:2 | visible | datos |
| S-11 | Relevante | visible | aprobada |
| S-11 | Salmos 23:3 | visible | datos |
| S-11 | Salmos 23:4 | visible | datos |
| S-11 | Salmos 23:6 | visible | datos |
| S-11 | Posible | visible | aprobada |
| S-11 | Salmos 23:5 | visible | datos |
| S-11 | Juan 3:16 | visible | datos |
| S-11 | Se muestran hasta 15 resultados. Puedes cambiarlo en Ajustes > Buscar. | visible | aprobada |
| S-11 | Ajustes de búsqueda | visible | aprobada |
| S-11 | 7 resultados | visible | aprobada |
| S-11 | Abrir capítulo, Salmos 23:1 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Salmos 23:2 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Salmos 23:3 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Salmos 23:4 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Salmos 23:6 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Salmos 23:5 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Juan 3:16 | etiqueta TalkBack | aprobada |
| S-11 | Génesis 1:4 | visible | datos |
| S-11 | Génesis 1:5 | visible | datos |
| S-11 | Génesis 1:2 | visible | datos |
| S-11 | Génesis 1:1 | visible | datos |
| S-11 | 1 coincidencia exacta | visible | aprobada |
| S-11 | Abrir capítulo, Génesis 1:4 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Génesis 1:5 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Génesis 1:2 | etiqueta TalkBack | aprobada |
| S-11 | Abrir capítulo, Génesis 1:1 | etiqueta TalkBack | aprobada |
| S-11 | Ir a Juan 3:16 | visible | aprobada |
| S-11 | Relacionados con Juan 3:16 | visible | aprobada |
| S-11 | Mateo 1:1 | visible | datos |
| S-11 | 2 resultados | visible | aprobada |
| S-11 | Abrir capítulo, Mateo 1:1 | etiqueta TalkBack | aprobada |
| S-11 | 3 resultados | visible | aprobada |
| S-11 | No se encontraron pasajes | visible | aprobada |
| S-11 | Prueba con otras palabras o con una referencia, como «Juan 3:16». | visible | aprobada |
| S-11 | La búsqueda no está disponible | visible | SPEC |
| S-11 | Puedes seguir leyendo. Las coincidencias exactas siguen funcionando. | visible | aprobada |
| S-11 | Ir a Leer | visible | aprobada |
| S-11 | Reintentar | visible | aprobada |
| S-11 | Búsqueda por significado | visible | aprobada |
| S-11 | Para buscar por significado en Reina Valera 1909 hace falta descargar un archivo de unos 12 MB, una sola vez. Mientras tanto puedes leer y buscar coincidencias exactas. | visible | aprobada |
| S-11 | Conectado a Wi-Fi | visible | aprobada |
| S-11 | Descargar | visible | aprobada |

#### S-12: vector-download.html

74 textos: 4 SPEC, 53 aprobada, 17 datos. Además, 6 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-12 | Buscar | visible | aprobada |
| S-12 | Reina Valera 1909 | visible | SPEC |
| S-12 | Búsqueda por significado | visible | aprobada |
| S-12 | Para buscar por significado en Reina Valera 1909 hace falta descargar un archivo de unos 12 MB, una sola vez. Mientras tanto puedes leer y buscar coincidencias exactas. | visible | aprobada |
| S-12 | Conectado a Wi-Fi | visible | aprobada |
| S-12 | Descargar | visible | aprobada |
| S-12 | Coincidencias exactas | visible | aprobada |
| S-12 | Génesis 1:3 | visible | datos |
| S-12 | fué la luz | visible | datos |
| S-12 | . | visible | datos |
| S-12 | coincidencia exacta | visible | SPEC |
| S-12 | Abrir capítulo | visible | aprobada |
| S-12 | Leer | visible | aprobada |
| S-12 | Charlar | visible | SPEC |
| S-12 | Ajustes | visible | aprobada |
| S-12 | Buscar | etiqueta TalkBack | aprobada |
| S-12 | Busca una idea, una referencia o unas palabras | marcador de posición | aprobada |
| S-12 | Borrar búsqueda | etiqueta TalkBack | aprobada |
| S-12 | Abrir capítulo, Génesis 1:3 | etiqueta TalkBack | aprobada |
| S-12 | Navegación principal | etiqueta TalkBack | aprobada |
| S-12 | Estás usando datos móviles. La descarga usa unos 12 MB de tu plan. | visible | aprobada |
| S-12 | Descargar con datos móviles | visible | aprobada |
| S-12 | Sin conexión. Conéctate a internet para descargar. | visible | aprobada |
| S-12 | Reina Valera 1858 | visible | SPEC |
| S-12 | Para buscar por significado en Reina Valera 1858 hace falta descargar un archivo de unos 3 MB, una sola vez. Mientras tanto puedes leer y buscar coincidencias exactas. | visible | aprobada |
| S-12 | Mateo 1:2 | visible | datos |
| S-12 | Abraham | visible | datos |
| S-12 | engendró | visible | datos |
| S-12 | á Isaac: é Isaac | visible | datos |
| S-12 | á Jacob: y Jacob | visible | datos |
| S-12 | á Júdas y á sus hermanos: | visible | datos |
| S-12 | Mateo 1:3 | visible | datos |
| S-12 | Y Júdas | visible | datos |
| S-12 | á Esrom: y Esrom | visible | datos |
| S-12 | á Aram: | visible | datos |
| S-12 | Abrir capítulo, Mateo 1:2 | etiqueta TalkBack | aprobada |
| S-12 | Abrir capítulo, Mateo 1:3 | etiqueta TalkBack | aprobada |
| S-12 | Descargando la búsqueda por significado | visible | aprobada |
| S-12 | 4,8 MB de 12 MB · 40 % | visible | aprobada |
| S-12 | Pausar | visible | aprobada |
| S-12 | Cancelar | visible | aprobada |
| S-12 | Descarga de la búsqueda por significado, 40 % | visible | aprobada |
| S-12 | Descarga de la búsqueda por significado | etiqueta TalkBack | aprobada |
| S-12 | En pausa · 4,8 MB de 12 MB | visible | aprobada |
| S-12 | Reanudar | visible | aprobada |
| S-12 | Descarga en pausa | visible | aprobada |
| S-12 | Comprobando el archivo… | visible | aprobada |
| S-12 | Comprobación del archivo | etiqueta TalkBack | aprobada |
| S-12 | Búsqueda por significado lista | visible | aprobada |
| S-12 | Ya puedes buscar por significado en Reina Valera 1909. | visible | aprobada |
| S-12 | Muy relevante | visible | aprobada |
| S-12 | Por significado | visible | aprobada |
| S-12 | Génesis 1:4 | visible | datos |
| S-12 | Relevante | visible | aprobada |
| S-12 | Génesis 1:5 | visible | datos |
| S-12 | Génesis 1:2 | visible | datos |
| S-12 | Posible | visible | aprobada |
| S-12 | Génesis 1:1 | visible | datos |
| S-12 | Cerrar aviso | etiqueta TalkBack | aprobada |
| S-12 | Abrir capítulo, Génesis 1:4 | etiqueta TalkBack | aprobada |
| S-12 | Abrir capítulo, Génesis 1:5 | etiqueta TalkBack | aprobada |
| S-12 | Abrir capítulo, Génesis 1:2 | etiqueta TalkBack | aprobada |
| S-12 | Abrir capítulo, Génesis 1:1 | etiqueta TalkBack | aprobada |
| S-12 | La descarga se interrumpió | visible | aprobada |
| S-12 | Motivo: se perdió la conexión. | visible | aprobada |
| S-12 | Puedes seguir leyendo y buscar coincidencias exactas. | visible | aprobada |
| S-12 | La descarga se interrumpió. Motivo: se perdió la conexión. | visible | aprobada |
| S-12 | No se pudo descargar | visible | aprobada |
| S-12 | Motivo: no hay espacio suficiente en el dispositivo. | visible | aprobada |
| S-12 | Reintentar | visible | aprobada |
| S-12 | No se pudo descargar. Motivo: no hay espacio suficiente en el dispositivo. | visible | aprobada |
| S-12 | El archivo no es válido | visible | aprobada |
| S-12 | Motivo: el archivo no corresponde a esta versión de la app y se descartó. | visible | aprobada |
| S-12 | El archivo no es válido. Motivo: el archivo no corresponde a esta versión de la app y se descartó. | visible | aprobada |

#### S-13, S-14: charlar.html

60 textos: 3 SPEC, 44 aprobada, 13 datos. Además, 2 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-13 | Charlar | visible | SPEC |
| S-13 | Reina Valera 1909 | visible | SPEC |
| S-14 | Pregunta sobre la Biblia | visible | aprobada |
| S-14 | La IA responde con versículos de Reina Valera 1909 que la app comprueba. Las citas comprobadas llevan la marca «Verificada». | visible | aprobada |
| S-14 | Antes de preguntar | visible | aprobada |
| S-14 | Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA elegido en Ajustes > IA. Este aviso también está en Ajustes > IA. | visible | aprobada |
| S-14 | Entendido | visible | aprobada |
| S-13 | Leer | visible | aprobada |
| S-13 | Buscar | visible | aprobada |
| S-13 | Ajustes | visible | aprobada |
| S-13 | Abrir chats guardados | etiqueta TalkBack | aprobada |
| S-13 | Conversación | etiqueta TalkBack | aprobada |
| S-13 | Pregunta | etiqueta TalkBack | aprobada |
| S-13 | Escribe tu pregunta sobre la Biblia | marcador de posición | aprobada |
| S-13 | Enviar pregunta | etiqueta TalkBack | aprobada |
| S-13 | Navegación principal | etiqueta TalkBack | aprobada |
| S-13 | Juan 3:16 | visible | datos |
| S-13 | ¿Qué enseña la Biblia sobre la fe y las obras? | visible | datos |
| S-13 | Buscando versículos y esperando la respuesta… | visible | aprobada |
| S-13 | Análisis bíblico | visible | SPEC |
| S-13 | La Biblia enseña que la salvación es un regalo de Dios que se recibe por la fe, y que las obras son el fruto de esa fe, no su precio. | visible | datos |
| S-13 | Cita, Efesios 2:8. | visible | aprobada |
| S-13 | 8 | visible | datos |
| S-13 | Versículo 8. | visible | aprobada |
| S-13 | Efesios 2:8 | visible | datos |
| S-13 | Verificada | visible | aprobada |
| S-13 | Pablo añade que nadie puede presumir de haber ganado la salvación, y que los creyentes fueron creados para hacer el bien. | visible | datos |
| S-13 | Efesios 2:9-10 | visible | datos |
| S-13 | Cita, Santiago 2:17. | visible | aprobada |
| S-13 | 17 | visible | aprobada |
| S-13 | Versículo 17. | visible | aprobada |
| S-13 | Santiago 2:17 | visible | datos |
| S-13 | Santiago habla de una fe que solo se dice y no se ve en la vida. Romanos, por su parte, insiste en que la justificación viene por la fe. | visible | datos |
| S-13 | Romanos 3:28 | visible | datos |
| S-13 | Interpretación | visible | aprobada |
| S-13 | Muchos lectores entienden que Pablo explica cómo se recibe la salvación y que Santiago muestra cómo se reconoce una fe viva. Así, los dos textos se complementan. | visible | datos |
| S-13 | Tradiciones | visible | aprobada |
| S-13 | Las tradiciones cristianas no coinciden en cómo se relacionan la fe y las obras en la justificación. Esta respuesta no presenta ninguna de esas posturas como enseñanza universal de la Biblia. | visible | datos |
| S-13 | Respuesta lista | visible | aprobada |
| S-13 | Efesios 2:8, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-13 | Efesios 2:9-10, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-13 | Santiago 2:17, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-13 | Romanos 3:28, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-13 | Acciones de la respuesta | etiqueta TalkBack | aprobada |
| S-13 | Pablo trata el mismo tema en Gálatas 2. | visible | datos |
| S-13 | Se omitieron 2 citas que no pudieron verificarse | visible | aprobada |
| S-13 | Detalles | visible | aprobada |
| S-13 | Ocultar detalles | visible | aprobada |
| S-13 | La IA citó 2 versículos que no estaban entre los que la app le envió. Para que no veas citas inventadas, solo se muestran como enlace las citas comprobadas. | visible | aprobada |
| S-13 | No se pudo obtener la respuesta | visible | aprobada |
| S-13 | Motivo: no hay conexión a internet. | visible | aprobada |
| S-13 | Tu pregunta sigue aquí. Conéctate y vuelve a intentarlo. | visible | aprobada |
| S-13 | Reintentar | visible | aprobada |
| S-13 | Motivo: el proveedor de IA rechazó la clave. | visible | aprobada |
| S-13 | Revisa la clave en Ajustes > IA. Tu pregunta sigue aquí. | visible | aprobada |
| S-13 | Abrir ajustes de IA | visible | aprobada |
| S-13 | Motivo: se alcanzó el límite de uso del proveedor de IA. | visible | aprobada |
| S-13 | Espera unos minutos y vuelve a intentarlo. Tu pregunta sigue aquí. | visible | aprobada |
| S-13 | Motivo: el proveedor de IA no respondió a tiempo. | visible | aprobada |
| S-13 | Tu pregunta sigue aquí. Puedes volver a intentarlo. | visible | aprobada |

#### S-15: citation-preview.html

42 textos: 3 SPEC, 27 aprobada, 12 datos. Además, 4 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-15 | Charlar | visible | SPEC |
| S-15 | Reina Valera 1909 | visible | SPEC |
| S-15 | ¿Qué enseña la Biblia sobre la fe y las obras? | visible | datos |
| S-15 | Análisis bíblico | visible | SPEC |
| S-15 | La Biblia enseña que la salvación es un regalo de Dios que se recibe por la fe, y que las obras son el fruto de esa fe, no su precio. | visible | datos |
| S-15 | Cita, Efesios 2:8. | visible | aprobada |
| S-15 | 8 | visible | datos |
| S-15 | Versículo 8. | visible | aprobada |
| S-15 | Efesios 2:8 | visible | datos |
| S-15 | Verificada | visible | aprobada |
| S-15 | Pablo añade que nadie puede presumir de haber ganado la salvación, y que los creyentes fueron creados para hacer el bien. | visible | datos |
| S-15 | Efesios 2:9-10 | visible | datos |
| S-15 | Cita, Santiago 2:17. | visible | aprobada |
| S-15 | 17 | visible | aprobada |
| S-15 | Versículo 17. | visible | aprobada |
| S-15 | Santiago 2:17 | visible | datos |
| S-15 | Santiago habla de una fe que solo se dice y no se ve en la vida. Romanos, por su parte, insiste en que la justificación viene por la fe. | visible | datos |
| S-15 | Romanos 3:28 | visible | datos |
| S-15 | Interpretación | visible | aprobada |
| S-15 | Muchos lectores entienden que Pablo explica cómo se recibe la salvación y que Santiago muestra cómo se reconoce una fe viva. Así, los dos textos se complementan. | visible | datos |
| S-15 | Tradiciones | visible | aprobada |
| S-15 | Las tradiciones cristianas no coinciden en cómo se relacionan la fe y las obras en la justificación. Esta respuesta no presenta ninguna de esas posturas como enseñanza universal de la Biblia. | visible | datos |
| S-15 | Leer | visible | aprobada |
| S-15 | Buscar | visible | aprobada |
| S-15 | Ajustes | visible | aprobada |
| S-15 | Abrir chats guardados | etiqueta TalkBack | aprobada |
| S-15 | Conversación | etiqueta TalkBack | aprobada |
| S-15 | Efesios 2:8, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-15 | Efesios 2:9-10, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-15 | Santiago 2:17, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-15 | Romanos 3:28, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-15 | Acciones de la respuesta | etiqueta TalkBack | aprobada |
| S-15 | Pregunta | etiqueta TalkBack | aprobada |
| S-15 | Escribe tu pregunta sobre la Biblia | marcador de posición | aprobada |
| S-15 | Enviar pregunta | etiqueta TalkBack | aprobada |
| S-15 | Navegación principal | etiqueta TalkBack | aprobada |
| S-15 | Abrir capítulo | visible | aprobada |
| S-15 | Cerrar vista previa | etiqueta TalkBack | aprobada |
| S-15 | 9 | visible | datos |
| S-15 | Versículo 9. | visible | aprobada |
| S-15 | 10 | visible | aprobada |
| S-15 | Versículo 10. | visible | aprobada |

#### S-16: saved-chats.html

42 textos: 3 SPEC, 33 aprobada, 6 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-16 | Charlar | visible | SPEC |
| S-16 | Leer | visible | aprobada |
| S-16 | Buscar | visible | aprobada |
| S-16 | Ajustes | visible | aprobada |
| S-16 | Chats guardados | visible | aprobada |
| S-16 | Nuevo chat | visible | aprobada |
| S-16 | Hoy | visible | aprobada |
| S-16 | Chat abierto. | visible | aprobada |
| S-16 | ¿Qué enseña la Biblia sobre la fe y las obras? | visible | datos |
| S-16 | 10:42 | visible | datos |
| S-16 | Ayer | visible | aprobada |
| S-16 | El perdón de los enemigos | visible | datos |
| S-16 | 19:15 | visible | datos |
| S-16 | Esta semana | visible | aprobada |
| S-16 | ¿Qué significa nacer de nuevo? | visible | datos |
| S-16 | lun 08:30 | visible | datos |
| S-16 | Guardar historial | visible | SPEC |
| S-16 | Guarda tus chats en este dispositivo. | visible | aprobada |
| S-16 | Borrar todo | visible | SPEC |
| S-16 | Navegación principal | etiqueta TalkBack | aprobada |
| S-16 | Cerrar | etiqueta TalkBack | aprobada |
| S-16 | Opciones de ¿Qué enseña la Biblia sobre la fe y las obras? | etiqueta TalkBack | aprobada |
| S-16 | Opciones de El perdón de los enemigos | etiqueta TalkBack | aprobada |
| S-16 | Opciones de ¿Qué significa nacer de nuevo? | etiqueta TalkBack | aprobada |
| S-16 | Cambiar nombre | visible | aprobada |
| S-16 | Borrar | visible | aprobada |
| S-16 | Opciones del chat | etiqueta TalkBack | aprobada |
| S-16 | ¿Borrar este chat? | visible | aprobada |
| S-16 | «El perdón de los enemigos» se borrará de este dispositivo. No se puede deshacer. | visible | aprobada |
| S-16 | Cancelar | visible | aprobada |
| S-16 | Chat borrado | visible | aprobada |
| S-16 | ¿Borrar todos los chats? | visible | aprobada |
| S-16 | Se borrarán 2 chats de este dispositivo. No se puede deshacer. | visible | aprobada |
| S-16 | Aún no tienes chats guardados | visible | aprobada |
| S-16 | Tus preguntas en Charlar aparecerán aquí. | visible | aprobada |
| S-16 | Los chats nuevos no se guardarán. | visible | aprobada |
| S-16 | No se pudo borrar | visible | aprobada |
| S-16 | Reintentar | visible | aprobada |
| S-16 | Nombre del chat | visible | aprobada |
| S-16 | Nombre del chat | etiqueta TalkBack | aprobada |
| S-16 | Guardar nombre | etiqueta TalkBack | aprobada |
| S-16 | Cancelar | etiqueta TalkBack | aprobada |

#### S-18: settings-versions.html

26 textos: 5 SPEC, 19 aprobada, 2 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-18 | Versiones | visible | aprobada |
| S-18 | Versión de la Biblia | visible | aprobada |
| S-18 | Reina Valera Gómez 2004 | visible | SPEC |
| S-18 | Biblia completa | visible | aprobada |
| S-18 | Gratis solo para uso sin fines de lucro; la app debe seguir siendo gratuita (texto de la licencia, aprobada) | visible | datos |
| S-18 | Búsqueda por significado: lista | visible | aprobada |
| S-18 | Reina Valera 1909 | visible | SPEC |
| S-18 | Dominio público (texto de la licencia, aprobada) | visible | datos |
| S-18 | Reina Valera 1858 | visible | SPEC |
| S-18 | Solo Nuevo Testamento | visible | aprobada |
| S-18 | Búsqueda por significado: requiere descarga | visible | aprobada |
| S-18 | Leer | visible | aprobada |
| S-18 | Buscar | visible | aprobada |
| S-18 | Charlar | visible | SPEC |
| S-18 | Ajustes | visible | aprobada |
| S-18 | Volver a Ajustes | etiqueta TalkBack | aprobada |
| S-18 | Navegación principal | etiqueta TalkBack | aprobada |
| S-18 | Cargando… | visible | aprobada |
| S-18 | Ahora lees en Reina Valera Gómez 2004 | visible | aprobada |
| S-18 | Reina Valera 1858 contiene solo el Nuevo Testamento. Los selectores de libros mostrarán solo sus 27 libros. | visible | aprobada |
| S-18 | Tu lectura pasará a Mateo 1. | visible | aprobada |
| S-18 | Cancelar | visible | aprobada |
| S-18 | Usar Reina Valera 1858 | visible | aprobada |
| S-18 | Ver la descarga | visible | aprobada |
| S-18 | No se pudo cargar esta versión | visible | SPEC |
| S-18 | Reintentar | visible | aprobada |
| S-18 | No se pudieron cargar las versiones | visible | aprobada |
| S-18 | Inténtalo de nuevo. | visible | aprobada |

#### S-19: settings-reading.html

31 textos: 2 SPEC, 25 aprobada, 4 datos. Además, 2 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-19 | Lectura | visible | aprobada |
| S-19 | Tema | visible | aprobada |
| S-19 | Aa | visible | aprobada |
| S-19 | Claro | visible | aprobada |
| S-19 | Oscuro | visible | aprobada |
| S-19 | Sepia | visible | aprobada |
| S-19 | Tamaño de letra | visible | aprobada |
| S-19 | A− | visible | aprobada |
| S-19 | Paso 4 de 7 | visible | aprobada |
| S-19 | A+ | visible | aprobada |
| S-19 | Interlineado | visible | aprobada |
| S-19 | Ajustado | visible | aprobada |
| S-19 | Normal | visible | aprobada |
| S-19 | Amplio | visible | aprobada |
| S-19 | Vista previa | visible | aprobada |
| S-19 | Génesis 1:1-2 · Reina Valera 1909 | visible | aprobada |
| S-19 | E | visible | datos |
| S-19 | 1 | visible | datos |
| S-19 | Versículo 1. E | visible | datos |
| S-19 | 2 | visible | datos |
| S-19 | Versículo 2. | visible | aprobada |
| S-19 | Leer | visible | aprobada |
| S-19 | Buscar | visible | aprobada |
| S-19 | Charlar | visible | SPEC |
| S-19 | Ajustes | visible | aprobada |
| S-19 | Volver a Ajustes | etiqueta TalkBack | aprobada |
| S-19 | Volver al lector | etiqueta TalkBack (atrás cuando se abre desde Aa) | aprobada |
| S-19 | Reducir la letra | etiqueta TalkBack | aprobada |
| S-19 | Aumentar la letra | etiqueta TalkBack | aprobada |
| S-19 | Navegación principal | etiqueta TalkBack | aprobada |
| S-19 | No se pudo guardar | visible | SPEC |
| S-19 | Reintentar | visible | aprobada |

#### S-21: settings-ai.html

34 textos: 5 SPEC, 29 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-21 | IA | visible | aprobada |
| S-21 | Proveedor | visible | aprobada |
| S-21 | DeepSeek | visible | SPEC |
| S-21 | OpenAI | visible | SPEC |
| S-21 | Google Gemini | visible | SPEC |
| S-21 | Anthropic Claude | visible | SPEC |
| S-21 | Usando la clave incluida | visible | aprobada |
| S-21 | Tu clave de API | visible | aprobada |
| S-21 | Guardar clave | visible | aprobada |
| S-21 | Tu clave se guarda cifrada en este dispositivo | visible | aprobada |
| S-21 | y nunca aparece en los chats ni en los registros. | visible | aprobada |
| S-21 | Al preguntar, se envían tu pregunta y los versículos encontrados a DeepSeek. | visible | aprobada |
| S-21 | Leer | visible | aprobada |
| S-21 | Buscar | visible | aprobada |
| S-21 | Charlar | visible | SPEC |
| S-21 | Ajustes | visible | aprobada |
| S-21 | Volver a Ajustes | etiqueta TalkBack | aprobada |
| S-21 | Volver a Charlar | etiqueta TalkBack | aprobada |
| S-21 | Revisa tu clave. | visible | aprobada |
| S-21 | Se borrará tu clave de este dispositivo. Este proveedor necesita tu clave. | visible | aprobada |
| S-21 | Tu clave de API | etiqueta TalkBack | aprobada |
| S-21 | Déjalo vacío para usar la clave incluida | marcador de posición | aprobada |
| S-21 | Escribe tu clave de API | marcador de posición | aprobada |
| S-21 | Mostrar clave | etiqueta TalkBack | aprobada |
| S-21 | Navegación principal | etiqueta TalkBack | aprobada |
| S-21 | Este proveedor necesita tu clave | visible | aprobada |
| S-21 | Al preguntar, se envían tu pregunta y los versículos encontrados a Google Gemini. | visible | aprobada |
| S-21 | Ahora usas Google Gemini | visible | aprobada |
| S-21 | Ocultar clave | etiqueta TalkBack | aprobada |
| S-21 | Usando tu clave | visible | aprobada |
| S-21 | Quitar mi clave | visible | aprobada |
| S-21 | Escribe una clave nueva para reemplazarla | marcador de posición | aprobada |
| S-21 | ¿Quitar tu clave? | visible | aprobada |
| S-21 | Se borrará tu clave de este dispositivo y se usará la clave incluida. | visible | aprobada |
| S-21 | Cancelar | visible | aprobada |
| S-21 | Quitar | visible | aprobada |
| S-21 | El proveedor rechazó la clave | visible | aprobada |
| S-21 | Revisa tu clave o vuelve a la clave incluida. | visible | aprobada |

#### S-22: settings-privacy.html

25 textos: 3 SPEC, 22 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-22 | Privacidad | visible | aprobada |
| S-22 | Tus datos | visible | aprobada |
| S-22 | Tus marcadores, resaltados, notas, chats y ajustes se guardan solo en este dispositivo. | visible | aprobada |
| S-22 | No necesitas una cuenta. | visible | aprobada |
| S-22 | Al preguntar en Charlar, solo se envían tu pregunta y el texto de los versículos encontrados al proveedor que elegiste. | visible | aprobada |
| S-22 | Tus búsquedas no salen del dispositivo. | visible | aprobada |
| S-22 | Chats | visible | aprobada |
| S-22 | Guardar historial | visible | SPEC |
| S-22 | Guarda tus chats en este dispositivo. | visible | aprobada |
| S-22 | Borrar todo | visible | SPEC |
| S-22 | Borra los 3 chats guardados. | visible | aprobada |
| S-22 | Leer | visible | aprobada |
| S-22 | Buscar | visible | aprobada |
| S-22 | Charlar | visible | SPEC |
| S-22 | Ajustes | visible | aprobada |
| S-22 | Volver a Ajustes | etiqueta TalkBack | aprobada |
| S-22 | Navegación principal | etiqueta TalkBack | aprobada |
| S-22 | Los chats nuevos no se guardarán. | visible | aprobada |
| S-22 | ¿Borrar todos los chats? | visible | aprobada |
| S-22 | Se borrarán 3 chats de este dispositivo. No se puede deshacer. | visible | aprobada |
| S-22 | Cancelar | visible | aprobada |
| S-22 | No hay chats guardados | visible | aprobada |
| S-22 | Se borraron todos los chats | visible | aprobada |
| S-22 | No se pudo borrar | visible | aprobada |
| S-22 | Reintentar | visible | aprobada |

#### S-24: answer-sheet.html

46 textos: 3 SPEC, 30 aprobada, 13 datos. Además, 2 textos de versículos de la Biblia (datos, copiados de las filas verbatim de la fuente `bible/` a través de la matriz `BIBLE` de la maqueta) no se listan.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-24 | Charlar | visible | SPEC |
| S-24 | Reina Valera 1909 | visible | SPEC |
| S-24 | ¿Qué enseña la Biblia sobre la fe y las obras? | visible | datos |
| S-24 | Análisis bíblico | visible | SPEC |
| S-24 | La Biblia enseña que la salvación es un regalo de Dios que se recibe por la fe, y que las obras son el fruto de esa fe, no su precio. | visible | datos |
| S-24 | Cita, Efesios 2:8. | visible | aprobada |
| S-24 | 8 | visible | datos |
| S-24 | Versículo 8. | visible | aprobada |
| S-24 | Efesios 2:8 | visible | datos |
| S-24 | Verificada | visible | aprobada |
| S-24 | Pablo añade que nadie puede presumir de haber ganado la salvación, y que los creyentes fueron creados para hacer el bien. | visible | datos |
| S-24 | Efesios 2:9-10 | visible | datos |
| S-24 | Cita, Santiago 2:17. | visible | aprobada |
| S-24 | 17 | visible | aprobada |
| S-24 | Versículo 17. | visible | aprobada |
| S-24 | Santiago 2:17 | visible | datos |
| S-24 | Santiago habla de una fe que solo se dice y no se ve en la vida. Romanos, por su parte, insiste en que la justificación viene por la fe. | visible | datos |
| S-24 | Romanos 3:28 | visible | datos |
| S-24 | Interpretación | visible | aprobada |
| S-24 | Muchos lectores entienden que Pablo explica cómo se recibe la salvación y que Santiago muestra cómo se reconoce una fe viva. Así, los dos textos se complementan. | visible | datos |
| S-24 | Tradiciones | visible | aprobada |
| S-24 | Las tradiciones cristianas no coinciden en cómo se relacionan la fe y las obras en la justificación. Esta respuesta no presenta ninguna de esas posturas como enseñanza universal de la Biblia. | visible | datos |
| S-24 | Leer | visible | aprobada |
| S-24 | Buscar | visible | aprobada |
| S-24 | Ajustes | visible | aprobada |
| S-24 | Respuesta | visible | aprobada |
| S-24 | Análisis bíblico · Reina Valera 1909 | visible | aprobada |
| S-24 | Pregunta: ¿Qué enseña la Biblia sobre la fe y las obras? | visible | datos |
| S-24 | Copiar | visible | aprobada |
| S-24 | Compartir | visible | aprobada |
| S-24 | Guardar | visible | aprobada |
| S-24 | Abrir chats guardados | etiqueta TalkBack | aprobada |
| S-24 | Conversación | etiqueta TalkBack | aprobada |
| S-24 | Efesios 2:8, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-24 | Efesios 2:9-10, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-24 | Santiago 2:17, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-24 | Romanos 3:28, Verificada. Ver vista previa | etiqueta TalkBack | aprobada |
| S-24 | Acciones de la respuesta | etiqueta TalkBack | aprobada |
| S-24 | Pregunta | etiqueta TalkBack | aprobada |
| S-24 | Escribe tu pregunta sobre la Biblia | marcador de posición | aprobada |
| S-24 | Enviar pregunta | etiqueta TalkBack | aprobada |
| S-24 | Navegación principal | etiqueta TalkBack | aprobada |
| S-24 | Cerrar | etiqueta TalkBack | aprobada |
| S-24 | ¿Qué enseña la Biblia sobre la fe y las obras? La Biblia enseña que la salvación es un regalo de Dios que se recibe por la fe, y que las obras son el fruto de esa fe, no su precio. Porque por gracia sois salvos por la fe; y esto no de vosotros, pues es don de Dios: Efesios 2:8 (RV 1909) Pablo añade que nadie puede presumir de haber ganado la salvación, y que los creyentes fueron creados para hacer el bien. (Efesios 2:9-10, RV 1909) Así también la fe, si no tuviere obras, es muerta en sí misma. Santiago 2:17 (RV 1909) Santiago habla de una fe que solo se dice y no se ve en la vida. Romanos, por su parte, insiste en que la justificación viene por la fe. (Romanos 3:28, RV 1909) Interpretación Muchos lectores entienden que Pablo explica cómo se recibe la salvación y que Santiago muestra cómo se reconoce una fe viva. Así, los dos textos se complementan. Tradiciones: Las tradiciones cristianas no coinciden en cómo se relacionan la fe y las obras en la justificación. Esta respuesta no presenta ninguna de esas posturas como enseñanza universal de la Biblia. Análisis bíblico · Evangeliza | visible | datos |
| S-24 | Respuesta copiada | visible | aprobada |
| S-24 | Respuesta guardada | visible | aprobada |

#### Textos solo de la app

Cinco textos de TalkBack que los requisitos A-5, A-6 y A-9 nombran y que las maquetas no dibujan ni exponen en ningún estado. Cuentan aparte de los 17 archivos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-04 | lectura actual (sufijo oculto de la fila actual: ", lectura actual") | etiqueta TalkBack | aprobada |
| S-21 | N caracteres (la clave enmascarada se anuncia con su longitud) | etiqueta TalkBack | aprobada |
| S-02 | Abrir menú del versículo (acción personalizada) | etiqueta TalkBack | aprobada |
| S-08 | Añadir a la selección (acción personalizada) | etiqueta TalkBack | aprobada |
| S-08 | Quitar de la selección (acción personalizada) | etiqueta TalkBack | aprobada |

### Reglas de redacción (TASK-040)

These rules are derived from what the 17 mockups already do. Where the mockups disagree, the inconsistency is listed after the rules, with the default applied.

- Sentence case for every title, label, button and tab ("Coincidencias exactas", "Chats guardados", "Licencias y acerca de"). Proper names keep their capitals (Reina Valera 1909, DeepSeek, Google Gemini, Biblia).
- No exclamation marks and no "¡": a grep of the 14 files found none.
- Questions only in dialog titles, with "¿" and "?" ("¿Quitar la nota?", "¿Borrar este chat?").
- A status that is one transient state ends with the ellipsis character U+2026, never three dots ("Cargando…", "Buscando…", "Guardando…", "Comprobando el archivo…", "Preparando la búsqueda…"). A named step in a step list ("Copiando el texto", "Preparando el índice") and the title of an active download ("Descargando la búsqueda por significado") have no ellipsis, because the progress line shows that they are running.
- Full sentences in subtitles and bodies end with a period ("Guarda tus chats en este dispositivo."). Fragments, titles, buttons, labels, one-line status lines and snackbars have no final period ("Tiene una nota", "Reintentar", "Este proveedor necesita tu clave", "Ahora usas Google Gemini", "El archivo no es válido"). The subtitle "Selecciona versículos seguidos para añadir una nota" is a sentence and gets its period in TASK-041, like S-22 (Y-11).
- Imperatives use "tú": "Elige", "Toca", "Escribe", "Revisa", "Conéctate", "Prueba". Buttons are infinitives ("Guardar", "Descargar", "Reintentar", "Quitar", "Borrar").
- Retry is always "Reintentar". "Reanudar" is only for a paused or interrupted download, which continues from the partial file.
- Dismissing a choice is "Cancelar". Closing a view or a card is "Cerrar" followed by its object without an article (Y-8). Back to a parent screen is "Volver a" plus the destination ("Volver a Ajustes", "Volver a los libros").
- Destructive buttons name the action ("Quitar", "Borrar", "Borrar todo", "Descartar"), never "Aceptar" or "Sí".
- An error that reports a failed operation names it in the past tense with "No se pudo…" (FR-009 and FR-012 set this pattern), followed by the reason as "Motivo: …" where a reason is known (FR-046); "No se pudo borrar" has no reason line because the operation gives none. A rejected input or a missing prerequisite states the fact instead: "El proveedor rechazó la clave", "El archivo no es válido" (with its Motivo), "Este proveedor necesita tu clave".
- Numbers: decimal comma ("4,8 MB"); a space before units and percent ("12 MB", "40 %", "200 %"); "·" (U+00B7) with spaces as a separator ("Paso 1 de 2 · 35 %", "Génesis 1:3 · Reina Valera 1909").
- References: book, space, chapter, colon, verse; a range with a hyphen-minus and a list with ", " ("Génesis 1:1-3", "Génesis 1:1, 3").
- Quoted examples and user content in sentences use « » ("como «Juan 3:16»", "«<título>» se borrará…").
- Menu paths use " > " ("Ajustes > Buscar").
- The user-facing copy says "búsqueda por significado" and "archivo", never "vectores" or "embeddings" (TASK-037). Technical names (URL, model) are never shown (AC-FR023-01).
- Times follow the device's 12- or 24-hour setting; the mockups use the 12-hour form "9:41 a. m." and the short weekday "lun." (Y-5).

Inconsistencies found in the mockups (to fix in TASK-041 unless the user decides otherwise):

- "Inténtalo de nuevo." appears before the Reintentar button only in reader.html ("Tu posición de lectura no cambió. Inténtalo de nuevo.") and picker.html, and not in history.html or annotations.html. Y-7 removes it where a Reintentar button follows.
- The TalkBack loading labels have no ellipsis ("Cargando Génesis 1" in reader.html, "Cargando libros", "Cargando historial", "Cargando marcadores y notas"), while every visible in-progress text has one. Y-6 adds it.
- Close labels differ: "Cerrar" (history.html, annotations.html, saved-chats.html), "Cerrar menú" (verse-menu.html), "Cerrar el selector" (picker.html) and "Cerrar aviso" (vector-download.html). Y-8 sets the pattern.
- Times differ: history.html uses "9:41 a. m." and "lun.", while saved-chats.html uses "10:42", "19:15" and "lun 08:30" (24-hour, no period). Y-5 aligns saved-chats.html.
- The S-22 Borrar todo subtitle reads "Borra los 3 chats guardados." with a period and "No hay chats guardados" without one. Y-11 adds the period.
- The rename cancel icon in saved-chats.html is labelled only "Cancelar", which is ambiguous next to the dialog button of the same name. Y-8 proposes "Cancelar el cambio de nombre".
- Color names are capitalized inside sentences in the TalkBack and dialog texts ("Resaltado en Rosa.", "dejará de estar resaltado en Rosa."). In running Spanish they are lowercase ("Resaltado en rosa."). Y-15 applies the lowercase form in sentences and keeps the capital for the swatch labels.
- Empty titles use two forms: "Tu historial está vacío" and "Aún no tienes marcadores ni notas" or "Aún no tienes chats guardados". Both read naturally; no change is proposed, and the user may unify them.
- TASK-038 status labels: its "Textos (TASK-038)" table marks "Verificada", "Interpretación" and "Se omitieron 2 citas que no pudieron verificarse" as SPEC. In SPEC.md, "Verificada" appears only in FR-036 (Release 4), FR-022 asks to label interpretations as interpretations without fixing the word, and the dropped-citation note is a recommended design proposal. Under the rule of this section only "Análisis bíblico" (FR-022), "Charlar" and the version name are SPEC. The three strings are aprobada here. The wording does not change: PRODUCT.md says the trust labels (Verificada, Sugerida por IA, Traducido por IA) must not be renamed, so the user confirms them at TASK-042.
- TASK-038 sample answer: the answer paragraphs and the question of S-13, S-15 and S-24 are sample content written for the mockups and count as datos. The verse texts of Efesios 2:8-10 and Santiago 2:17 are datos copied, according to the TASK-038 CHANGELOG entry, from `bible/rv_1909.csv`. `bible/` is not in the repository, so this section cannot check them. TASK-041 or the user compares them with the source before TASK-042.
- The clipboard box of answer-sheet.html ("Portapapeles (maqueta: no se escribe en el sistema)" and the copy text) and the "Modo avión activado" strip are mockup chrome and are not in the inventory.

### Requisitos de accesibilidad (TASK-040)

This list consolidates group J, the Visual system (Contrast, Touch targets, Motion), Mockup conventions (Accessibility in the mockups) and the Accesibilidad subsections of TASK-036, TASK-037 and TASK-039. It is normative for the mockups and for every Release 1 UI Work Item. Each item names the screens it applies to.

- A-1 Touch targets (S-01 to S-24): every interactive element is at least 48x48 dp even when the visual is smaller (icon buttons 40 dp in a 48 dp target, swatches 30 dp in 48 dp), and adjacent targets do not overlap. The only exception is inline verse text (WCAG 2.5.8 inline exception), whose accessible path is the TalkBack custom actions of A-6. Non-interactive marks (ribbon, note dot, chips, relevance bar) are not targets.
- A-2 Contrast (S-01 to S-24): reading text at least 7.0 (AAA), other text at least 4.5 (AA), large text, component boundaries and focus indicators at least 3.0 (group J; Visual system, Contrast). Every pair used is in the Contrast table; the lowest is 4.65 (dark --accent on --hl-y). Disabled controls at opacity .45 are exempt (WCAG 1.4.3) but keep their TalkBack label, and their explanation line is drawn at full opacity. The S-19 theme cards use the pairs of their own theme.
- A-3 Largest font scale (S-01 to S-24): every size is in sp and follows the system font scale. Layouts must survive 200 % (group J), the largest system font scale of Android 14; earlier Android versions offer less. At 200 %: text wraps and is never truncated except the listed clamps (S-06 snippet 2 lines, S-07 snippets 2 and 1 lines, S-16 chat title 2 lines, S-11 pinned row 2 lines), whose full text is one tap away; sheets scroll under a fixed header; dialog buttons stack with the main button on top; grids show fewer columns; card and row actions wrap. The strict audit (`#audit=strict`) is the mockup gate for this from TASK-041 on (Mockup conventions, Audit).
- A-4 Reading text size (S-02, S-08 and S-09 backgrounds, S-19 preview): the 7 reader steps (14 to 30 sp) multiply with the system scale, as in the mockup CSS (--read-size), so the largest reading text is 60 sp. The text reflows with no horizontal scroll, and the decorative initial scales with it (Y-13).
- A-5 Accessible names (S-01 to S-24): every button, tab, row, switch, radio, field and swatch has a visible name or a TalkBack label in Spanish from the copy inventory. Icon-only controls carry a label ("Abrir historial y marcadores", "Borrar búsqueda", "Mostrar clave"). Decorative icons, the app mark and the decorative initial are hidden. No label contains a URL or a model name (AC-FR023-01), and the key text is never announced while masked; TalkBack says "N caracteres" (S-21).
- A-6 Verse numbers (S-02, S-08 header, S-09 reference): the superscript number is hidden from TalkBack and is not selectable or copyable. Each verse is one focusable node whose label starts with "Versículo N." (aprobada; the `.sr` prefix of reader.html), then the verse text verbatim, then the indicators in the order highlight, bookmark, note, selection ("Resaltado en Rosa. Guardado. Con nota. Seleccionado."). With the decorative initial, the hidden prefix carries the first letter so that the first word is read whole. Each verse node has the custom action "Abrir menú del versículo", and while S-08 is open "Añadir a la selección" and "Quitar de la selección" (TASK-036). A range is announced as a reference, for example "Génesis 1:1-3", in the S-08 pane title "Menú del versículo, <referencia>".
- A-7 Citations (S-13, S-15, S-24): each verified citation chip is one button node whose label contains the reference and the word that marks it verified ("Verificada", group F), and that opens S-15. A citation that is not verified is plain text: it is not a link, not a button and not announced as one (FR-020). The dropped-citation note ("Se omitieron N citas que no pudieron verificarse", group F) is read as text, and its details link has its own label. The quoted verse block is read with its reference, and "Interpretación" is a heading (group F). The exact TalkBack wording is fixed in TASK-038 and is in the inventory: "Efesios 2:8, Verificada. Ver vista previa" for each chip, "Cita, Efesios 2:8." for the quote block, "Versículo 8." for each verse number and "Acciones de la respuesta" for the button of S-24. In the mockup "Interpretación" is an h3, as required. "Tradiciones" is a plain label, which is fine because it is a note.
- A-8 Relevance indicator (S-11, and S-12 done when results appear): the bar is aria-hidden and decorative; the word label carries the meaning ("Muy relevante", "Relevante" or "Posible", group E). A result row is one node that reads the reference, the relevance label, "coincidencia exacta" when present, and the verse text. "Abrir capítulo" is a separate node labelled "Abrir capítulo, <referencia>". A row without vectors has no relevance label and reads no placeholder for it.
- A-9 No information by color alone (S-01 to S-24): highlights have names (strip, TalkBack, S-10 body); bookmarks and notes are shapes; the selection is named in the S-08 header and ringed when highlighted; the current item is filled, bold and labelled "lectura actual"; the current tab is underlined and has `aria-current="page"`; switches show the thumb position and a check; radios a dot; the checked theme card a check; stepper dots "Paso N de 7"; relevance words; the exact match a chip with an icon and words; the mobile-data notice an icon and words; errors i-error and words; destructive actions i-trash and words; the verified citation the word "Verificada".
- A-10 Live regions (S-01, S-08, S-09, S-11, S-12, S-16, S-18, S-19, S-21, S-22): snackbars are polite live regions; an error block that replaces the content is an alert (`role="alert"`); progress announces only at 25, 50 and 75 %, then the end or the failure with its reason (S-01, S-12); search announces "Buscando…", "Preparando la búsqueda…" and the result count; S-08 announces "<N> versículos seleccionados"; S-16 announces "Chat borrado"; S-18 announces "Cargando…".
- A-11 Snackbar time (every screen with a snackbar): an error snackbar stays 10 s, and a snackbar with an action stays until it is dismissed while TalkBack is on (WCAG 2.2.1).
- A-12 Focus (S-08, S-09, S-10, S-11, S-16, S-18, S-21, S-22, drawers S-06, S-07): a sheet or drawer moves focus to its pane title; a destructive dialog to Cancelar; the S-18 1858 dialog to its title; on closing, focus returns to the control that opened it. S-11 focuses its field only when the tab opens with no query (W-20). After a deletion focus goes to the next row, or to "Nuevo chat". When S-01 ends, focus moves to the reader.
- A-13 Structure (S-01 to S-24): section headers (`.list-h`) are headings; sheets, drawers and dialogs have pane titles; steps use `aria-current="step"`; the tab bar is a navigation landmark ("Navegación principal").
- A-14 Reduced motion (S-01 to S-24): with reduced motion (Android animator duration scale 0; CSS prefers-reduced-motion in the mockups), slides are instant, fades last 0 ms, and spinners, skeletons, the indeterminate bar and the switch thumb are static.
- A-15 Language (S-01 to S-24): every screen is Spanish (mockups `lang="es"`), so TalkBack uses its Spanish voice. Bible text is read verbatim, with its old spellings.
- A-16 Dynamic color (S-01 to S-24): off (group J), so the accent, the three themes and every ratio in the Contrast table stay as specified.

Verificación en la app (the mockups cannot show these; the UI Work Items check them on a device, and on API 26 in the AC-FR027-02 smoke path):

- Dynamic color stays off on Android 12 and later with a colorful wallpaper.
- TalkBack swipe order and grouping: verse nodes, merged result rows, citation chips, sheet rows, and the custom actions of A-6.
- The real 200 % font scale on Android 14 (non-linear scaling) and the largest display size; the lower maximum on API 26 to 33.
- Reduced motion through the system "remove animations" setting.
- Snackbar persistence and live-region politeness with TalkBack on.
- The masked key: not announced, no IME suggestions, no autofill (S-21).
- How TalkBack reads the uppercase opening words of the 1909 text ("EN el principio", "LIBRO de la generación"): as words, not spelled.
- Switch Access and an external keyboard reach every action.

Problemas conocidos de las maquetas:

- At 200 % the shared tab bar labels run together (noted in the TASK-037 and TASK-039 PRs). The shared `.tab` has `min-width:0` and an 11 sp label, which is 22 sp at 200 %; "Charlar" is wider than a quarter of 412 dp, overflows its tab and touches "Ajustes". It is in the shared CSS, so the fix is a shared v2 applied to every file (Y-10).
- The audit does not detect overlap between sibling elements, only targets below 48 dp, missing names and elements outside the screen width, so the tab bar passes it. TASK-041 adds an overlap check to the shared JS in the same v2 (Y-12).
- In reader.html each verse is `role="button"` with `aria-pressed`, so a screen reader says "pressed" rather than "seleccionado" (A-6). The app uses a state description instead; the mockup may keep the button role.
- In buscar.html the DOM order of a row is reference, relevance, verse text, then the "coincidencia exacta" chip, while A-8 reads the chip before the text. TASK-041 moves the chip or merges the row node.
- The copy inconsistencies listed under "Reglas de redacción (TASK-040)".

### Cobertura de AC (TASK-040)

| AC | Qué lo muestra |
| --- | --- |
| AC-FR027-01 | The "Inventario de textos (TASK-040)" tables (every visible string with its screen ID and status), the "Reglas de redacción (TASK-040)", `lang="es"` in every mockup, and the TASK-041 check that every visible string equals the inventory. The approval of each entry is in TASK-042; the check that the app shows only inventory strings belongs to the UI Work Items. S-13, S-14, S-15 and S-24 are covered when TASK-038 adds its tables; S-17, S-20 and S-23 are not covered until a task builds them. |
| AC-FR027-03 | The "Matriz de estados (TASK-040)", the inventory and the "Requisitos de accesibilidad (TASK-040)" are part of `docs/DESIGN.md`, which is presented to the user in TASK-042, where the approval is recorded. Nothing here is approved yet. |

### Defaults to confirm at the TASK-042 review (TASK-040)

The user has not answered these questions. On 2026-12-16 the recommended option of each was applied, and each is "default, approved at the TASK-042 review".

- Y-1 (SPEC status): SPEC only where the verbatim SPEC.md string serves the role SPEC.md names. Charlar is SPEC (FR-018); Leer, Buscar and Ajustes are aprobada; Reina Valera Gómez 2004 is SPEC (SPEC.md:339). Where this section and an earlier section differ on a status, this section wins; the "PRODUCT (US-001)" status in "Textos (TASK-039)" is superseded, and the earlier text is not edited.
- Y-2 ("Verificada" on citation chips): aprobada, not SPEC, because SPEC.md uses "Verificada" only in FR-036 (Release 4 cross-references). See Points for the user.
- Y-3 (license notes): status datos, because the final text is each CSV header, verbatim (X-6); the mockup placeholders stay marked.
- Y-4 (system UI): the share sheet, the clipboard confirmation of Android 13 and later, the keyboard and system dialogs are outside the copy inventory.
- Y-5 (times): the app follows the device's 12- or 24-hour setting; the mockups use "9:41 a. m." and "lun.", and saved-chats.html is aligned in TASK-041.
- Y-6 (ellipsis): every single-state in-progress string ends with "…", the TalkBack loading labels too ("Cargando historial…").
- Y-7 (retry body): "Inténtalo de nuevo." is removed where a Reintentar button follows; "Tu posición de lectura no cambió." stays in reader.html.
- Y-8 (close and cancel labels): "Cerrar" plus the object without an article: "Cerrar" for drawers (their pane title gives the context), "Cerrar menú", "Cerrar selector", "Cerrar aviso"; the rename cancel icon becomes "Cancelar el cambio de nombre".
- Y-9 (missing states): TASK-041 adds the "falta (aprobada)" states of the matrix: saving and remove-error in note-editor.html, loading and load-error in saved-chats.html, and write-error in settings-ai.html.
- Y-10 (tab bar at 200 %): the tab label keeps its icon and grows only up to 130 %, and its full name stays in TalkBack and in a long-press tooltip. The alternatives are a taller bar with two-line labels, or icons only above 150 %.
- Y-11 (sentence periods): complete sentences end with a period also in subtitles ("No hay chats guardados.").
- Y-12 (audit): TASK-041 runs `#audit=strict` and adds an overlap check in a shared JS v2, applied to every file in the same commit.
- Y-13 (reading size): the reader step multiplies with the system scale, up to 60 sp (A-4). The alternative is to ignore the system scale for reading text, which group C rules out ("The system font scale is respected").
- Y-14 (error blocks): an error that replaces the content is an alert; a snackbar is polite.
- Y-15 (color names): lowercase inside sentences ("Resaltado en rosa."), capitalized only as the standalone swatch labels (Amarillo, Verde, Azul, Rosa). TASK-041 applies it to the mockups.
- Y-16 (privacy sentence): the three screens that say what is sent to the AI provider (S-14, S-21, S-22) use one sentence, the S-14 one, with the provider name where the screen knows it. TASK-041 applies it to the mockups.

### Points for the user (TASK-040)

These are recorded for the user and are not edited here. SPEC.md and PRODUCT.md stay unchanged.

- "Verificada": group F uses it for Release 1 citation chips, while SPEC.md defines it only for Release 4 cross-references (FR-036, next to "Sugerida por IA"). Y-2 marks it aprobada. The user decides whether FR-019 should later name the label.
- Tab bar at 200 %: Y-10 caps the tab label at 130 %, which is an exception to A-3. The user chooses between the cap, two-line labels, or icons only at large scales.
- Incomplete inventory: S-17, S-20 and S-23 have no task (Points for the user (TASK-039)). Until they are resolved, the inventory cannot cover those three screens and TASK-041 cannot check "every visible string equals the copy inventory" for them. The other 21 screens are covered.
- Privacy wording in three places (S-14, S-21 and S-22): S-14 says "Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA elegido en Ajustes > IA.", S-21 says "Al preguntar, se envían tu pregunta y los versículos encontrados a [proveedor]." and S-22 says "Al preguntar en Charlar, solo se envían tu pregunta y el texto de los versículos encontrados al proveedor que elegiste.". The three say the same, with different words and word order, and only S-22 says "solo". Proposal for the user: use one sentence (the S-14 one, with the provider name where the screen knows it) in all three. This is Y-16 and no mockup is changed here.
- Missing states (Y-9): five proposed states add work to TASK-041. The user may drop any of them, and the matrix then says "n/a" with the reason.
- Release 1 strings that come from user decisions (Evangeliza, group L; Ajustes, group B) are still marked aprobada, because TASK-042 approves the whole inventory at once.

## Índice, Ajustes y revisión del conjunto (TASK-041)

TASK-041 completes `docs/design/index.html`, builds the three Settings mockups that no earlier task had (S-17 `settings.html`, S-20 `settings-search.html`, S-23 `settings-about.html`) and checks the whole set of 20 mockups plus the index for AC-FR027-03. On 2026-12-16 the user widened TASK-041 to build those three screens, asked for the index grouped by the areas of the bottom bar, and chose option C: wire the links that were hints AND fix the copy inconsistencies that TASK-040 listed (Y-5 to Y-8, Y-11, Y-15, Y-16). The user also chose to skip the failure state of S-24 (answer-sheet.html). No dependency, ADR, schema, CI, hook or secret changes; the shared CSS, sprite and JS blocks stay at v1 and are byte-identical in the 20 mockups.

The TASK-040 sections above are not edited. Where this section corrects them, the "Correcciones (TASK-041)" table below says so, and this section wins.

### S-17: settings.html

Purpose and entry: Screen inventory row S-17 (PRODUCT.md:464, DESIGN.md:63). It is the root of the Ajustes tab and opens from the Ajustes tab of every mockup.

- Top bar with the title "Ajustes" and no back button (tab root; Q11 returns to Leer with its state).
- One list of six rows, in the order of group G: Versiones (i-book), Lectura ("Aa" in the reading font), Buscar (i-search), IA (i-sparkle), Privacidad (i-eye-off) and Licencias y acerca de (i-info). Each row has a decorative leading icon in --accent, the title and a trailing chevron in --muted; there are no value subtitles (Z-4). A row is 56 dp high and opens its mockup.
- Deviation (WI-017, approved 2026-12-17): the app shows the Versiones and Lectura rows for now (WI-018). The other four rows arrive with the work items that build their screens.
- The bottom bar stays visible with Ajustes current. The tabs open reader.html, buscar.html and charlar.html; the Ajustes tab says the user is already at the root.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | the six rows in the order of group G, tab bar visible | AC-FR027-01 |

The list is fixed, so there is no loading, empty, error or offline state (Z-5).

AC de la maqueta:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR027-01 | Seis secciones en el orden del grupo G; cada fila abre su subpantalla. |
| 2 | AC-FR027-01 | Raíz de la pestaña Ajustes: la barra inferior sigue visible y Atrás vuelve a Leer (Q11 de pantallas). |

### S-20: settings-search.html

Purpose and entry: Screen inventory row S-20 (DESIGN.md:50). It opens from S-17 and from "Ajustes de búsqueda" in buscar.html; back opens S-17.

- Top bar with i-back ("Volver a Ajustes") and the title "Buscar".
- .list-h "Máximo de resultados", then a stepper: a "−" button, the value "15 resultados" with six dots below it (the current step is filled), and a "+" button. Both buttons are 48 dp and carry the labels "Menos resultados" and "Más resultados".
- Each tap changes the maximum by 5, from 5 to 30, and saves at once (Z-6). At 5 the "−" button is disabled and at 30 the "+" button is disabled. At a large system scale the value moves under the buttons.
- Two captions in --type-caption: "Entre 5 y 30. Predeterminado: 15." and "Se aplica a la sección «Por significado» de Buscar." (Z-7; exact matches do not change, S-11).
- Write failure (FR-012): the value returns to 15 and the snackbar "No se pudo guardar" with Reintentar is shown; Reintentar saves 20.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | 15 resultados, the third dot filled; each tap moves by 5 | AC-FR013-01 |
| min | 5 resultados; "−" disabled | AC-FR013-01 |
| max | 30 resultados; "+" disabled | AC-FR013-01 |
| write-error | the snackbar "No se pudo guardar" with Reintentar; the value stays 15 | AC-FR013-01, AC-FR027-01 |

AC de la maqueta:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR013-01 | Máximo de resultados de 5 a 30, 15 por defecto, en pasos de 5 (grupo E). |
| 2 | AC-FR013-01 | Buscar muestra hasta ese número de resultados por significado; las coincidencias exactas no cambian (S-11). |

### S-23: settings-about.html

Purpose and entry: Screen inventory row S-23. It opens from S-17; back opens S-17.

- Top bar with i-back ("Volver a Ajustes") and the title "Licencias y acerca de".
- An about card: the "E" mark in the black-letter font on an --accent square, the name "Evangeliza" (group L) and "Versión 1.0.0" (a sample, Z-9).
- Three sections, each a .list-h and a list of text rows (name and note, never clamped; Z-8): "Textos bíblicos" (Reina Valera Gómez 2004, Reina Valera 1909, Reina Valera 1858, with the license notes of Versiones, FR-008), "Fuentes" (Fuente de lectura, Letra capital) and "Software de terceros" (Modelo de búsqueda por significado, Bibliotecas de la app). The notes of the last two sections are marked placeholders until the sources are approved in TASK-042 and the libraries are added in WI-014.
- The rows are not interactive: there is no license viewer in version 1 of the mockup.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | the about card and the three sections | AC-FR027-01 |

The text is fixed, so there is no loading, empty, error or offline state (Z-5).

AC de la maqueta:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR027-01 | Nombre y marca de la app (grupo L). |
| 2 | AC-FR027-01 | Licencias de los textos bíblicos, las mismas notas de Versiones (FR-008). |
| 3 | AC-FR027-01 | Licencias de terceros, incluidas las fuentes (Q5 de pantallas). |

### Estados añadidos (TASK-041)

Y-9 asked for five proposed states and the user kept them (2026-12-16). They are built as follows; each is marked "(aprobada)" in the state selector.

- note-editor.html `saving` (S-09): when the save takes more than 300 ms, Guardar reads "Guardando…" and is disabled. The text does not change and no partial note is left (AC-FR011-01). The mockup has no timer; tapping outside does nothing while saving.
- note-editor.html `remove-error` (S-10): removing the note failed. The S-10 dialog is closed, the note stays and the editor is open; the snackbar "No se pudo guardar" offers Reintentar, which repeats the removal (FR-012, AC-FR012-01). A failed removal of a bookmark or a highlight is the `write-error` of S-08 (Z-15).
- saved-chats.html `loading` (S-16): after 300 ms the list shows three skeleton rows, as in S-06, and Borrar todo is disabled until the data arrives.
- saved-chats.html `load-error` (S-16): the list is replaced by "No se pudieron cargar tus chats" with Reintentar (an alert block); no chat is deleted (AC-FR027-01).
- saved-chats.html `rename-error` (S-16): the new name was not saved; the row keeps its old title, the row leaves rename mode and the snackbar "No se pudo guardar" offers Reintentar (Z-14).
- settings-ai.html `write-error` (S-21): the tap on Google Gemini was not saved. DeepSeek stays chosen, the key does not change and the snackbar "No se pudo guardar" offers Reintentar, which applies Google Gemini (Z-16).
- settings-search.html `write-error` (S-20): described above.
- answer-sheet.html (S-24): the failure of Copiar, Compartir or Guardar is not drawn, because the user dropped it on 2026-12-16 (Y-9). The matrix keeps the reason "n/a".

Matrix rows of TASK-041. Each row replaces the row of the same screen in "Matriz de estados (TASK-040)"; the other rows stay as they are.

| Pantalla | Carga | Vacío | Error | Sin conexión | Archivo y estados |
| --- | --- | --- | --- | --- | --- |
| S-09 Editor de nota | saving (aprobada) | new (campo vacío, Guardar deshabilitado) | write-error | n/a: datos locales | note-editor.html: new, editing, saving, existing, saved, discard, write-error, remove-note, remove-bookmark, remove-highlight, remove-error |
| S-10 Confirmar quitar marca | n/a: diálogo | n/a: diálogo | remove-error (aprobada) | n/a: datos locales | note-editor.html: remove-note, remove-bookmark, remove-highlight, remove-error |
| S-16 Chats guardados | loading (aprobada) | empty | delete-error; load-error (aprobada); rename-error (aprobada) | n/a: datos locales | saved-chats.html: default, menu, confirm-delete, deleted, confirm-delete-all, empty, saving-off, delete-error, rename, loading, load-error, rename-error |
| S-17 Ajustes | n/a: lista fija | n/a: lista fija | n/a: no hay datos que fallen | n/a: no usa red | settings.html: default |
| S-20 Buscar (ajustes) | n/a: ajuste local que se aplica al instante | n/a: siempre hay un valor | write-error (aprobada) | n/a: datos locales | settings-search.html: default, min, max, write-error |
| S-21 IA | n/a: no hay comprobación en línea (X-18) | n/a: el campo vacío es el uso de la clave incluida (default) | auth-error (llegada); write-error (aprobada) | n/a: guardar no usa red (X-18) | settings-ai.html: default, gemini, typing, revealed, own-key, confirm-remove, auth-error, write-error |
| S-23 Licencias y acerca de | n/a: texto fijo | n/a: texto fijo | n/a: no hay datos que fallen | n/a: no usa red | settings-about.html: default |

### index.html

`docs/design/index.html` is the 21st file. It is not a phone mockup: it has no shared mockup blocks and no `MK` object, and it is self-contained and offline (no web address, no font file, no image). It carries the three theme blocks of reader.html byte for byte and uses no other color; the page reads the tokens --bg, --ink, --muted, --accent, --on-accent, --surface and --line. The default theme is Claro; the switch with Claro, Oscuro and Sepia (48 x 48 dp targets) sets the theme and writes it into the fragment (`#theme=dark`), and every link to a mockup carries `theme=` so the mockup opens in the same theme.

Structure: a header with the mark "E", the title "Maquetas de Evangeliza" and a lead line; the theme switch; a note that every mockup also carries AC-FR027-03; five sections, one `<h2>` each, with a grid of cards; a footer. Each card shows the screen IDs, the title, the file name, the AC IDs, a link that opens the mockup, and a "Estados (N)" disclosure with one link per state (`file.html#state=id`, labelled with the state selector label of the mockup). The grid is `repeat(auto-fill, minmax(min(100%, 300px), 1fr))`. The IDs and AC lists come from the screen inventory (own row plus the "estado en" rows of the same file), and the check enforces that they are equal.

| Grupo | Cards | Pantallas |
| --- | --- | --- |
| Arranque | first-run.html (+ enlace al estado first-run de reader.html) | S-01 (S-03 como enlace) |
| Leer | reader.html, picker.html, history.html, annotations.html, verse-menu.html, note-editor.html | S-02 a S-10 |
| Buscar | buscar.html, vector-download.html | S-11, S-12 |
| Charlar | charlar.html, citation-preview.html, answer-sheet.html, saved-chats.html | S-13 a S-16, S-24 |
| Ajustes | settings.html, settings-versions.html, settings-reading.html, settings-search.html, settings-ai.html, settings-privacy.html, settings-about.html | S-17 a S-23 |

That makes 20 cards (1 + 6 + 2 + 4 + 7). The index is mockup chrome, not app copy: it is excluded from the copy inventory and from the state matrix (Z-17).

### Revisión del conjunto (TASK-041)

The scripts are in the session scratchpad and are not committed: a browser harness loads each of the 20 mockups in an iframe at 412 dp, light theme, scale 100 %, and for every state reads the visible text nodes, the `aria-label` and the placeholders of the phone (skipping the mockup chrome); a Python script compares them with the inventory, the matrix, the CSV files and the static rules. The procedure for a copy mismatch, in order: (a) the element is mockup chrome with an `mk-` class: the extractor exclusion is fixed; (b) the string is a variant of a SPEC string in its SPEC role: the mockup is fixed to the SPEC text; (c) it differs from the inventory row of the same element only in whitespace, quotes, "..." instead of "…" or "-" instead of "−": the mockup is fixed to the inventory text; (d) anything else: a row is added to the "Adiciones al inventario de textos (TASK-041)" table, with the screen ID of the file, the type from the kind of text (text, aria-label, placeholder) and the status of the TASK-040 rules. The script was run again until it printed 0 mismatches.

| Comprobación | Resultado | Detalle |
| --- | --- | --- |
| 1 Archivos e inventario | PASS | 21 archivos en docs/design; las 20 filas con archivo propio del inventario de pantallas son los 20 mockups; el índice es el 21. |
| 2 Índice | PASS | 20 tarjetas en 5 grupos en el orden indicado; data-screens y data-ac iguales al inventario; 127 enlaces de estado (126 estados y el enlace al estado first-run de reader.html), todos con un estado existente de su archivo; todos los estados de cada archivo enlazados. |
| 3 Temas | PASS | Los tres bloques [data-theme] de los 21 archivos igualan la tabla Color tokens (20 tokens, más --shadow); el índice no tiene hex ni rgba fuera de ellos. |
| 4 Bloques compartidos | PASS | CSS, sprite y JS v1 idénticos a reader.html en los 20 mockups (CRLF normalizado). |
| 5 Textos | PASS | 4008 textos de 126 estados leídos; 0 MISMATCH; 3 WARN (filas del inventario que ningún estado muestra: "Clave guardada", "Ahora lees en Reina Valera 1858" y "Versículo guardado", avisos que la maqueta solo muestra al tocar); los literales de MK.snack son filas del inventario; ningún texto sustituido sigue apareciendo. |
| 6 Estados | PASS | Todos los estados de la matriz (TASK-040 con las filas de TASK-041) están en el selector de cada archivo, y todos los del selector están en la matriz (126 estados). |
| 7 Biblia | PASS | 83 filas BIBLE en los 20 archivos, todas iguales a `bible/rv_1909.csv` o `bible/rv_1858.csv`; ningún texto de RVG 2004. |
| 8 Reglas estáticas | PASS | 125 comprobaciones: UTF-8 y LF, DOCTYPE y lang, títulos, primera línea y ausencia de hex en el CSS por archivo, sin referencias externas ni xmlns, HTML equilibrado, ids únicos, referencias aria, anotaciones iguales a la leyenda (también las creadas por JS), AC existentes en SPEC.md, y todos los destinos de MK.open, data-go y href existen. |
| Búsqueda de referencias externas | PASS | `grep -nEi 'https?:|@import|<link|<script[^>]*src|url\(' docs/design/*.html` no imprime nada; tampoco "ninguna tarea", "Inténtalo de nuevo", "Cerrar el selector", "en Rosa." ni "Al preguntar". |
| Auditoría `#audit=1` y `#audit=strict` | PASS | Los 20 mockups imprimen PASS en ambos modos (412 y 360 dp, 100 % y 200 %), sin ninguna línea AVISO ni FAIL, en Edge 159.0.4402.55 sin conexión (todas las peticiones que no son de archivo bloqueadas). |
| Capturas sin conexión | PASS | 18 capturas de los tres archivos nuevos (cada estado, la vista Comparar temas, oscuro a 360 dp con escala 200 % y anotaciones) y del índice (oscuro a 1280 y a 520 px, claro a 1280 px). |


Fixes of the review, by rule:

- Rule (a), (b), (c): none needed. No `mk-` element leaked into the extraction, no string was a variant of a SPEC string, and none differed from its inventory row only in whitespace or punctuation.
- Rule (d), rows added because the check found a string without a row: picker.html "Capítulo N", "Versículo N" and ", lectura actual" (TalkBack labels of the grids and of the current book); the snackbars "Clave guardada" (settings-ai.html), "Ahora lees en Reina Valera 1858" (settings-versions.html) and "Versículo guardado" (verse-menu.html, the Guardar action in the verse menu), which no state shows long enough to be read and which are therefore the 3 WARN rows. The other additions are the rows that the new screens, the gap states and option C introduce.
- The first run of the check, before the additions table was written, printed 266 MISMATCH lines; they were the strings of the three new files, the gap states, the option C changes and the picker patterns above. After the table was written it printed 0.
- The matcher accepts N and <variable> in an inventory text as a pattern (a number or any text), because the TASK-040 rules write variables that way and the picker labels one per chapter and per verse (Z-12).
- vector-download.html: the marker 4 of the `verifying` state declared AC-FR045-01 and AC-FR045-02 in the markup, while its legend and the "AC de las maquetas (TASK-037)" table give AC-FR045-01 only (AC-FR045-02 is marker 7). The check "annotations equal the legend" found it and the markup was aligned with the legend and the table.

Warnings: the audit under `#audit=strict` printed no AVISO line in any of the 20 files, so the 200 % tab bar labels noted in Y-10 are not reported by the audit; Y-10 and Y-12 stay open (Z-2).

### Adiciones al inventario de textos (TASK-041)

The rows below are added to the inventory of "Inventario de textos (TASK-040)" with the same columns, types and statuses. For a file, the inventory is the TASK-040 table plus these rows, minus the rows of "Filas sustituidas (TASK-041)". A text with a variable is written with N (a number) and matches every number.

New screens (S-17, S-20, S-23):

#### S-17: settings.html

11 textos: 1 SPEC, 10 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-17 | Ajustes | visible | aprobada |
| S-17 | Versiones | visible | aprobada |
| S-17 | Aa | visible | aprobada |
| S-17 | Lectura | visible | aprobada |
| S-17 | Buscar | visible | aprobada |
| S-17 | IA | visible | aprobada |
| S-17 | Privacidad | visible | aprobada |
| S-17 | Licencias y acerca de | visible | aprobada |
| S-17 | Leer | visible | aprobada |
| S-17 | Charlar | visible | SPEC |
| S-17 | Navegación principal | etiqueta TalkBack | aprobada |

#### S-20: settings-search.html

18 textos: 2 SPEC, 16 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-20 | Buscar | visible | aprobada |
| S-20 | Máximo de resultados | visible | aprobada |
| S-20 | − | visible | aprobada |
| S-20 | 15 resultados | visible | aprobada |
| S-20 | + | visible | aprobada |
| S-20 | Entre 5 y 30. Predeterminado: 15. | visible | aprobada |
| S-20 | Se aplica a la sección «Por significado» de Buscar. | visible | aprobada |
| S-20 | Leer | visible | aprobada |
| S-20 | Ajustes | visible | aprobada |
| S-20 | 5 resultados | visible | aprobada |
| S-20 | 30 resultados | visible | aprobada |
| S-20 | Reintentar | visible | aprobada |
| S-20 | Charlar | visible | SPEC |
| S-20 | No se pudo guardar | visible | SPEC |
| S-20 | Volver a Ajustes | etiqueta TalkBack | aprobada |
| S-20 | Menos resultados | etiqueta TalkBack | aprobada |
| S-20 | Más resultados | etiqueta TalkBack | aprobada |
| S-20 | Navegación principal | etiqueta TalkBack | aprobada |

#### S-23: settings-about.html

25 textos: 4 SPEC, 16 aprobada, 5 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-23 | Licencias y acerca de | visible | aprobada |
| S-23 | E | visible | aprobada |
| S-23 | Evangeliza | visible | aprobada |
| S-23 | Versión 1.0.0 | visible | aprobada |
| S-23 | Textos bíblicos | visible | aprobada |
| S-23 | Reina Valera Gómez 2004 | visible | SPEC |
| S-23 | Reina Valera 1909 | visible | SPEC |
| S-23 | Reina Valera 1858 | visible | SPEC |
| S-23 | Gratis solo para uso sin fines de lucro; la app debe seguir siendo gratuita (texto de la licencia, aprobada) | visible | datos |
| S-23 | Dominio público (texto de la licencia, aprobada) | visible | datos |
| S-23 | Fuentes | visible | aprobada |
| S-23 | Fuente de lectura | visible | aprobada |
| S-23 | Letra capital | visible | aprobada |
| S-23 | Nombre y licencia de la fuente elegida (texto de la licencia, aprobada) | visible | datos |
| S-23 | Software de terceros | visible | aprobada |
| S-23 | Modelo de búsqueda por significado | visible | aprobada |
| S-23 | Nombre y licencia del modelo (texto de la licencia, aprobada) | visible | datos |
| S-23 | Bibliotecas de la app | visible | aprobada |
| S-23 | Lista de bibliotecas y sus licencias (texto de la licencia, aprobada) | visible | datos |
| S-23 | Leer | visible | aprobada |
| S-23 | Buscar | visible | aprobada |
| S-23 | Ajustes | visible | aprobada |
| S-23 | Charlar | visible | SPEC |
| S-23 | Volver a Ajustes | etiqueta TalkBack | aprobada |
| S-23 | Navegación principal | etiqueta TalkBack | aprobada |

Gap states and option C (the rows that the mockups now show or that the check found):

#### S-02, S-03: reader.html

7 textos: 0 SPEC, 7 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-02, S-03 | Cargando Génesis 1… | etiqueta TalkBack | aprobada |
| S-02, S-03 | Tu posición de lectura no cambió. | visible | aprobada |
| S-02 | Copiar | visible | aprobada |
| S-02 | Compartir | visible | aprobada |
| S-02 | Buscar | visible | aprobada |
| S-02 | Versículo copiado | visible | aprobada |
| S-02 | Versículos copiados | visible | aprobada |

#### S-04, S-05: picker.html

5 textos: 0 SPEC, 5 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-04, S-05 | Cargando libros… | etiqueta TalkBack | aprobada |
| S-04, S-05 | Cerrar selector | etiqueta TalkBack | aprobada |
| S-04, S-05 | Capítulo N | etiqueta TalkBack | aprobada |
| S-04, S-05 | Versículo N | etiqueta TalkBack | aprobada |
| S-04, S-05 | , lectura actual | etiqueta TalkBack | aprobada |

#### S-06: history.html

1 textos: 0 SPEC, 1 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-06 | Cargando historial… | etiqueta TalkBack | aprobada |

#### S-07: annotations.html

1 textos: 0 SPEC, 1 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-07 | Cargando marcadores y notas… | etiqueta TalkBack | aprobada |

#### S-08: verse-menu.html

9 textos: 0 SPEC, 9 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-08 | Selecciona versículos seguidos para añadir una nota. | visible | aprobada |
| S-08 | Versículo guardado | visible | aprobada |
| S-08 | Resaltado en amarillo. | visible | aprobada |
| S-08 | Resaltado en azul. | visible | aprobada |
| S-08 | Resaltado en rosa. Guardado. Con nota. | visible | aprobada |
| S-08 | Resaltado en verde. | visible | aprobada |
| S-08 | Resaltado en amarillo. Seleccionado. | visible | aprobada |
| S-08 | Resaltado en rosa. Guardado. Con nota. Seleccionado. | visible | aprobada |
| S-08 | Resaltado en amarillo. Guardado. Con nota. | visible | aprobada |

#### S-09, S-10: note-editor.html

2 textos: 0 SPEC, 2 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-09, S-10 | Génesis 1:6 dejará de estar resaltado en rosa. | visible | aprobada |
| S-09 | Guardando… | visible | aprobada |

#### S-16: saved-chats.html

7 textos: 1 SPEC, 3 aprobada, 3 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-16 | 10:42 a. m. | visible | datos |
| S-16 | 7:15 p. m. | visible | datos |
| S-16 | lun. | visible | datos |
| S-16 | Cancelar el cambio de nombre | etiqueta TalkBack | aprobada |
| S-16 | Cargando chats… | etiqueta TalkBack | aprobada |
| S-16 | No se pudieron cargar tus chats | visible | aprobada |
| S-16 | No se pudo guardar | visible | SPEC |

#### S-18: settings-versions.html

1 textos: 0 SPEC, 1 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-18 | Ahora lees en Reina Valera 1858 | visible | aprobada |

#### S-21: settings-ai.html

5 textos: 1 SPEC, 4 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-21 | Tu pregunta y los versículos que la app encuentre se envían a DeepSeek. | visible | aprobada |
| S-21 | Tu pregunta y los versículos que la app encuentre se envían a Google Gemini. | visible | aprobada |
| S-21 | Al crear una prédica, también se envían los mensajes que elijas. | visible | aprobada (decisión 49 de decisions.md, TASK-184) |
| S-21 | No se pudo guardar | visible | SPEC |
| S-21 | Reintentar | visible | aprobada |
| S-21 | Clave guardada | visible | aprobada |

#### S-22: settings-privacy.html

2 textos: 0 SPEC, 2 aprobada, 0 datos.

| Pantalla | Texto | Tipo | Estado |
| --- | --- | --- | --- |
| S-22 | Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA elegido en Ajustes > IA. | visible | aprobada |
| S-22 | Al crear una prédica, también se envían los mensajes que elijas. | visible | aprobada (decisión 49 de decisions.md, TASK-184) |
| S-22 | No hay chats guardados. | visible | aprobada |

Totales: the three new screens add 54 textos (7 SPEC, 42 aprobada, 5 datos). The gap states and option C add 35 textos (2 SPEC, 30 aprobada, 3 datos), of which 7 are colour rows of S-08. Together, TASK-041 adds 89 textos: 9 SPEC, 72 aprobada, 8 datos. The total of the 17 mockups of TASK-040 (802 textos) is not edited; the inventory of the 20 mockups is that table plus these additions, minus the 23 replaced rows.


#### Filas sustituidas (TASK-041)

Each row replaces one row of the TASK-040 tables of that file (option C).

| Archivo | Texto anterior | Texto nuevo |
| --- | --- | --- |
| reader.html | Cargando Génesis 1 | Cargando Génesis 1… |
| reader.html | Tu posición de lectura no cambió. Inténtalo de nuevo. | Tu posición de lectura no cambió. |
| picker.html | Cargando libros | Cargando libros… |
| picker.html | Inténtalo de nuevo. | — (quitado) |
| picker.html | Cerrar el selector | Cerrar selector |
| history.html | Cargando historial | Cargando historial… |
| annotations.html | Cargando marcadores y notas | Cargando marcadores y notas… |
| verse-menu.html | Selecciona versículos seguidos para añadir una nota | Selecciona versículos seguidos para añadir una nota. |
| verse-menu.html | Resaltado en Amarillo. | Resaltado en amarillo. |
| verse-menu.html | Resaltado en Azul. | Resaltado en azul. |
| verse-menu.html | Resaltado en Rosa. Guardado. Con nota. | Resaltado en rosa. Guardado. Con nota. |
| verse-menu.html | Resaltado en Verde. | Resaltado en verde. |
| verse-menu.html | Resaltado en Amarillo. Seleccionado. | Resaltado en amarillo. Seleccionado. |
| verse-menu.html | Resaltado en Rosa. Guardado. Con nota. Seleccionado. | Resaltado en rosa. Guardado. Con nota. Seleccionado. |
| verse-menu.html | Resaltado en Amarillo. Guardado. Con nota. | Resaltado en amarillo. Guardado. Con nota. |
| note-editor.html | Génesis 1:6 dejará de estar resaltado en Rosa. | Génesis 1:6 dejará de estar resaltado en rosa. |
| saved-chats.html | 10:42 | 10:42 a. m. |
| saved-chats.html | 19:15 | 7:15 p. m. |
| saved-chats.html | lun 08:30 | lun. |
| settings-ai.html | Al preguntar, se envían tu pregunta y los versículos encontrados a DeepSeek. | Tu pregunta y los versículos que la app encuentre se envían a DeepSeek. |
| settings-ai.html | Al preguntar, se envían tu pregunta y los versículos encontrados a Google Gemini. | Tu pregunta y los versículos que la app encuentre se envían a Google Gemini. |
| settings-privacy.html | Al preguntar en Charlar, solo se envían tu pregunta y el texto de los versículos encontrados al proveedor que elegiste. | Tu pregunta y los versículos que la app encuentre se envían al proveedor de IA elegido en Ajustes > IA. |
| settings-privacy.html | No hay chats guardados | No hay chats guardados. |

### Correcciones (TASK-041)

Earlier sections of this file are not edited (it is append-only). The statements below were true when they were written and are corrected here; the corrections win. Line numbers are those of the file before this section was added.

| Línea | Afirmación anterior | Corrección |
| --- | --- | --- |
| :1603, :1609, :1883, :1941 | No task builds S-17, S-20, S-23 or S-24; the mockups show hints for them | S-24 was built by TASK-038 and S-17, S-20 and S-23 by TASK-041. The hints are replaced by links that open the mockups |
| :1609, :1883, :1947 | Back from a sub-screen, the Aa button and "Ajustes de búsqueda" show hints | They open settings.html, settings-reading.html and settings-search.html; the tabs of the TASK-035 to TASK-039 files open the target mockup (Z-18, Z-19) |
| :1956, :1982, :1985, :1988, :3045, :3075 | S-17, S-20 and S-23 are "sin asignar", "ninguna tarea lo construye" or "not covered" | Replaced by the matrix rows of "Estados añadidos (TASK-041)" and the additions of the inventory |
| :1689, :1913, :1946, :2998 | `bible/` is not in this checkout or in the repository | `bible/` is in the working copy, ignored by git and never committed. TASK-041 compared every BIBLE row of the 20 files with the CSV. The license notes stay placeholders until TASK-042 |
| :1975, :1981, :1986, :2004-2011 | The gap states saving, remove-error, loading, load-error and write-error are "falta (aprobada)" and not built | They are built (plus rename-error), except the failure of S-24, which the user dropped |
| :2028 | TASK-041 checks that every visible string is in the inventory | Done with the procedure of "Revisión del conjunto (TASK-041)" |
| :1954, :3036, :3063 | TASK-041 adds an overlap check to a shared JS v2 (Y-12) and aligns the tab bar (Y-10) | Not done: there is no shared v2 in this task (Z-2). Y-10 and Y-12 remain open for the user |
| :2031 | 802 textos, 65 SPEC, 579 aprobada, 158 datos | Plus the additions of this section |
| :627, :2989 | "Inténtalo de nuevo." before Reintentar | Removed in reader.html and picker.html (Y-7) |
| :2990 | TalkBack loading labels without an ellipsis | They end with "…" (Y-6) |
| :2991, :2994 | Close labels "Cerrar el selector" and "Cancelar" | "Cerrar selector" and "Cancelar el cambio de nombre" (Y-8) |
| :2992 | saved-chats.html times "10:42", "19:15" and "lun 08:30" | "10:42 a. m.", "7:15 p. m." and "lun." (Y-5, Z-20) |
| :2993, :2974 | "No hay chats guardados" without a period | With a period in settings-privacy.html; the hint under a disabled "Añadir nota" has one too (Y-11) |
| :2995, :902 | "Resaltado en Rosa." and "dejará de estar resaltado en Rosa." | Lowercase colour names in sentences (Y-15); the swatch labels keep the capital |
| :1728, :1747, :3076 | Three privacy sentences (S-14, S-21, S-22) | One sentence in the three places (Y-16, Z-21) |
| :1996 | history.html state labels "Vacío", "Cargando" and "Error al cargar" | They carry "(aprobada)" like the other files |
| :3038 | The "coincidencia exacta" chip is read after the verse text | It is read right after the relevance label through a hidden text, and the visual chip is hidden from TalkBack (Z-22) |
| :1689, :1913 | The app shows each CSV license header verbatim (X-6) | The app shows a Spanish note written faithfully from each CSV header (Z-24); the user decides |

### Defaults to confirm at the TASK-042 review (TASK-041)

The user has not answered these questions. On 2026-12-16 the recommended option of each was applied, and each is "default, approved at the TASK-042 review (2026-12-16)".

- Z-1: this file stays append-only; the "Correcciones (TASK-041)" table supersedes stale lines. Amended for WI-039 (user, 2026-12-18): the index sections are edited in place; the detail is appended.
- Z-2: no shared v2 in TASK-041; Y-10 and Y-12 are not applied.
- Z-3: Bible text appears only verbatim from `bible/rv_1909.csv` or `bible/rv_1858.csv`; the three new files have none.
- Z-4: the S-17 rows have a title, a decorative icon and a chevron, and no value subtitles.
- Z-5: S-17 and S-23 have only the default state (fixed content).
- Z-6: the S-20 stepper moves in steps of 5, reads "N resultados", saves at once, and a write failure shows the snackbar.
- Z-7: the S-20 maximum applies only to "Por significado".
- Z-8: S-23 content and the structure of the placeholders; its rows are text, with no license viewer.
- Z-9: "Versión 1.0.0" is a sample.
- Z-10: the index is grouped by the bottom bar (S-15, S-16 and S-24 under Charlar, S-12 under Buscar, S-03 as a state link under Arranque).
- Z-11: the index links every state, and the theme travels in the fragment.
- Z-12: segmentation and matching of the copy check (text nodes, aria-label and placeholder of visible elements; exact match, or a substring of 12 characters or more of an inventory text or of a verse of the file; N and <variable> in an inventory text match any number or text; picker book names and digits), and the mismatch rules (a) to (d).
- Z-13: the S-16 loading and load-error copy, with "Cargando chats…" and an ellipsis (Y-6).
- Z-14: rename-error keeps the old title and leaves rename mode.
- Z-15: remove-error shows the removal of a note; the failure of a bookmark or a highlight is the write-error of S-08.
- Z-16: the settings-ai write-error shows a failed provider choice; a failed Guardar clave uses the same snackbar and is not drawn.
- Z-17: the index is excluded from the copy inventory and the matrix.
- Z-18: every sub-screen back and every link to S-17, S-19, S-20 or S-21 opens that mockup; in the mockup, back from a sub-screen always opens settings.html, while the app returns to the origin per Q11.
- Z-19: the tab buttons of the TASK-035 to TASK-038 files open the target mockup.
- Z-20: the S-16 times are "10:42 a. m.", "7:15 p. m." and "lun." (Y-5).
- Z-21: the privacy wording is the S-14 sentence; S-21 names the provider; S-22 says "al proveedor de IA elegido en Ajustes > IA"; "solo" is dropped (Y-16).
- Z-22: the "coincidencia exacta" chip is read right after the relevance label through a hidden text, and the visual chip is hidden from TalkBack (A-8).
- Z-23: lowercase colour names (Y-15) apply only to app strings; the chrome captions are unchanged.
- Z-24: the license note in the app is a Spanish note written faithfully from each CSV header (for example "Dominio público." for 1909 and 1858), not the English header verbatim. It supersedes X-6 "verbatim"; the placeholders stay until TASK-042. This is also a point for the user.

Confirmed by the user on 2026-12-16: the widening of TASK-041 to build S-17, S-20 and S-23, option C (links and copy fixes), and skipping the failure state of S-24. Y-5 to Y-8, Y-11, Y-15 and Y-16 are now applied; Y-10 and Y-12 are not applied.

### Points for the user (TASK-041)

- Tab bar at 200 % (Y-10) and the overlap audit (Y-12) still need a shared v2 bump of all 20 files. Under `#audit=strict` the mockups print no AVISO line, but the overlap is not measured.
- The CSV license headers are one-line English text ("This Bible is in the Public Domain."), which conflicts with the Spanish UI. The user chooses a Spanish note or the verbatim header; the default is Z-24.
- The placeholders of S-23 for the fonts, the search model and the libraries depend on TASK-042 and WI-014.
- Confirm the step of 5 of the S-20 stepper.
- The inventory additions were approved at TASK-042 (2026-12-16).

## Approval

TASK-042 (AC-FR027-03). The user reviewed the 21 mockups under `docs/design/` (opened from `docs/design/index.html`) and this document, and answered the review questions in the session of 2026-12-16.

- Approved by: gamug
- Approved on: 2026-12-16
- Approved commit: 79a9249 (`master` after the merge of PR #29, TASK-041). The only later change is the status wording of TASK-042: every proposal status became "aprobada" in this file and in the state labels of the mockups.

Mockups approved: `index.html`, `reader.html`, `picker.html`, `history.html`, `verse-menu.html`, `note-editor.html`, `annotations.html`, `buscar.html`, `vector-download.html`, `charlar.html`, `citation-preview.html`, `answer-sheet.html`, `saved-chats.html`, `first-run.html`, `settings.html`, `settings-versions.html`, `settings-reading.html`, `settings-search.html`, `settings-ai.html`, `settings-privacy.html`, `settings-about.html`.

### Decisions of the review

- Fonts. Decorative initial: UnifrakturCook. Reading serif: Source Serif 4. The system sans stays for the interface. No font file is added by this task. Before a file is bundled, the license text of each font is verified (expected SIL Open Font License 1.1) and its license is recorded in the work item that adds it; adding the files is an asset decision for that work item.
- Q9.1 (Guardar with "Guardar historial" off): option A. Guardar is disabled with the hint "Activa Guardar historial para guardar respuestas".
- C-11 (a reference without a tag): stays plain text.
- Every default marked "Default, approved at the TASK-042 review" (Q-1 to Q-8, V-1 to V-14, W-1 to W-21, C-1 to C-20, X-1 to X-28, Y-1 to Y-16 and Z-1 to Z-24) is approved as written. The user changed none of them.
- Y-10 and Y-12 (tab bar at 200 % and 360 dp, and the overlap audit): accepted as designed. The shared CSS stays at v1, and the tab bar is fixed in the native Compose UI (WI-014).
- Z-24: the in-app license note is a Spanish note, not the English CSV header verbatim.

### Superseded statements

These earlier lines are replaced by this section and are not edited: "not yet confirmed by the user", "has not answered", "placeholders until TASK-042" (fonts, now set above), and "is a proposal until the user approves it in TASK-042". A later change to the design or the mockups needs re-approval before a UI Work Item relies on it.

## Charlar en una sola pantalla (WI-039)

WI-039 (TASK-129 this document, TASK-130 the mockups, TASK-131 the user's approval) redesigns the AI chat as one screen for AC-FR027-03, AC-FR049-01 and AC-FR051-01, and it also meets AC-FR049-02, AC-FR049-03, AC-FR051-02 and AC-FR048-04 in the design. The user decided on 2026-12-18: the Charlar chat is the only chat view; the name "Argumentar" disappears; Buscar is a mode of Charlar and no longer a tab, and it searches exact words and references only, offline, without vectors; Buscar en detalle and Pensamiento profundo (disabled until Release 4) use the provider and the vectors; and Crear prédica is an action of the message selection whose result is a message in the chat. The source documents (SPEC.md, PLAN.md, TASKS.md and PRODUCT.md) were amended in commit 827e2f2.

This section adds no dependency, changes no ADR and changes no CI, hook or secret. The shared mockup blocks stay at v1 (`.tab{flex:1}` spreads three tabs, and every icon needed is already in the sprite). Two data shapes that later Work Items need are named here and built there, and the user approves them there: each saved chat stores its effort mode (U-3), and a prédica is stored with its chat while "Guardar historial" is on (U-20). Both are schema changes for WI-031 and WI-032. Every new string is marked "(propuesta)" until TASK-131, and no UI or backend task of WI-024, WI-025 (card parts) or WI-029 to WI-032 starts before the approval block at the end of this document is filled.

### Decisiones (WI-039)

All ids below are "propuesta, se aprueba en TASK-131". The ids not listed here belong to the first WI-039 design and are not used.

| Id | Decisión |
| --- | --- |
| U-1 | Document structure (user, 2026-12-18). The index sections are edited in place: Decisions B, E, F and H, the inventory, the screen decisions Q1b, Q6, Q7 and Q11 (each with a dated revision note), the navigation map, the first-run flow, the requirement mapping, the S-02 and S-03 section, and the Z-1 convention. The detail is appended as this section, and the "Correcciones (WI-039)" table supersedes the stale lines of the TASK-035 to TASK-041 bodies, which are not rewritten. |
| U-2 | Mode list box. A 48 dp button sits directly below the compose field and above the tab bar. It shows the mode name and i-chev-down in --type-label, has `aria-haspopup="listbox"` and `aria-expanded`, and opens a popup menu anchored to it, opening upwards over the compose field (--surface, --shadow, --radius-md; the same per-file CSS as the S-16 options popup). The popup holds `role="listbox"` with three `role="option"` rows of at least 56 dp (label and description line). The chosen row has `aria-selected="true"`, weight 700 and a trailing i-check. Pensamiento profundo is `aria-disabled="true"`, stays focusable, is at opacity .45 with its reason at full opacity, and a tap does nothing and keeps the menu open (AC-FR049-03). Escape, back or a tap outside closes the menu and focus returns to the button. The shared `.sheet` is not used. |
| U-3 | Default mode. A new chat starts in Buscar. Entries set the mode (U-17). A reopened chat restores its stored mode. A mode change applies to the next message, and earlier messages stay as they are. The stored mode of a chat is the last one used. |
| U-4 | Input per mode. Buscar: field label "Búsqueda", placeholder "Busca unas palabras o una referencia", send button i-search labelled "Buscar". Buscar en detalle: the label "Pregunta", the placeholder "Escribe tu pregunta sobre la Biblia" and i-send "Enviar pregunta". The keyboard action submits in both modes. There is no clear button and no autofocus. On an arrival with text, the focus goes to the end of the text with the keyboard open. |
| U-5 | Buscar results. Each query is a user bubble plus one full-width block labelled "Resultados · <versión>". Each match is a card in Bible order (--surface, 1 dp --line, --radius-lg, 12/16 dp padding, 8 dp gap) with the reference, the verse text with the matched words in weight 700, the "coincidencia exacta" chip (TalkBack reads it after the reference) and Abrir capítulo. There is no relevance bar, no "Coincidencias exactas" or "Por significado" header and no total count. The list shows up to the S-20 maximum (default 15); when more matches exist, a note says the list is cut (UQ-4). A reference (FR-016) opens S-02 at once (W-1); the block then shows the referenced verse or verses as cards, with no "Ir a …" row and no "Relacionados con …". |
| U-6 | S-12 card. It shows only in Buscar en detalle (and in Pensamiento profundo from Release 4), only while the active version has no vectors, pinned in a slot between the chat and the compose field. It never shows in Buscar. When the download is done the card shows "lista" and closes, and nothing re-runs (W-18 changes). |
| U-7 | Buscar en detalle wait. One status line changes phase: "Ampliando tu pregunta…", "Buscando versículos…", "Escribiendo la respuesta…". The model loads in the background, and "Preparando la búsqueda…" is dropped. No Cancelar (C-16 kept). The 60 s total covers every round and the synthesis, and after it the timeout banner shows. The copy shows no seconds and no round numbers. |
| U-8 | No verses found after the rounds in Buscar en detalle: no synthesis request is sent, and an empty block shows. |
| U-9 | Pensamiento profundo. The disabled row of the mode list box (U-2) with the text "llega en una versión posterior" (SPEC). It sends nothing and changes nothing. |
| U-10 | S-14. It shows in any AI mode, also in a chat with messages, until it is acknowledged, and never in Buscar (WI-031). Entendido, or the first send, closes it for good (C-12). |
| U-11 | Message selection. A long-press on a bubble or on an answer, results or prédica block starts the selection. A contextual top bar replaces the top bar: i-close "Cancelar selección", the count (`flex:1; min-width:0`, wraps at 200 %), the icon buttons Copiar (i-copy) and Compartir (i-share), and the text button "Crear prédica" (.btn-text with i-note). Crear prédica exists only here. The mode box and the compose field are hidden while selecting. While selecting, a tap toggles a message. A selected message has --selection, a 2 dp --accent border and a leading i-check, so the state is never shown by colour alone. Back, or deselecting the last message, ends the selection. Selecting is allowed while a question is answered; Crear prédica stays disabled until the answer arrives (WI-031). |
| U-12 | Copiar and Compartir of a selection join the selected messages in chat order, separated by a blank line: a user bubble gives its text; an AI answer gives the C-15 format; a Buscar card gives its text and then a new line "Referencia (RV 1909)"; a prédica follows "Formato de Copiar la prédica". The block ends once with "Evangeliza". Crear prédica flow: a dialog "Antes de crear la prédica" (Cancelar and Continuar) shown once before the first prédica, even if S-14 was acknowledged (WI-031); then the line "Creando la prédica…" (limit 60 s, FR-021); on failure a banner with the reason and Reintentar, and the selection is kept. |
| U-15 | S-16 rows. Each row shows a second line with the chat's mode ("Buscar" or "Buscar en detalle") in --type-caption --muted. TalkBack order: title, mode, time. |
| U-16 | buscar.html is deleted in WI-039 (git history keeps it). The S-11 row stays in the inventory as retired with "–" in the Mockup column. |
| U-17 | Entries. Each opens a new chat: Preguntar a la IA opens Buscar en detalle with "<referencia> " in the field, not sent (S-14 first if never seen); the selection toolbar Buscar opens Buscar with the selected text in the field, not run (AC-FR048-04); the S-18 status line (Q6) opens Buscar en detalle with the S-12 card; Buscar pasajes relacionados opens Buscar en detalle with "Pasajes relacionados con <referencia>" in the field, not sent (S-14 first if never seen). |
| U-18 | Offline in Buscar en detalle. The US-005 scenario 3 banner gains the text button "Buscar sin conexión", which switches to Buscar and runs the same text. |
| U-19 | AI mode unavailable (FR-017, AC-FR017-01). On send, a .banner.is-error "La búsqueda no está disponible" with its body and two actions: "Usar el modo Buscar" (switches the mode and runs the same text) and "Reintentar". Buscar never shows it. |
| U-20 | Prédica as a chat message. A full-width block after the last selected message: the label i-sparkle "Borrador creado con IA a partir de N mensajes" (singular "1 mensaje"); the title as h3 (sample data); the h4 sections Texto base (a verified quote), Introducción, Desarrollo (an ordered list), Aplicación and Conclusión, plus an "Interpretación" h4 for interpretive parts; "Verificada" chips that open S-15; the group F note for dropped citations with Detalles; and a footer with two .btn-outline buttons, Copiar and Compartir. It is saved with the chat while "Guardar historial" is on, can itself be selected, and has no reopen row (it is already in the chat). |

Answers of the user that settle the open questions of the first design: UQ-1 (Buscar pasajes relacionados) is U-17; UQ-2 (sending in an AI mode with a version without vectors) is allowed, retrieval then uses the exact text only and the S-12 card says so; UQ-3 is the S-03 text of "Textos (WI-039)"; UQ-4 is the cut-off note of U-5.

### S-13: anatomía

From top to bottom:

- The top bar (unchanged: i-menu "Abrir chats guardados", the title "Charlar" and the active version). While messages are selected, the contextual bar of U-11 replaces it.
- The chat log "Conversación" (role log).
- The pinned card slot: the S-12 card (U-6) or the S-14 card (U-10), one at a time, S-14 first.
- The compose field (U-4): a textarea of 48 dp minimum height that grows up to 5 lines, and the send button.
- The mode list box button (U-2), 48 dp, directly below the field. While messages are selected, this button and the field are hidden.
- The tab bar with three tabs (Leer, Charlar current, Ajustes).

### Lista de modo

- The button shows the current mode ("Buscar" or "Buscar en detalle") and i-chev-down in --type-label. Its TalkBack name is "Modo: <modo>. Cambiar modo".
- The popup opens upwards over the compose field. Each option row is at least 56 dp, with the label in --type-body weight 600 and the description in --type-caption --muted; the chosen row is weight 700 with a trailing i-check.
- Choosing Buscar or Buscar en detalle closes the popup, sets the button label, announces "Modo: <modo>" in a polite live region and returns the focus to the button. Choosing Pensamiento profundo does nothing (U-2).
- The three descriptions: "Palabras exactas y referencias, en tu teléfono y sin conexión." for Buscar; "La IA amplía tu pregunta y responde con versículos comprobados. Tu pregunta se envía al proveedor de IA." for Buscar en detalle; "llega en una versión posterior" for Pensamiento profundo. The Buscar en detalle description must not promise more than FR-049 (no round counts or seconds).

### Modo Buscar

- Mode: exact words and references only (FR-013, FR-015, FR-016, FR-038, FR-049). No vectors, no model, no network request and no key (FR-014, AC-FR014-01). It works the same offline: the results show no network notice.
- Submit: an empty or blank text does nothing. A reference opens S-02 at once (W-1, W-3); the chat keeps the bubble, and the block shows the referenced verse or verses as cards. A reference to a passage missing from the active version opens S-04 with the S-05 banner (as in "Referencia directa" of the TASK-037 section).
- Words: the block "Resultados · <versión>" lists the cards in canonical Bible order (U-5). The matched words are weight 700, ignoring accents, capitals and the old spellings of 1858 and 1909 (W-6, AC-FR038-01).
- Cut-off: the list shows up to the S-20 maximum. When more matches exist, the note "Se muestran las primeras 15 coincidencias. Puedes cambiarlo en Ajustes > Buscar." (with the number taken from the setting) follows the last card, with the text button "Ajustes de búsqueda" that opens S-20. Buscar shows no match count.
- Searching: if the results take longer than 300 ms, as in the TASK-037 section, three skeleton cards (shared .skel) and a polite live region "Buscando…" show.
- Empty: the .empty block "No se encontraron pasajes" with "Prueba con otras palabras o con una referencia, como «Juan 3:16»."
- Abrir capítulo (AC-FR015-02): switches to Leer and opens S-02 at that verse, with the brief --selection fade of the TASK-037 section; back returns to S-13 with the chat kept (Q11). Abrir capítulo is the only interactive part of the card (W-8), and the card's text opens no menu (Q1c).
- A version change in S-18 does not re-run old blocks, which keep their version label.
- The rules W-1, W-3, W-6, W-8, W-9, W-12 to W-17 and W-19 of the TASK-037 section stay. W-5 becomes the S-20 maximum with the cut-off note and drops "Ver las N coincidencias exactas". W-18 does not re-run anything when the download is done. W-21 follows UQ-1 (U-17). Z-7 (the S-20 maximum) now applies to the Buscar matches and to the retrieval of each query in Buscar en detalle (FR-013). Dropped: W-2, W-4, W-7 and the relevance calibration, W-10, W-11, W-20, the two section headers, "Relacionados con …", "Ir a …", the S-11 version-change re-run and "Ir a Leer".

### S-12 en S-13

- Placement (U-6): the shared .card pinned between the chat and the compose field, shown in Buscar en detalle (and Pensamiento profundo from Release 4) while the active version has no vectors. Never in Buscar, where search needs no vectors.
- The 11 states and the reasons of the TASK-037 section stay: offer, offer-mobile, offer-offline, offer-1858, downloading, paused, verifying, done, interrupted, failed and check-failed, with the "Motivos" table of the S-12 section. The offer body is the text of "Textos (WI-039)", which says that meanwhile the AI finds only verses with the same words as the question (UQ-2).
- Sending without vectors is allowed (UQ-2): retrieval uses the exact text only, and the card says so.
- Done: the card shows "Búsqueda por significado lista" and a close button, and nothing re-runs.
- The S-18 status line "Búsqueda por significado: requiere descarga" (Q6) opens S-13 in Buscar en detalle with this card.

### Modo Buscar en detalle

- The Reader's question is a bubble. One status line changes through the three phases of U-7, in a polite live region, with the Send button disabled. The 3 rounds and 60 s budget of FR-049 are not written in the copy.
- Failures reuse the "Fallos, reintento y tiempo agotado" table of the TASK-038 section (offline, auth, rate-limit, timeout), with the title "No se pudo obtener la respuesta". Offline also shows the system bar "Modo avión activado" and the extra text button "Buscar sin conexión" (U-18).
- Unavailable (U-19): when the search cannot run in an AI mode, the banner "La búsqueda no está disponible" shows with "Usar el modo Buscar" and "Reintentar".
- No verses (U-8): the empty block "No se encontraron versículos para tu pregunta" with "Prueba con otras palabras o usa el modo Buscar." and no request to the provider.
- A reference typed in this mode is a question to the provider, not a jump to S-02.
- The answer structure, the verified and dropped citations and the S-24 sheet are unchanged (TASK-038).

### Pensamiento profundo

The third row of the mode list box. It is disabled with the reason "llega en una versión posterior" (AC-FR049-03; FR-050 belongs to Release 4 and has no screen). TalkBack reads "Pensamiento profundo, no disponible, llega en una versión posterior". It sends nothing and never changes the chat's mode.

### S-14 en los modos de IA

- Shown in any AI mode, also in a chat with messages, until acknowledged (U-10, WI-031), as the inline card of the TASK-038 section: the title "Antes de preguntar" and the body of the TASK-038 table, with "Entendido".
- Dialog variant before the first Crear prédica (U-12): the dialog "Antes de crear la prédica" with the body and the buttons of "Textos (WI-039)". Continuar goes on to "Creando la prédica…" and counts as acknowledged; Cancelar returns to the selection.

### Selección de mensajes y Crear prédica

Built in Release 2 (WI-050), by the user's decision of 2026-12-30. Release 1 has no message selection, no prédica dialog and no prédica message.

- Selection (U-11): a long-press starts it. TalkBack users get the action "Seleccionar mensaje" on each message. The contextual bar shows the close, the count, Copiar, Compartir and "Crear prédica". Copiar and Compartir follow U-12. The snackbar "Mensajes copiados" shows only on API 26 to 32 (as C-19).
- Crear prédica (U-12): the request runs inside S-13. The line "Creando la prédica…" shows and the actions of the bar are disabled while it runs. On success the prédica appears as a message (U-20) after the last selected message and the selection ends. On failure a .banner.is-error "No se pudo crear la prédica" shows with the reason, Reintentar and, for a rejected key, "Abrir ajustes de IA"; the selection is kept ("Tus mensajes siguen seleccionados. …"). The reasons are the four of the TASK-038 failure table, plus three added on 2026-12-29 (`docs/design/decisions.md`, answers 45 and 50): "Motivo: elegiste demasiados mensajes." (body "Elige menos mensajes y vuelve a intentarlo.", no Reintentar), "Motivo: el proveedor de IA tuvo un error." (body "Tus mensajes siguen seleccionados. Inténtalo de nuevo en unos minutos.") and "Motivo: ocurrió un error inesperado." (body "Tus mensajes siguen seleccionados. Inténtalo de nuevo."). Crear prédica is disabled until the selection holds a checked verse or a Buscar result (answer 34), and selecting is allowed while a question is answered (answer 51). A prédica cut by the provider shows the line "La prédica quedó incompleta porque el proveedor la cortó." under the dropped-citation note, with no Reintentar (answers 40 and 46).
- The prédica message (U-20): label, title, sections and chips as in U-20. Verified chips open S-15 (C-8). A dropped citation is never a link and never appears in the copy; the group F note reads "Se omitieron N citas que no pudieron verificarse" (singular "Se omitió 1 cita que no pudo verificarse") with Detalles. It is a draft: no sermon project is created (FR-051).
- With "Guardar historial" off, the prédica stays in the chat only for the session, like every message.

#### Formato de Copiar la prédica

Blocks are separated by a blank line, in this order:

1. The title.
2. "Texto base", then the verse text, then a new line "Efesios 2:8 (RV 1909)".
3. Each section heading on its own line followed by its paragraph; a paragraph with a chip ends " (Efesios 2:9-10, RV 1909)".
4. "Interpretación" and its text.
5. "Prédica · Evangeliza".

Dropped citations never appear. The snackbar "Prédica copiada" shows only on API 26 to 32. The mockup writes this text in a box that stands for the clipboard and writes nothing to the system.

### Llegadas a S-13

| Origen | Modo | Campo | ¿Se ejecuta? | AC |
| --- | --- | --- | --- | --- |
| Pestaña Charlar (chat nuevo) | Buscar | vacío | no | AC-FR049-01 |
| Barra de selección del lector, Buscar (S-02) | Buscar | el texto seleccionado | no | AC-FR048-04 |
| Preguntar a la IA (S-08) | Buscar en detalle | "<referencia> " | no (S-14 antes si nunca se vio) | AC-FR049-01, AC-FR014-01 |
| Buscar pasajes relacionados (S-08) | Buscar en detalle | "Pasajes relacionados con <referencia>" | no (S-14 antes si nunca se vio) | AC-FR049-01 |
| Línea de estado de S-18 (Q6) | Buscar en detalle, con la tarjeta S-12 | vacío | no | AC-FR045-01 |
| Chat guardado (S-16) | el modo guardado del chat | el chat | no | AC-FR034-02 |
| «Buscar sin conexión» (banner sin conexión) | Buscar | el mismo texto | sí | AC-FR021-01 |
| «Usar el modo Buscar» (banner no disponible) | Buscar | el mismo texto | sí | AC-FR017-01 |

### Estados (WI-039)

#### Estados de charlar.html

The file declares 27 states, in this order (the first is what the tab opens). The ids of the TASK-038 table (notice, empty, from-verse, sending, answer, dropped, dropped-details, offline, auth, rate-limit, timeout) keep their meaning, with the changes below.

| id | Qué muestra | AC |
| --- | --- | --- |
| buscar-empty | an empty chat in Buscar: the block "Busca en la Biblia"; the list box button "Buscar" | AC-FR049-01 |
| mode-menu | the popup of the list box open over the field; Buscar checked; Pensamiento profundo disabled with its reason | AC-FR049-01, AC-FR049-03 |
| buscar-from-selection | an arrival from the selection toolbar of the reader: the first 6 words of Génesis 1:3 in the field, nothing run | AC-FR048-04 |
| buscar-searching | the query "luz"; three skeleton cards; "Buscando…" | AC-FR013-01 |
| buscar-results | airplane mode; the query "luz"; the cards Génesis 1:3, 1:4 and 1:5 with "luz" in bold, "coincidencia exacta" and Abrir capítulo; the cut-off note under them (the sample shows the note in its place; a real list holds the 15 cards before it) | AC-FR013-01, AC-FR014-01, AC-FR015-01, AC-FR015-02, AC-FR038-01 |
| buscar-reference | the query "Juan 3:16" after returning from the reader; its card | AC-FR016-01 |
| buscar-empty-results | the query "qwerty"; "No se encontraron pasajes" | AC-FR013-01 |
| notice | an empty chat in Buscar en detalle and the S-14 card "Antes de preguntar" | AC-FR027-01 |
| empty | an empty chat in Buscar en detalle after the notice | AC-FR027-03 |
| from-verse | an empty chat with "Juan 3:16 " in the field, nothing sent | AC-FR049-01 |
| related | an empty chat with "Pasajes relacionados con Génesis 1:3" in the field, nothing sent | AC-FR049-01 |
| ai-no-vectors | an empty chat in Buscar en detalle with the S-12 offer card in the pinned slot | AC-FR045-01, AC-FR046-01 |
| sending | the question, the status line "Ampliando tu pregunta…", Send disabled | AC-FR049-02, AC-FR021-02 |
| answer | the question and the answer with three chips, Interpretación, Tradiciones and the footer | AC-FR019-01, AC-FR027-03 |
| dropped | the answer, the mention "Gálatas 2" as plain text and the note "Se omitieron 2 citas que no pudieron verificarse" | AC-FR020-01 |
| dropped-details | the same, with the details open | AC-FR020-01 |
| no-verses | a question with no verses found; no answer request; the empty block | AC-FR049-02 |
| unavailable | the banner "La búsqueda no está disponible" with "Usar el modo Buscar" and "Reintentar" | AC-FR017-01 |
| offline | the "Modo avión activado" line and the banner with its reason, Reintentar and "Buscar sin conexión" | AC-FR021-01 |
| auth | the banner with "Abrir ajustes de IA" and Reintentar | AC-FR021-03, AC-FR025-02 |
| rate-limit | the banner with the usage-limit reason | AC-FR021-01 |
| timeout | the banner with the timeout reason | AC-FR021-02 |
| select | two messages selected; the contextual bar with Copiar, Compartir and Crear prédica | AC-FR051-01 |
| predica-notice | the dialog "Antes de crear la prédica" over the selection | AC-FR051-01, AC-FR027-01 |
| creating | the line "Creando la prédica…" | AC-FR051-01 |
| create-error | airplane mode; the banner "No se pudo crear la prédica" with the reason and Reintentar; the selection kept | AC-FR051-01, AC-FR021-01 |
| predica | the question, the answer and the prédica message built from Efesios 2:8-10 and Santiago 2:17, with one dropped-citation note | AC-FR051-01, AC-FR051-02 |

#### Estados añadidos a screens/charlar.html (TASK-184)

The v2 page keeps its four state sections (`#filled`, `#empty`, `#loading`, `#error`, chosen by the URL hash) and adds figures that have their own ids, so a link such as `screens/charlar.html#predica-notice` reaches one. The wording is the approved text already listed above; the only new strings are the ones of answers 45 and 50 of `docs/design/decisions.md`.

| id | Section | Qué muestra | AC |
| --- | --- | --- | --- |
| predica-notice | filled | the dialog "Antes de crear la prédica" (Cancelar, Continuar) over the selection | AC-FR051-03, AC-FR014-03 |
| predica-disabled | filled | the selection without a checked verse or a Buscar result; Crear prédica disabled | AC-FR051-01 |
| predica-truncated | filled | a prédica cut by the provider: the dropped-citation note, then "La prédica quedó incompleta porque el proveedor la cortó."; no Reintentar | AC-FR051-01 |
| notice-empty | empty | the card "Antes de preguntar" in an empty AI chat | AC-FR014-03 |
| notice-chat | empty | the same card in a chat that already has messages | AC-FR014-03 |
| select-while-waiting | loading | a message selected while the answer is awaited; Crear prédica disabled | AC-FR051-01 |
| predica-too-many | error | "No se pudo crear la prédica" with "Motivo: elegiste demasiados mensajes."; no Reintentar | AC-FR051-01 |
| predica-server | error | the same title with "Motivo: el proveedor de IA tuvo un error." and Reintentar | AC-FR051-01 |
| predica-unknown | error | the same title with "Motivo: ocurrió un error inesperado." and Reintentar | AC-FR051-01 |

#### Estados de vector-download.html

The background is always S-13 in Buscar en detalle with Reina Valera 1909 active (the charlar top bar, the empty block of the AI chat, the card in the pinned slot, the compose field, the list box button "Buscar en detalle" and the three-tab bar). The only exception is offer-1858, which uses Reina Valera 1858 with no query. The 11 state ids and their descriptions of "Estados de vector-download.html" (TASK-037) stay, with these changes: no state shows a query or meaning results, and the captions that said "exact match still shown" say "el modo Buscar sigue disponible". The state done shows the card closing ("Cerrar aviso") and the chat open at charlar.html, state empty.

#### Estados de saved-chats.html

The ids of TASK-039 stay. Each row now shows the chat's mode (U-15).

### Matriz de estados (WI-039)

These rows replace the rows S-03 and S-11 to S-14 of "Matriz de estados (TASK-040)". "Sin conexión" means the device has no network.

| Pantalla | Carga | Vacío | Error | Sin conexión | Archivo y estados |
| --- | --- | --- | --- | --- | --- |
| S-03 Tarjeta de las pestañas | n/a: tarjeta estática | n/a: tarjeta estática | n/a: no muestra datos | n/a: no usa red | reader.html: first-run |
| S-11 Buscar | n/a: retirada, sin archivo | n/a: retirada, sin archivo | n/a: retirada, sin archivo | n/a: retirada, sin archivo | n/a: retirada, sin archivo (fusionada en S-13) |
| S-12 Descarga de vectores | downloading, verifying | n/a: la tarjeta existe solo mientras faltan los vectores | interrupted, failed, check-failed | offer-offline; interrupted ("Motivo: se perdió la conexión.") | vector-download.html (fondo: S-13 en Buscar en detalle): offer, offer-mobile, offer-offline, offer-1858, downloading, paused, verifying, done, interrupted, failed, check-failed |
| S-13 Charlar | buscar-searching, sending, creating | buscar-empty, buscar-from-selection, buscar-empty-results, empty, from-verse, related, no-verses | unavailable, auth, rate-limit, timeout, create-error (dropped y dropped-details son avisos, no errores) | buscar-results (sin aviso: Buscar no usa red), offline, create-error | charlar.html: buscar-empty, mode-menu, buscar-from-selection, buscar-searching, buscar-results, buscar-reference, buscar-empty-results, notice, empty, from-verse, related, ai-no-vectors, sending, answer, dropped, dropped-details, no-verses, unavailable, offline, auth, rate-limit, timeout, select, predica-notice, creating, create-error, predica |
| S-14 Aviso de privacidad | n/a: texto fijo | n/a: es un aviso | n/a: no tiene acciones que fallen | n/a: se muestra sin conexión igual | charlar.html: notice (tarjeta «Antes de preguntar» con «Entendido»), predica-notice (diálogo «Antes de crear la prédica») |

### Textos (WI-039)

P = "(aprobada)", se aprueba en TASK-131; R = reused "(aprobada)" string; SPEC = verbatim from SPEC.md. A cell with two values lists one status per string, in order.

| Pantalla | Elemento | Texto | Estado |
| --- | --- | --- | --- |
| S-03 | Título / cuerpo | Tres pestañas / Leer, Charlar y Ajustes. En Charlar buscas pasajes sin conexión o preguntas a la IA. Toca un versículo para guardarlo o resaltarlo. | (aprobada) |
| S-02, S-03 | Pestañas | Leer, Charlar, Ajustes; Navegación principal | (aprobada); (aprobada) |
| S-13 | Lista de modo (visible / TalkBack) | Buscar, Buscar en detalle / Modo: <modo>. Cambiar modo | SPEC; (aprobada) |
| S-13 | Opción Buscar | Buscar: Palabras exactas y referencias, en tu teléfono y sin conexión. | SPEC; (aprobada) |
| S-13 | Opción detalle | Buscar en detalle: La IA amplía tu pregunta y responde con versículos comprobados. Tu pregunta se envía al proveedor de IA. | SPEC; (aprobada) |
| S-13 | Opción profunda | Pensamiento profundo: llega en una versión posterior | SPEC |
| S-13 | TalkBack opción profunda | Pensamiento profundo, no disponible, llega en una versión posterior | (aprobada) |
| S-13 | Anuncio de modo | Modo: <modo> | (aprobada) |
| S-13 | Campo Buscar | Búsqueda (etiqueta); Busca unas palabras o una referencia (marcador); Buscar (botón) | (aprobada); (aprobada); (aprobada) |
| S-13 | Campo IA | Pregunta; Escribe tu pregunta sobre la Biblia; Enviar pregunta | (aprobada) |
| S-13 | Campo con un versículo | Juan 3:16 ; Pasajes relacionados con Génesis 1:3 | (aprobada, patrón); (aprobada) |
| S-13 | Vacío Buscar | Busca en la Biblia / Escribe unas palabras, como «Jesús lloró», o una referencia, como «Juan 3:16». Funciona sin conexión. | (aprobada) |
| S-13 | Vacío IA | Pregunta sobre la Biblia / La IA responde con versículos de Reina Valera 1909 que la app comprueba. Las citas comprobadas llevan la marca «Verificada». | (aprobada) |
| S-13 | Bloque de Buscar | Resultados · Reina Valera 1909; coincidencia exacta; Abrir capítulo | (aprobada); SPEC; (aprobada) |
| S-13 | Corte | Se muestran las primeras 15 coincidencias. Puedes cambiarlo en Ajustes > Buscar.; Ajustes de búsqueda | (aprobada); (aprobada) |
| S-13 | Carga Buscar | Buscando… | (aprobada) |
| S-13 | Sin resultados | No se encontraron pasajes / Prueba con otras palabras o con una referencia, como «Juan 3:16». | (aprobada) |
| S-13 | No disponible (IA) | La búsqueda no está disponible / Puedes seguir leyendo y usar el modo Buscar, que no la necesita. / Usar el modo Buscar; Reintentar | SPEC; (aprobada); (aprobada); (aprobada) |
| S-13 | Fases | Ampliando tu pregunta…; Buscando versículos…; Escribiendo la respuesta… | (aprobada) |
| S-13 | Sin versículos | No se encontraron versículos para tu pregunta / Prueba con otras palabras o usa el modo Buscar. | (aprobada) |
| S-13 | Sin conexión (IA) | the banner of the TASK-038 section and the text button «Buscar sin conexión» | (aprobada); (aprobada) |
| S-13 | Selección | 1 seleccionado / N seleccionados; Copiar mensajes; Compartir mensajes (TalkBack); Crear prédica; Mensajes copiados (snackbar, API 26 a 32); Cancelar selección; Seleccionar mensaje (acción de TalkBack); Seleccionado (estado oculto) | (aprobada); (aprobada); (aprobada); SPEC; (aprobada); (aprobada); (aprobada); (aprobada) |
| S-13 | Creando | Creando la prédica… | (aprobada) |
| S-13 | Fallo de prédica | No se pudo crear la prédica; the four «Motivo: …» reasons of the failure table of the TASK-038 section; «Tus mensajes siguen seleccionados. …» bodies: Conéctate y vuelve a intentarlo. (sin conexión), Revisa la clave en Ajustes > IA. (clave), Espera unos minutos y vuelve a intentarlo. (límite), Puedes volver a intentarlo. (tiempo); Reintentar; Abrir ajustes de IA | (aprobada); (aprobada) |
| S-13 | Mensaje de prédica | Borrador creado con IA a partir de N mensajes (singular 1 mensaje); Texto base; Introducción; Desarrollo; Aplicación; Conclusión; Interpretación; Copiar; Compartir; Copiar prédica / Compartir prédica (TalkBack); Prédica copiada | (aprobada); (aprobada); SPEC; (aprobada); (aprobada); (aprobada) |
| S-14 | Diálogo de prédica | Antes de crear la prédica / Los mensajes que elegiste y sus versículos se envían al proveedor de IA elegido en Ajustes > IA. Este aviso también está en Ajustes > IA. / Cancelar / Continuar | (aprobada) |
| S-12 | Oferta en modo de IA | Búsqueda por significado / Buscar en detalle usa la búsqueda por significado. Para Reina Valera 1909 hace falta descargar un archivo de unos 12 MB, una sola vez. Mientras tanto, la IA solo encuentra versículos con las mismas palabras de tu pregunta. | (aprobada); (aprobada) |
| S-20 | Leyenda del máximo | Se aplica a los resultados de Buscar y de Buscar en detalle. | (aprobada) |
| S-16 | Modo en fila | Buscar / Buscar en detalle | SPEC |

#### Adiciones y sustituciones al inventario de textos (WI-039)

- The strings of the table above are added to "Inventario de textos (TASK-040)" with the Pantalla and Estado shown, and the Tipo (visible, etiqueta TalkBack, marcador de posición, snackbar) of the TASK-040 rules. S-13 and S-14 strings of charlar.html, S-12 strings of vector-download.html and the S-16 mode line (saved-chats.html) are the files that change.
- Replaced strings: the S-03 title and body ("Cuatro pestañas" and the tab list), the tab label "Buscar" of every tab bar, the S-12 offer body, the sending line "Buscando versículos y esperando la respuesta…" (now the three phases), and the S-14 trigger text "primera pregunta" (now the first message in an AI mode).
- The S-11 table of "Inventario de textos (TASK-040)" stays as the history of the retired screen; its file buscar.html is deleted in WI-039.
- The TASK-041 browser copy check is not re-run in WI-039 (its script is not committed). It is a TASK-131 review point.

### AC de las maquetas (WI-039)

charlar.html (the annotations 1 to 15 of "AC de las maquetas (TASK-038)" stay; annotation 13 now reads "Aviso único antes del primer mensaje en un modo de IA"; changed by decision 31, WI-031):

| N | AC | Texto |
| --- | --- | --- |
| 16 | AC-FR049-01 | Lista de modo debajo del campo; Buscar es el modo predeterminado. |
| 17 | AC-FR049-01, AC-FR049-02, AC-FR049-03 | Menú de modos; Pensamiento profundo deshabilitado con «llega en una versión posterior». |
| 18 | AC-FR049-01, AC-FR014-01 | Buscar: tarjetas en el chat, sin red, vectores, proveedor ni clave. |
| 19 | AC-FR015-01, AC-FR038-01 | Tarjeta: referencia, texto con las palabras marcadas, «coincidencia exacta», orden bíblico. |
| 20 | AC-FR015-02 | Abrir capítulo abre el lector en el versículo. |
| 21 | AC-FR016-01 | Una referencia abre el pasaje y queda su tarjeta. |
| 22 | AC-FR015-01 | Buscando, sin resultados y corte en el máximo (Ajustes > Buscar). |
| 23 | AC-FR048-04 | Llegada desde la selección del lector: texto en el campo, nada enviado. |
| 24 | AC-FR045-01, AC-FR046-01 | Tarjeta S-12 en un modo de IA con una versión sin vectores. |
| 25 | AC-FR017-01 | «La búsqueda no está disponible» en un modo de IA; Buscar sigue. |
| 26 | AC-FR049-02, AC-FR013-01 | Tres fases de la espera; máximo 3 rondas y 60 s en total. |
| 27 | AC-FR049-02 | Sin versículos: no se pide respuesta al proveedor. |
| 28 | AC-FR021-01 | Sin conexión: «Buscar sin conexión» pasa a Buscar con el mismo texto. |
| 29 | AC-FR051-01 | Barra de selección: Copiar, Compartir y Crear prédica. |
| 30 | AC-FR051-01, AC-FR021-01 | Fallo al crear la prédica; la selección se mantiene. |
| 31 | AC-FR051-01, AC-FR051-02, AC-FR019-01 | La prédica es un mensaje: secciones fijas, chips «Verificada», Copiar y Compartir. |
| 32 | AC-FR020-01, AC-FR051-02 | Citas omitidas en la prédica: nota con Detalles. |

vector-download.html: the annotations 1 to 8 stay; the note reads "La tarjeta vive dentro de S-13 en los modos de IA (WI-039)". saved-chats.html: a new legend item "Cada chat muestra su modo (U-15)" with AC-FR034-02.

### Accesibilidad (WI-039)

- **Lista de modo:** the button has `aria-haspopup="listbox"` and `aria-expanded`, a 48 dp target and the name "Modo: Buscar. Cambiar modo". The popup is `role="listbox"` with `role="option"` rows of at least 56 dp; the chosen row has `aria-selected="true"`, weight 700 and an icon, so it is not shown by colour alone. Pensamiento profundo uses `aria-disabled="true"`, stays focusable and is never removed from the order. Escape, back or a tap outside closes the popup and focus returns to the button.
- **Tarjetas de Buscar:** they follow the TASK-037 rules (as corrected by Z-22). The "coincidencia exacta" chip is read after the reference. Abrir capítulo is its own node.
- **Selección:** each message exposes the action "Seleccionar mensaje". In selection each message is a toggle (`aria-pressed`) and the count is announced politely. The selected state has an icon and a border, not colour alone. The close button is named "Cancelar selección", and Copiar and Compartir have the names "Copiar mensajes" and "Compartir mensajes".
- **Mensaje de prédica:** h3 for the title and h4 for each section; the chips follow C-8; the footer buttons are 48 dp and named "Copiar prédica" and "Compartir prédica".
- **Regiones en vivo (polite):** the phases, "Creando la prédica…", "Respuesta lista" and "Buscando…". Banners are role alert.
- **Escala del sistema al 200 %:** the list box label wraps, the popup scrolls, the count of the selection bar wraps (`flex:1; min-width:0`), and the footer of the prédica wraps.
- **Movimiento reducido:** the spinner and the popup transition become static.
- **Contraste:** only the pairs of the Contrast table are used; WI-039 adds no pair.

### Plan de maquetas (WI-039)

Common rules: only the per-file parts and the phone markup change; the text between the markers `mk-shared-css`, `mk-sprite` and `mk-shared-js` stays byte for byte equal to reader.html (v1); the Bible text comes verbatim from the BIBLE arrays of existing mockups; the per-file CSS uses tokens only; `data-ann` goes on non-void elements; every legend item matches its marker; no external resource.

- charlar.html (S-13, S-14): the 27 states of "Estados de charlar.html"; the popup, the contextual bar, the Buscar cards, the prédica message, the dialog and the S-12 card are drawn there. The tab bar has three buttons and the Buscar routing branch is removed.
- vector-download.html (S-12): the background of "Estados de vector-download.html"; the 11 state ids stay; the done state closes at charlar.html.
- The sweep: the Buscar tab button is deleted from every tab bar (annotations, answer-sheet, citation-preview, history, note-editor, reader, saved-chats, settings, settings-about, settings-ai, settings-privacy, settings-reading, settings-search, settings-versions, verse-menu), so every `nav.tabbar` ends with three buttons, and the `buscar.html` routes are removed from first-run, saved-chats and the settings files, answer-sheet and citation-preview. reader.html carries the S-03 text of "Textos (WI-039)". settings-search.html carries the S-20 legend and the link to charlar.html in the state buscar-results. verse-menu.html opens charlar.html in the states from-verse and related. saved-chats.html shows the mode line of every row.
- index.html: the Buscar section is deleted; the Charlar section holds charlar.html (data-screens "S-13 S-14", one link per state, 27), vector-download.html, citation-preview.html, answer-sheet.html and saved-chats.html; 19 cards in total (one per own-file row).
- buscar.html is deleted in WI-039.

### Cobertura de AC (WI-039)

| AC | Archivo y anotaciones |
| --- | --- |
| AC-FR013-01 | charlar.html 22, 26 |
| AC-FR014-01 | charlar.html 18 |
| AC-FR015-01 | charlar.html 19, 22 |
| AC-FR015-02 | charlar.html 20 |
| AC-FR016-01 | charlar.html 21 |
| AC-FR017-01 | charlar.html 25 |
| AC-FR019-01 | charlar.html 1, 2, 31 |
| AC-FR020-01 | charlar.html 6, 7, 32 |
| AC-FR021-01 | charlar.html 8, 12, 28, 30 |
| AC-FR021-02 | charlar.html 9, 14 |
| AC-FR021-03 | charlar.html 10 |
| AC-FR025-02 | charlar.html 11 |
| AC-FR034-02 | saved-chats.html, the legend item added in WI-039 |
| AC-FR038-01 | charlar.html 19 |
| AC-FR045-01 | charlar.html 24; vector-download.html 1 to 8 |
| AC-FR046-01 | charlar.html 24; vector-download.html 1 to 8 |
| AC-FR048-04 | charlar.html 23 |
| AC-FR049-01 | charlar.html 16, 17, 18 |
| AC-FR049-02 | charlar.html 17, 26, 27 |
| AC-FR049-03 | charlar.html 17 |
| AC-FR051-01 | charlar.html 29, 30, 31 |
| AC-FR051-02 | charlar.html 31, 32 |

AC-FR027-03 is met by the approval block at the end of this document.

### Correcciones (WI-039)

The line numbers are those of this file at commit 827e2f2, before WI-039. They supersede the stale statements; the stale lines are not edited, except the index sections that were edited in place (U-1).

| Línea | Afirmación anterior | Corrección |
| --- | --- | --- |
| :24 | The bottom bar has four tabs | Three tabs: Leer, Charlar, Ajustes (edited in place). |
| :112, :553, :555, :570, :571, :1993, :2127, :2128 | S-03 "Cuatro pestañas", the tab list with Buscar, and the S-03 matrix row | Edited in place for :112, :553, :555, :570 and :571 (S-03 strings "(aprobada)"); the matrix row and the inventory rows of :1993, :2127 and :2128 are replaced by "Matriz de estados (WI-039)" and "Textos (WI-039)". |
| :1111-:1121 | S-11 is a tab root with its title, query box, submit, clear, focus (W-20), default block, back with a kept query, and version re-run | S-11 is retired. U-4 and U-5 apply (field, submit and results are in S-13); W-20 and the version re-run are dropped. |
| :1129, :1145 | "Back returns to S-11" | Back returns to S-13 with the chat kept. |
| :1148 | "S-11 keeps the query" | The bubble stays in the chat and no pinned card is shown. |
| :1159, :1161 | The S-12 card is inside S-11, directly under the query box | U-6: a pinned slot in S-13, in the AI modes only. |
| :1293 | The tab bar shows Buscar as current in buscar.html and vector-download.html | buscar.html is deleted; the tab bar has three tabs and Charlar is current in vector-download.html. |
| :1362 | S-13 entries | U-17. |
| :1366, :1367, :1369 | The input, the empty chat and the sending line | U-4, U-7 and the strings of "Textos (WI-039)". |
| :1414 | S-14 shows "the first time the Charlar tab opens" | U-10: before the first message in an AI mode (changed by decision 31, WI-031: any AI mode until acknowledged). |
| :1427 | "as Abrir capítulo does in S-11" | As in S-13 in Buscar mode. |
| :1673 | S-16 background shows the Charlar tab bar of four tabs | Three tabs. |
| :1675 | The S-16 row content | U-15: each row also shows its mode. |
| :1710 | "The reader, Buscar and Charlar use it" | "The reader and Charlar use it" (edited in place). |
| :2001-:2004 | The matrix rows S-11 to S-14 | "Matriz de estados (WI-039)". |
| :2047 | "Leer, Buscar and Ajustes as tab labels are aprobada" | Leer, Charlar and Ajustes are tab labels; Buscar and Buscar en detalle are SPEC mode names (FR-049). |
| :2465 and the S-11 table below it | The copy table of S-11 | Kept as history; its file buscar.html is deleted. |
| :3222-:3230 | The index groups Buscar (buscar.html, vector-download.html) and Charlar | The index has no Buscar group; vector-download.html moves to the Charlar group. |
| :3230, :3238 | "20 cards", "21 archivos" | 19 cards and 20 files (19 own-file rows plus index.html). |

### Points for the user (WI-039)

- The S-03 text, every "(aprobada)" string of "Textos (WI-039)" and the sample prédica prose are confirmed at TASK-131.
- The data shapes of U-3 (the stored mode of a chat) and U-20 (a prédica saved with its chat) are schema changes that WI-031 and WI-032 submit for approval.
- Long-press is the only way to start a selection, and it has no visible hint (TalkBack has an action). A visible entry, for example in S-24, is not proposed.
- The sample of buscar-results shows the cut-off note under three cards to show its place; a real list holds up to the S-20 maximum before the note.
- The TASK-041 browser copy check is not re-run; the copy inventory of the changed files is covered by "Textos (WI-039)" and "Correcciones (WI-039)" only.
- The Kotlin code still shows four tabs (TopLevelTab.kt, TabsCard.kt) until TASK-139.

## Approval of the single-screen design (WI-039)

TASK-131 (AC-FR027-03, AC-FR049-01, AC-FR051-01). The user reviews the WI-039 changes of this document and the mockups opened from `docs/design/index.html`.

- Approved by: gamug
- Approved on: 2026-12-18
- Approved commit: d92e845 (the head of PR #75 when the user approved it; the only later change is the status wording of the strings, "propuesta" to "aprobada")

Mockups reviewed: `index.html`, `charlar.html`, `vector-download.html`, `reader.html`, `saved-chats.html`, `settings-search.html`, `verse-menu.html` and the three-tab bar of the other files; `buscar.html` is deleted.

### Decisions of the review (WI-039)

- The user approved the single-screen design on 2026-12-18 with U-1 to U-20 and the proposed copy as written, including the S-03 card text and the answers to the questions of the session (list box below the chat box, Buscar without vectors, Charlar as the tab name, prédica as a chat message).

Approved: every "(propuesta)" of the WI-039 changes became "(aprobada)" in this file and in the mockups. No UI or backend task of WI-024, WI-025 (card parts) or WI-029 to WI-032 starts before this block is filled.
