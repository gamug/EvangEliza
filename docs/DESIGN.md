# Evangeliza design

This document is the UX/UI design of Release 1 (FR-027, WI-013). TASK-032 creates only the Decisions section, from the brainstorming session with the user. The screen inventory, the visual system, the per-screen specifications and the mockups are written in the later tasks of WI-013 (TASK-033 and after), and only after the user confirms this section.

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
- The bottom bar has four tabs: Leer, Buscar, Argumentar and Ajustes.
- Saved chats live in a history drawer inside Argumentar, opened from the top-left menu icon like the history of ChatGPT and Claude (new chat, rename, delete).
- Reading history and the bookmarks and notes list live in a drawer inside Leer.
- Q12: Release 1 has a simple list of bookmarks and notes (book, chapter and verse, and a snippet of the note). Recommended. It is confirmed again in TASK-068.

### Group C: reader

- Layout: paragraph flow with small superscript verse numbers, and every verse is still tappable. Recommended.
- Chapters: swipe left and right with visible previous and next buttons. The book picker is a full-screen sheet with a book grid grouped into Old and New Testament, then a chapter grid. Recommended.
- Font size: 7 steps from 14 to 30 sp, and the default line spacing is 1.5 times the size, with a small setting for tighter or looser lines. The system font scale is respected.
- Decorative initial: the first letter of the first verse of each book (chapter 1 only) is a large blackletter initial, in the style of the alphabet image the user referenced.
- The referenced image is hand-drawn third-party artwork, so the glyphs are not copied. The mockups use an open-license blackletter display font with a similar character, and the user chooses among two or three candidates in the mockup review. Candidates to propose: UnifrakturCook, Pirata One and Grenze Gotisch, all under the SIL Open Font License. The chosen font is a bundled font, so its license is recorded in TASK-042.
- Highlights: 4 soft highlight colors that work on the three themes. A bookmark shows as a small ribbon icon and a note as a dot in the margin, so color is never the only signal. Recommended.
- The sepia palette is designed in TASK-034.

### Group D: verse menu

- The verse menu is a bottom sheet with Copiar versículo, Compartir, Marcar, Nota and Resaltar. Recommended.
- The user can select several verses, by tapping more verses to extend the selection, and the sheet acts on the whole selection. Recommended.
- Copiar versículo copies the text and then, on a new line, the reference and the version, for example "Génesis 1:1 (RV 1909)". A range is joined and shown as "Génesis 1:1-3". Recommended.
- Q11: Añadir a sermón is shown but disabled in Release 1, with an explanation that it arrives in a later release. Recommended. It is confirmed again in TASK-068.

### Group E: Buscar

- One query box serves meaning, reference and exact words. Exact matches appear in a short section "Coincidencias exactas" above the meaning results, and a reference such as "Juan 3:16" jumps to the verse. Recommended.
- Relevance is shown as a thin bar plus a word label: Muy relevante, Relevante or Posible, so color is not the only signal. Recommended.
- The maximum result count (default 15) is changed in Ajustes under Buscar, from 5 to 30, and not on the search screen. Recommended.
- The one-time vector download is a card in Buscar that explains the size and Wi-Fi use, with progress, pause and retry. Recommended.

### Group F: Argumentar

- Layout: the user's messages are bubbles and the assistant's answers are full width, like a document. Each cited verse is a tappable chip with the "Verificada" label shown only for citations the app confirmed. Recommended.
- Dropped citations: a quiet note under the answer, "Se omitieron N citas que no pudieron verificarse", with a details link. Recommended.
- Answer structure: a quoted verse is an indented serif block with its reference, the explanation is normal text, and the interpretation sits under a labelled "Interpretación" heading. Recommended.
- Failure and privacy: an inline error with "Reintentar", a one-time notice before the first message that the question and the verses are sent to the provider, and the same as a small line in the AI section of Ajustes. Recommended.
- The preview sheet is a bottom sheet that shows the answer with its citations and the actions Copiar, Compartir and Guardar. Recommended.

### Group G: Settings

- Section order: Versiones, Lectura, Buscar, IA, Privacidad, and Licencias y acerca de. Recommended.
- The API key field is masked with a show and hide eye, and a status line says "Usando la clave incluida" or "Usando tu clave". Recommended.

### Group H: first run

- The first import shows a calm full-screen progress with the app mark and a short message with no verse text. It shows its steps (preparing the text, indexing) and an estimated progress, and the reader opens at Génesis 1 when it ends. Recommended.
- There is no welcome carousel. A single short dismissible card on the reader explains the four tabs and is never shown again. Recommended.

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

This section lists every Release 1 screen, sheet, dialog and state (TASK-033, AC-FR027-03, AC-FR002-01). Visible Spanish titles that are not given in SPEC.md are proposals, marked "(propuesta)", until the user approves them in TASK-042.

