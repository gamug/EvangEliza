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
