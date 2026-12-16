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