Count rule: only the rows with a file name in the Mockup column are their own view and have their own file under `docs/design/`. Rows marked "estado en X" are states shown inside X and have no file of their own. TASK-041 checks that the number of `docs/design/*.html` files equals the own-file rows plus `index.html`.

General back rule: system back closes the topmost dialog, then a sheet, then a drawer. After that it pops the tab's own stack. At a tab root it follows Q11 (see the screen decisions below). Snackbars (DESIGN.md:73) are not views and not back entries.

| ID | Nombre | Tipo | FR | AC | Entrada | Atrás | Mockup |
|---|---|---|---|---|---|---|---|
| S-01 | Preparando tu Biblia (importación inicial) (propuesta) | full screen, no bottom bar | FR-002, FR-027 | AC-FR002-01, AC-FR027-01 | first launch with no imported version (PLAN.md:140, :280) | no in-app back; system back leaves the app; import is transactional and idempotent (PLAN.md:280) | first-run.html (TASKS.md:417) |
| S-02 | Lector (capítulo) (propuesta) | Leer tab root | FR-002, FR-003, FR-004, FR-005, FR-011 | AC-FR002-01, AC-FR003-01, AC-FR004-01, AC-FR004-02, AC-FR005-01, AC-FR011-01 | launch at the last position (AC-FR005-01); end of S-01 at Génesis 1 (DESIGN.md:68); Leer tab; S-04, S-06, S-07, S-11, S-15 | start destination: system back exits the app (arrivals from other tabs follow Q11) | reader.html (TASKS.md:363) |
| S-03 | Tarjeta de las cuatro pestañas (propuesta) | card on S-02, shown once (DESIGN.md:69) | FR-027 | AC-FR027-01 | first S-02 after S-01 | not a back entry; dismissed only by its close control, never shown again | estado en reader.html |
| S-04 | Selector de libro y capítulo (propuesta) | full-screen: book grid grouped Antiguo/Nuevo Testamento, then chapter grid, then optional verse grid (DESIGN.md:32; Q3) | FR-003, FR-007 | AC-FR003-01, AC-FR003-02, AC-FR007-01 | tap the book and chapter title in the S-02 top bar (Q3) | verse grid to chapter grid to book grid, then close to S-02 unchanged | picker.html (TASKS.md:364) |
| S-05 | Pasaje no disponible (propuesta) | banner inside S-04 (Q8) | FR-003 | AC-FR003-02 | a passage not in the active version (history, typed reference, citation, version change) | the picker opens on available books/chapters; close leaves the reading position unchanged (SPEC.md:179) | estado en picker.html |
| S-06 | Historial de lectura (propuesta) | tab 1 of the Leer drawer (DESIGN.md:26; Q2) | FR-005 | AC-FR005-02 | menu icon top-left in S-02 | closes the drawer | history.html (TASKS.md:365) |
| S-07 | Marcadores y notas (propuesta) | tab 2 of the Leer drawer; simple list (DESIGN.md:27) | FR-011 | AC-FR011-01, AC-FR011-02 | the same drawer | closes the drawer | annotations.html (TASKS.md:380) |
| S-08 | Menú del versículo (propuesta) | bottom sheet, multi-select (DESIGN.md:41-42); eight actions: Copiar versículo, Guardar, Resaltar (4 colours), Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, Añadir a sermón (disabled, DESIGN.md:44), Compartir | FR-010, FR-011, FR-012 | AC-FR010-01, AC-FR010-02, AC-FR011-01, AC-FR011-02, AC-FR012-01 | tap a verse in S-02 (reader only, Q1c) | closes the sheet and clears the selection | verse-menu.html (TASKS.md:377); highlight colours and the "No se pudo guardar" snackbar are states here |
| S-09 | Editor de nota (propuesta) | bottom sheet (Q12) | FR-011, FR-012 | AC-FR011-01, AC-FR012-01 | Añadir nota in S-08; a note in S-07 | discard dialog if text is unsaved (DESIGN.md:73) | note-editor.html (TASKS.md:379) |
| S-10 | Confirmar quitar marca (propuesta) | dialog (destructive choice, DESIGN.md:73) | FR-011 | AC-FR011-02 | an already-applied action in S-08 (PRODUCT.md:136-137) | back = Cancelar | estado en note-editor.html (TASKS.md:379) |
| S-11 | Buscar | Buscar tab root: one query box, "Coincidencias exactas" above the meaning results, relevance bar plus label (DESIGN.md:48-49) | FR-013, FR-014, FR-015, FR-016, FR-017, FR-038, FR-046 | AC-FR013-01, AC-FR014-01, AC-FR015-01, AC-FR015-02, AC-FR016-01, AC-FR017-01, AC-FR038-01, AC-FR046-01 | Buscar tab; "Buscar pasajes relacionados" in S-08 | Q11 | buscar.html (TASKS.md:392) |
| S-12 | Descarga de vectores (propuesta) | card inside S-11 with size, Wi-Fi, progress, pause and retry (DESIGN.md:51) | FR-045, FR-046 | AC-FR045-01, AC-FR045-02 (failed-check state), AC-FR046-01 | active version without vectors (Q6) | not a back entry | vector-download.html (TASKS.md:393) |
| S-13 | Argumentar | Argumentar tab root: user bubbles, full-width answers, "Verificada" chips, dropped-citation note, "Interpretación" heading, inline error with "Reintentar" (DESIGN.md:55-58) | FR-018, FR-019, FR-020, FR-021, FR-022, FR-025, FR-034 | AC-FR019-01, AC-FR020-01, AC-FR021-01, AC-FR021-02, AC-FR021-03, AC-FR025-02, AC-FR034-02 | Argumentar tab; Preguntar a la IA in S-08; a chat from S-16 | Q11 | argumentar.html (TASKS.md:404) |
| S-14 | Aviso de privacidad (propuesta) | inline card above the input of an empty chat with "Entendido", shown once (DESIGN.md:58; Q9) | FR-018, FR-027 | AC-FR027-01 | the first question ever | not a back entry | estado en argumentar.html |
| S-15 | Vista previa de cita (propuesta) | bottom sheet: verse, reference, Abrir capítulo (PRODUCT.md:708; Q10) | FR-019 | AC-FR019-01 | tap a "Verificada" chip in S-13 | closes the sheet | citation-preview.html (TASKS.md:405) |
| S-24 | Hoja de la respuesta (propuesta) | bottom sheet: the answer with Copiar, Compartir, Guardar (DESIGN.md:59; Q10) | FR-019, FR-034 | AC-FR019-01, AC-FR034-01 | answer actions in S-13 | closes the sheet | answer-sheet.html (new, Q10) |
| S-16 | Chats guardados (propuesta) | Argumentar drawer, top-left menu icon: new chat, rename, delete, Borrar todo, Guardar historial; delete and Borrar todo confirm in a dialog (DESIGN.md:25, :73; TASKS.md:418) | FR-034, FR-035 | AC-FR034-01, AC-FR034-02, AC-FR035-01, AC-FR035-02, AC-FR035-03 | menu icon in S-13 | closes the drawer (a dialog closes first) | saved-chats.html (TASKS.md:418) |
| S-17 | Ajustes | Ajustes tab root list; order Versiones, Lectura, Buscar, IA, Privacidad, Licencias y acerca de (DESIGN.md:63) | FR-027 | AC-FR027-01 | Ajustes tab | Q11 | settings.html (new, Q5) |
| S-18 | Versiones | sub-screen; license note per version; the 1858 alert as a confirm dialog (PRODUCT.md:100-101, DESIGN.md:73); "No se pudo cargar esta versión" snackbar; vectors status line (Q6) | FR-006, FR-007, FR-008, FR-009, FR-045 | AC-FR006-01, AC-FR006-02, AC-FR007-01, AC-FR007-02, AC-FR008-01, AC-FR009-01 | S-17 | back to S-17 | settings-versions.html (TASKS.md:419) |
| S-19 | Lectura | sub-screen: theme, 7 font steps 14 to 30 sp, line spacing (DESIGN.md:33) | FR-004 | AC-FR004-01, AC-FR004-02 | S-17 | back to S-17 | settings-reading.html (TASKS.md:419) |
| S-20 | Buscar (ajustes) (propuesta) | sub-screen: maximum results 5 to 30, default 15 (DESIGN.md:50) | FR-013 | AC-FR013-01 | S-17 | back to S-17 | settings-search.html (new, Q5) |
| S-21 | IA | sub-screen: provider list; masked key with an eye toggle; status "Usando la clave incluida" or "Usando tu clave"; privacy line; remove-key dialog (DESIGN.md:58, :64, :73) | FR-023, FR-024, FR-025 | AC-FR023-01, AC-FR024-01, AC-FR024-02, AC-FR025-02, AC-FR021-03 (target) | S-17; the authentication error in S-13 (PRODUCT.md:252) | back to the screen it came from (S-17, or S-13 per Q11) | settings-ai.html (TASKS.md:419) |
| S-22 | Privacidad | sub-screen: Guardar historial, Borrar todo with a dialog | FR-026, FR-034, FR-035 | AC-FR034-01, AC-FR035-01 | S-17 | back to S-17 | settings-privacy.html (TASKS.md:419) |
| S-23 | Licencias y acerca de | sub-screen; third-party licenses incl. fonts | FR-008, FR-027 | AC-FR027-01 | S-17 | back to S-17 | settings-about.html (new, Q5) |

File count: the file names fixed by TASKS.md:363-419 are 16 (reader, picker, history, verse-menu, note-editor, annotations, buscar, vector-download, argumentar, citation-preview, first-run, saved-chats, settings-versions, settings-reading, settings-ai, settings-privacy). The answers add 4 (settings.html, settings-search.html, settings-about.html, answer-sheet.html). That makes 20 own-file rows (S-03, S-05, S-10 and S-14 are states and have no file). With `index.html` the folder `docs/design/` holds 21 HTML files. TASK-041 must use this count: its text (TASKS.md, TASK-041 Action) states the rule "the inventory count plus the index" and no number.

### Screen decisions (TASK-033)

Each decision below was recorded on 2026-12-16. "Confirmed by the user" means the user answered the question. "Default, to be confirmed at the TASK-042 review" means the orchestrator applied a default that the user has not yet confirmed.

- Q1, 2026-12-16, confirmed by the user: the verse menu has the seven FR-010 labels verbatim in FR-010 order plus Compartir as an eighth action. "Marcar" in Group D becomes Guardar and "Nota" becomes Añadir nota. SPEC.md and PRODUCT.md are unchanged.
- Q1b, 2026-12-16, default, to be confirmed at the TASK-042 review: Preguntar a la IA opens a new chat in S-13 with the reference in the input, not sent. Buscar pasajes relacionados opens S-11 with the verse text as the query and runs it.
- Q1c, 2026-12-16, default, to be confirmed at the TASK-042 review: the verse menu opens from the reader only in Release 1.
- Q2, 2026-12-16, confirmed by the user: one Leer drawer from a top-left menu icon (the same as Argumentar) with two tabs, Historial and Marcadores y notas. history.html and annotations.html each show one tab.
- Q3, 2026-12-16, default, to be confirmed at the TASK-042 review: the picker opens by tapping the book and chapter title in the S-02 top bar. The steps are book, chapter and an optional verse grid that can be skipped.
- Q4, 2026-12-16, default, to be confirmed at the TASK-042 review: version and reading controls are only in Ajustes > Versiones and Lectura, with no extra view.
- Q5, 2026-12-16, confirmed by the user: the root list settings.html plus six sub-screens, adding settings-search.html and settings-about.html. The bottom bar stays visible on the sub-screens. License notes are in S-18 and third-party licenses (fonts) in S-23.
- Q6, 2026-12-16, default, to be confirmed at the TASK-042 review: S-18 shows a status line "Búsqueda por significado: requiere descarga" with a button to the S-12 card. The download runs only from the S-12 card.
- Q7, 2026-12-16, default, to be confirmed at the TASK-042 review: the model loads in the background after the reader opens, and S-11 shows "Preparando la búsqueda…" until it is ready.
- Q8, 2026-12-16, default, to be confirmed at the TASK-042 review: S-05 is a banner in picker.html. The picker opens on available books and chapters and the reader stays put. There is no new file.
- Q9, 2026-12-16, default, to be confirmed at the TASK-042 review: S-14 is an inline card above the input of an empty chat with "Entendido", a state in argumentar.html.
- Q10, 2026-12-16, confirmed by the user: two sheets, citation-preview.html (verse, reference, Abrir capítulo) and a new answer-sheet.html (the answer with Copiar, Compartir, Guardar). Guardar saves the answer as a note attached to the chat; this part is to be confirmed in TASK-042.
- Q11, 2026-12-16, default, to be confirmed at the TASK-042 review: back returns to the origin tab with its state kept. At the root of Buscar, Argumentar or Ajustes back goes to Leer. At the Leer root back exits the app.
- Q12, 2026-12-16, default, to be confirmed at the TASK-042 review: the note editor is a bottom sheet, and back with unsaved text shows a discard dialog.

## Navigation map

```text
Arranque
├── sin versión importada → S-01 Preparando tu Biblia → S-02 Génesis 1 (Reina Valera Gómez 2004) + S-03 (una vez)
└── con datos → S-02 en la última posición (AC-FR005-01)

Barra inferior (DESIGN.md:24): Leer | Buscar | Argumentar | Ajustes (oculta en S-01 y S-04)

Leer
└── S-02 Lector
    ├── menú top-left → cajón con pestañas
    │   ├── S-06 Historial → entrada → S-02 en ese pasaje
    │   └── S-07 Marcadores y notas → elemento → S-02 en el versículo
    ├── título libro/capítulo → S-04 libro → capítulo → (versículo opcional) → S-02
    │   └── pasaje inexistente → banner S-05
    ├── deslizar o botones anterior/siguiente → capítulo vecino (DESIGN.md:32)
    └── tocar versículo(s) → S-08 Menú del versículo
        ├── Copiar versículo → portapapeles + snackbar (formato DESIGN.md:43)
        ├── Guardar
        ├── Resaltar (4 colores) → S-02 con indicador
        ├── acción ya aplicada → S-10 Confirmar quitar marca
        ├── Añadir nota → S-09 Editor de nota
        ├── Preguntar a la IA → S-13
        ├── Buscar pasajes relacionados → S-11
        ├── Añadir a sermón → deshabilitado con explicación (DESIGN.md:44)
        └── Compartir

Buscar
└── S-11 Buscar
    ├── consulta → Coincidencias exactas + resultados → capítulo → S-02 en el versículo (AC-FR015-02)
    ├── referencia ("Juan 3:16") → S-02 en el versículo + resultados (DESIGN.md:48)
    └── versión sin vectores → tarjeta S-12

Argumentar
└── S-13 Argumentar
    ├── menú top-left → S-16 Chats guardados
    ├── primer mensaje → S-14 (una vez)
    ├── chip Verificada → S-15 Vista previa de cita → Abrir capítulo → S-02
    ├── acciones de la respuesta → S-24 Hoja de la respuesta
    └── error de autenticación → S-21 (AC-FR021-03)

Ajustes
└── S-17 Ajustes
    ├── S-18 Versiones
    ├── S-19 Lectura
    ├── S-20 Buscar
    ├── S-21 IA
    ├── S-22 Privacidad
    └── S-23 Licencias y acerca de
```

Old tab names in PRODUCT.md map to the Group B tabs: "La Biblia" (PRODUCT.md:50, TASKS.md:340) = Leer; "Search tab" (PRODUCT.md:161) = Buscar; "Chat tab" (PRODUCT.md:199) = Argumentar; "Settings" = Ajustes (DESIGN.md:23-24); Settings → Bible → Version (PRODUCT.md:90) = Ajustes > Versiones; Settings → AI (PRODUCT.md:238) = Ajustes > IA; Settings → Privacy and Chat history (PRODUCT.md:464) = Ajustes > Privacidad and the saved-chats drawer.

## First-run flow

1. First launch with no version in the database shows S-01. The CSV texts are copied into the assets at build time and imported on first launch (PLAN.md:140; the Q8 text delivery is still pending approval in TASK-047). The importer runs off the UI thread, is transactional and idempotent, and leaves no partial version (PLAN.md:280). All three versions are imported (PLAN.md:285).
2. S-01 shows the app mark, a short message with no verse text, its steps (preparing the text, indexing) and an estimated progress (DESIGN.md:68). Its error state with retry is specified in TASK-039 (TASKS.md:417).
3. The default active version is Reina Valera Gómez 2004 (adr.md:174). Its model and vectors ship in the install (adr.md:180; docs/spikes/rsk-018-play-size.md, section "Delivery chosen"), so offline search works from the first launch (adr.md:184).
4. Model loading runs off the UI thread (PLAN.md:110, :135). Per Q7 it loads in the background after the reader opens, and S-11 shows "Preparando la búsqueda…" until it is ready.
5. When the import ends the reader opens at Génesis 1 (DESIGN.md:68; PRODUCT.md:54). There is no welcome carousel. The single dismissible card S-03 explains the four tabs and is never shown again (DESIGN.md:69).
6. The AI uses the included key until the Reader enters their own (PRODUCT.md:249). S-14 appears before the first question (DESIGN.md:58).
7. Later launches skip S-01 and S-03 and restore the last position (AC-FR005-01).

## Requirement mapping

| FR | Pantallas | Parte no visual y motivo |
|---|---|---|
| FR-002 | S-01, S-02 | local database (WI-015) |
| FR-003 | S-02, S-04, S-05 | 1-second render time is measured, not drawn |
| FR-004 | S-02, S-19 | – |
| FR-005 | S-02, S-06 | position persistence |
| FR-006 | S-18; applies to S-02, S-11, S-13 | persistence (AC-FR006-02) |
| FR-007 | S-18 (alert), S-04 (only New Testament books) | – |
| FR-008 | S-18, S-23 | AC-FR008-02 is the Play listing (WI-035), not an app screen |
| FR-009 | S-18 (snackbar) | keeping the previous version |
| FR-010 | S-08 | 200 ms timing |
| FR-011 | S-02, S-07, S-08, S-09, S-10 | version-independent verse ID |
| FR-012 | S-08, S-09 (snackbar) | no partial data (transaction) |
| FR-013 | S-11, S-20 | on-device embedding; 2-second timing |
| FR-014 | S-11 (offline, AC-FR014-01) | AC-FR014-02: no network request is a property tested in WI-023 and WI-033 |
| FR-015 | S-11 | – |
| FR-016 | S-11 → S-02 | reference parsing |
| FR-017 | S-11 (unavailable state) | – |
| FR-018 | S-13, S-14 | AC-FR018-01: retrieval and request content (WI-029) |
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
| FR-038 | S-11 ("Coincidencias exactas") | AC-FR038-02: text normalization (WI-022) |
| FR-045 | S-12, S-18 | AC-FR045-02: header check (WI-021); only its failure state is visible |
| FR-046 | S-12, S-11 (exact search stays available) | resume logic (WI-025) |

Completeness: the Release 1 requirements in SPEC.md:23-67 are FR-002 to FR-027 (26 requirements) plus FR-034, FR-035, FR-038, FR-045 and FR-046, which makes 31. FR-001 (initialization, SPEC.md:5-15) is excluded. The requirements FR-028 to FR-033, FR-036, FR-037 and FR-039 to FR-044 belong to later releases (SPEC.md:49-65) and are excluded. The disabled "Añadir a sermón" in S-08 points ahead to FR-030 (Release 2; DESIGN.md:44).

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

Three design questions use defaults that are not yet confirmed by the user. Each is recorded as "default, to be confirmed at the TASK-042 review". Q1 (default, to be confirmed at the TASK-042 review): the dark snackbar uses --inverse-surface #ece2d6 with --on-inverse #2a2220, while light and sepia keep #2a2220 and #fff7ee. Q2 (default, to be confirmed at the TASK-042 review): the verse number is 0.55 em with a 10 sp minimum. Q3 (default, to be confirmed at the TASK-042 review): a selected and highlighted verse keeps the highlight background and adds a 2 dp --accent ring.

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

Font families are placeholders until TASK-042, and no font file is added. --font-ui is `system-ui, -apple-system, "Segoe UI", Roboto, sans-serif` (Compose FontFamily.Default; final, group M). --font-read is `Georgia, "Iowan Old Style", "Palatino Linotype", serif` (FontFamily.Serif; placeholder, approved in TASK-042). --font-black is `"UnifrakturCook", "Old English Text MT", "Blackadder ITC", Georgia, serif` (placeholder; the CSS name is used only if installed locally, and nothing is downloaded).

Candidates for TASK-042, not added now (each is a bundled dependency with a license, and the user decides): for the initial, UnifrakturCook, Pirata One and Grenze Gotisch; for the reading serif, Source Serif 4 and Literata. The expected license of each is the SIL Open Font License 1.1, but the license of each is to be verified in TASK-042. Each candidate must cover Spanish: á é í ó ú ü ñ, Á É Í Ó Ú Ñ, ¿ ¡ « ».

Reading scale (--font-read): --type-read-body is --fs / --lh, weight 400, paragraph gap 0.9 em, hyphens auto. --type-read-title is 26/32, weight 600 (book name). --type-read-quote is 17 sp with line height 1.5 (25.5), weight 400 (the Argumentar quoted verse block, indented 16 dp).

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

The line-height steps --lh are 1.3, 1.5 (default) and 1.7; in Compose, lineHeight is x.em. The Spanish labels are "Ajustado", "Normal" and "Amplio" (propuesta); the final copy is in TASK-040. Theme and font size apply immediately and persist across restarts (AC-FR004-01, AC-FR004-02); persistence is non-visual (WI-014 and later).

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

TASK-035 (AC-FR027-03). These rules apply to every file under `docs/design/` (TASK-035 to TASK-041). They follow Decisions group K, the Visual system above and the reader preview the user approved on 2026-12-16. Visible Spanish strings that are not in SPEC.md are proposals, marked "(propuesta)" in the copy tables below, until TASK-042.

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
- No information is shown by color alone (group J): the current item is filled and bold and carries a hidden "lectura actual", selected tabs are underlined, and errors have an icon and words.
- Reduced motion (prefers-reduced-motion) turns off transitions and animations inside the phone.

### Audit

- Opening a file with `#audit=1` makes the shared script step through every state at 412 and 360 dp and at 100 % and 200 % scale. It reports any interactive element below 48 dp, any interactive element without an accessible name, and any element outside the screen width. It writes a block "mk-audit PASS" or "mk-audit FAIL" at the top of the page. Problems at 200 % are reported as AVISO and do not fail until TASK-040, which uses `#audit=strict`.

### Defaults to confirm at the TASK-042 review

The user has not answered the eight TASK-035 questions. The recommended option of each was applied on 2026-12-16 and is "default, to be confirmed at the TASK-042 review".

- Q-1 (icons): inline SVG line icons from the shared sprite, with no emoji and no XML namespace attribute, so the offline grep stays clean. Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-2 (the "Aa" button in the reader top bar): kept as a shortcut that opens Ajustes > Lectura (S-19); no new view. Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-3 (what the font step affects): reading text only (AC-FR004-02), so the picker and the history rows show no change; the 200 % scale shows large interface text. Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-4 (system scale): the Escala del sistema control (100 %, 200 %) and the `--ui-scale` multiplier are in the shared skeleton now, so it stays unchanged through TASK-040. Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-5 (history row): reference, time and a two-line snippet of the first verse in the active version. Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-6 (history entries not in the active version): kept, labelled "No está en Reina Valera 1858" with an icon, and they open S-05 on tap (AC-FR003-02). Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-7 (reader loading and read error): included as (propuesta) states, because the TASK-040 state matrix needs them. Default, to be confirmed at the TASK-042 review (2026-12-16).
- Q-8 (phone height): 19.5:9, which is 892 dp at 412 dp width and 780 dp at 360 dp, with the width fixed to 412 dp inside the bezel. Default, to be confirmed at the TASK-042 review (2026-12-16).

## Leer: lector, selector e historial (TASK-035)

TASK-035 specifies and mocks up S-02 and S-03 (reader.html), S-04 and S-05 (picker.html) and S-06 (history.html) for AC-FR027-03, AC-FR003-01, AC-FR003-02, AC-FR005-02 and AC-FR002-01. The shared rules are in Mockup conventions above. All Bible text is Reina Valera 1909 or 1858, copied verbatim from `bible/`.

### S-02 y S-03: reader.html

Purpose and entry: the reader and the one-time tab card, Screen inventory rows S-02 and S-03. S-02 is the Leer tab root and the launch destination (AC-FR005-01); S-03 is a card shown once after the first import.

- Top bar: menu button (opens history.html), a title button with the book, chapter and active version (opens picker.html) and the "Aa" shortcut (hint only; Q-2).
- Reading area: the book heading, "Capítulo N", then the verses as one paragraph with small verse numbers and, at the start of Génesis, the decorative initial. Anterior and Siguiente pills (48 dp) sit under the text; a horizontal swipe also moves between chapters (hint only).
- S-03 card: "Cuatro pestañas" with the explanation and an "Entendido" text button, above the tab bar, only in the first-run state.
- Tab bar: Leer (current), Buscar, Argumentar and Ajustes, the canonical markup of the conventions.
- Loading and error blocks replace the reading area; the snackbar is created by the shared script.

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | Génesis 1:1-8 with the initial; Anterior disabled; Siguiente "Génesis 2" | AC-FR002-01, AC-FR003-01 |
| first-run | default plus the S-03 card | AC-FR027-01 |
| resume | Salmos 23:1-6 without the initial; "Salmos 22" and "Salmos 24" | AC-FR005-01 |
| offline | identical to default; no notice because the text is local | AC-FR002-01 |
| loading (propuesta) | skeleton bars, shown only if the load takes over 300 ms | AC-FR003-01 |
| error (propuesta) | "No se pudo abrir este capítulo" with Reintentar; the reading position does not change | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versión en la barra superior | Reina Valera 1909 | SPEC |
| Libro y capítulo | Génesis 1, Salmos 23 | datos |
| Texto bíblico | Génesis 1:1-8 and Salmos 23:1-6 from `bible/rv_1909.csv` | datos |
| Encabezado del capítulo | Capítulo 1 | (propuesta) |
| Botón del menú (TalkBack) | Abrir historial y marcadores | (propuesta) |
| Botón del título (TalkBack) | Génesis 1, Reina Valera 1909. Cambiar libro y capítulo | (propuesta) |
| Botón Aa (TalkBack) | Ajustes de lectura | (propuesta) |
| Número de versículo (TalkBack) | Versículo N. | (propuesta) |
| Navegación de capítulos | Anterior, Siguiente, Capítulos, Capítulo anterior, Capítulo siguiente | (propuesta) |
| Tarjeta S-03 | Cuatro pestañas; Leer, Buscar, Argumentar y Ajustes. Toca un versículo para guardarlo, resaltarlo o preguntar a la IA. | (propuesta) |
| Botón de la tarjeta | Entendido | (propuesta) |
| Pestañas | Leer, Buscar, Argumentar, Ajustes; Navegación principal | (propuesta) |
| Carga | Cargando Génesis 1 | (propuesta) |
| Error | No se pudo abrir este capítulo; Tu posición de lectura no cambió. Inténtalo de nuevo.; Reintentar | (propuesta) |

AC:

| N | AC | Texto |
| --- | --- | --- |
| 1 | AC-FR005-02 | Abre el cajón de Leer: Historial (S-06) y Marcadores y notas (S-07). |
| 2 | AC-FR003-01 | Libro, capítulo y versión activa; al tocarlo se abre el selector (S-04, Q3). |
| 3 | AC-FR002-01, AC-FR003-01, AC-FR005-01 | Capítulo con números de versículo en la versión activa, leído de la base de datos local; al abrir la app vuelve a la última posición. |
| 4 | AC-FR004-01, AC-FR004-02 | Tema, tamaño (14 a 30 sp) e interlineado se aplican al instante; en la app se cambian en Ajustes > Lectura (S-19). |
| 5 | AC-FR003-01 | Capítulo anterior y siguiente; también se desliza (grupo C). |
| 6 | AC-FR003-01 | Carga del capítulo (objetivo: menos de 1 s). |
| 7 | AC-FR027-01 | Error de lectura con Reintentar; la posición no cambia. |
| 8 | AC-FR027-01 | Tarjeta S-03 de las cuatro pestañas, una sola vez. |
| 9 | AC-FR027-01 | Barra inferior: Leer, Buscar, Argumentar, Ajustes (grupo B). |

Interactivo en la maqueta:

- The theme, font step, line height, width and scale controls change the page at once.
- Tapping a verse, or Enter on it, toggles the selection and shows a hint that S-08 opens (verse-menu.html, TASK-036). Escape clears the selection.
- Anterior, Siguiente and a horizontal swipe of more than 60 px show a hint with the neighbouring chapter.
- The title opens picker.html, the menu opens history.html, "Entendido" hides the card, Reintentar returns to the default state and the tabs show hints.
- Described only: persistence after a restart (AC-FR004-01, AC-FR004-02 and AC-FR005-01 are not visual) and the 1 second timing.

Changes from the preview:

- The screen is 412 dp wide inside the bezel (the preview was 396 dp inside its border) and 19.5:9 tall.
- SVG icons replace the emoji (Q-1) and the previous and next pills are 48 dp.
- The reader no longer contains the verse sheet, which moves to verse-menu.html in TASK-036; the preview's "Aa" snackbar is now a hint (Q-2).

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
| loading (propuesta) | skeleton heading and 18 skeleton cells | AC-FR027-01 |
| error (propuesta) | "No se pudo cargar la lista de libros" with Reintentar | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Libros, capítulos y versículos | the 66 and 27 book names, the chapter counts and the verse counts from `bible/` | datos |
| Títulos | Elegir libro, Elegir capítulo, Elegir versículo | (propuesta) |
| Pasos | Pasos, Libro, Capítulo, Versículo (opcional) | (propuesta) |
| Encabezados de testamento | Antiguo Testamento, Nuevo Testamento | (propuesta) |
| Botones de cierre y vuelta (TalkBack) | Cerrar el selector, Volver a los libros, Volver a los capítulos | (propuesta) |
| Lectura actual (TalkBack) | , lectura actual | (propuesta) |
| Cuenta de capítulos | Juan · 21 capítulos | (propuesta) |
| Etiquetas de números (TalkBack) | Capítulo N, Versículo N | (propuesta) |
| Omitir | Leer Juan 3 completo; El versículo es opcional. | (propuesta) |
| Nota de 1858 | Reina Valera 1858 contiene solo el Nuevo Testamento. | (propuesta) |
| Aviso S-05, libro | Este pasaje no está en Reina Valera 1858; Salmos 23 no existe en esta versión. Elige un libro disponible; tu lectura sigue en Mateo 1. | (propuesta) |
| Aviso S-05, capítulo | Juan no tiene capítulo 22; En Reina Valera 1909, Juan tiene 21 capítulos. Elige uno; tu lectura sigue en Génesis 1. | (propuesta) |
| Carga y error | Cargando libros; No se pudo cargar la lista de libros; Inténtalo de nuevo.; Reintentar | (propuesta) |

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

Estados:

| id | Qué muestra | AC |
| --- | --- | --- |
| default | four entries with Reina Valera 1909 snippets | AC-FR005-02 |
| nt-active | Génesis 1 and Salmos 23 labelled "No está en Reina Valera 1858"; they open S-05 | AC-FR003-02 |
| empty (propuesta) | "Tu historial está vacío" | AC-FR005-02 |
| loading (propuesta) | five skeleton rows | AC-FR027-01 |
| error (propuesta) | "No se pudo cargar el historial" with Reintentar | AC-FR027-01 |

Textos:

| Elemento | Texto | Estado |
| --- | --- | --- |
| Versiones | Reina Valera 1909, Reina Valera 1858 | SPEC |
| Referencias y versículos | Génesis 1, Salmos 23, Juan 3:16, Mateo 1 and their first verses from `bible/` | datos |
| Cajón | Leer, Cerrar, Contenido del cajón | (propuesta) |
| Pestañas | Historial, Marcadores y notas | (propuesta) |
| Grupos | Hoy, Ayer, Esta semana | (propuesta) |
| Horas | 9:41 a. m., 8:15 a. m., 9:02 p. m., lun. | (propuesta) |
| Etiquetas de las filas (TalkBack) | Salmos 23, hoy, 8:15 a. m.; with 1858 the label adds ", no está en Reina Valera 1858" | (propuesta) |
| Entrada no disponible | No está en Reina Valera 1858 | (propuesta) |
| Vacío | Tu historial está vacío; Los capítulos que leas aparecerán aquí. | (propuesta) |
| Carga y error | Cargando historial; No se pudo cargar el historial; Reintentar | (propuesta) |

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
