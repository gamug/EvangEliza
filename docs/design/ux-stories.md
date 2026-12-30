# UX stories

Stories that touch the screens converted by WI-043 (`US-004`, `US-005`, `US-006`, `US-010`): charlar, citation-preview, answer-sheet, settings-ai, saved-chats, settings-privacy, and the Preguntar a la IA entry of the verse menu. Each keeps its ID from `docs/PRODUCT.md` and lists the acceptance criteria of `.sdd/SPEC.md` that WI-043 covers. The decisions already approved in `docs/DESIGN.md` are not repeated here. The v2 pages in `screens/` do not exist yet, so `Screens` names the approved mockups that WI-043 converts.

## `US-004` — Find a passage from an idea

- **Card**: As a Reader, I want to type words or a reference and get matching verses offline, so that I can find a passage I partly remember.
- **Requirements**: `FR-013`, `FR-014`, `FR-015`, `FR-016`, `FR-017`, `FR-049`
- **Acceptance criteria**: `AC-FR013-01`, `AC-FR014-01`, `AC-FR014-02`, `AC-FR015-01`, `AC-FR015-02`, `AC-FR016-01`, `AC-FR017-01`, `AC-FR049-01`
- **Main flow**: In Charlar, with the effort mode "Buscar", the Reader types words or a Bible reference and submits. The local reference and exact-text search runs without network access, vectors, a provider, or an API key. Up to 15 verses containing the words are listed within 2 seconds as result cards in the chat. Each card shows its reference, its text with the matched words marked, "coincidencia exacta", and a button to open the chapter, which opens the reader at that verse. When the query is a valid reference such as "Juan 3:16", that passage opens in addition to the exact-text results. No search makes a network request.
- **When something goes wrong**: When the embedding model or the index cannot be loaded, the AI modes show "La búsqueda no está disponible", and reading and the "Buscar" mode keep working.
- **Screens**: `screens/charlar.html` (converted from the approved mockup `charlar.html`)

## `US-005` — Ask a biblical question with trustworthy references

- **Card**: As a Reader, I want AI answers whose references I can open and trust, so that the AI never invents Scripture.
- **Requirements**: `FR-010`, `FR-014`, `FR-018`, `FR-019`, `FR-020`, `FR-021`, `FR-022`, `FR-025`, `FR-049`, `FR-051`
- **Acceptance criteria**: `AC-FR010-01`, `AC-FR014-03`, `AC-FR018-01`, `AC-FR019-01`, `AC-FR020-01`, `AC-FR021-01`, `AC-FR021-02`, `AC-FR021-03`, `AC-FR022-01`, `AC-FR025-02`, `AC-FR049-02`, `AC-FR049-03`, `AC-FR051-01`, `AC-FR051-03`
- **Main flow**: The Reader writes a question in Charlar, or taps a verse and chooses "Preguntar a la IA" in the verse menu (`FR-010`, `UC-005` trigger), and picks the effort mode below the chat box. In "Buscar en detalle", with a provider and key configured, the provider expands the query over the local indexes (at most 3 rounds, at most 4 provider calls, 60 seconds in total) and the answer is shown. The request holds only the question and the retrieved verses with their context, each verse with a verse-ID tag, under the approved Análisis bíblico instructions. Only citations found in the retrieved verses are shown as interactive references; tapping one opens a preview with an open-chapter button. A citation that was not retrieved is not shown as a link. "Pensamiento profundo" is shown disabled with "llega en una versión posterior" before Release 4, and selecting it sends nothing. The Reader can select one or more messages, is offered Copiar, Compartir, and "Crear prédica", and a structured preaching text in Spanish appears as a message in the chat with Copiar and Compartir, with no sermon project created. No key appears in the chat or in any message.
- **When something goes wrong**: When the provider fails or the device is offline, the reason is shown in Spanish and the question stays for retry. When the provider does not answer within 60 seconds, the reason is shown in Spanish and the question stays for retry. When the provider returns an authentication error, the Reader is pointed to the AI settings. Before the first message in an AI mode, with or without earlier messages, the card "Antes de preguntar" says what is sent; before the first Crear prédica the dialog "Antes de crear la prédica" does (`AC-FR014-03`, `AC-FR051-03`), and Crear prédica is disabled until the selection holds a checked verse or a Buscar result. When a prédica fails, the banner "No se pudo crear la prédica" shows the reason (no connection, too many messages, provider error, unexpected error) and keeps the selection.
- **Screens**: `screens/charlar.html`, `screens/citation-preview.html`, `screens/answer-sheet.html`, `screens/verse-menu.html` (converted from the approved mockups of the same names)
- **Release**: selecting messages and Crear prédica (`FR-051`, `AC-FR051-01`, `AC-FR051-03`) are built in Release 2 (WI-050); the rest is Release 1.

## `US-006` — Choose an AI provider

- **Card**: As a Reader, I want to pick a provider and use my own key, so that I control which AI service I use.
- **Requirements**: `FR-023`, `FR-024`, `FR-025`
- **Acceptance criteria**: `AC-FR023-01`, `AC-FR024-01`, `AC-FR025-02`, `AC-FR051-03` (the privacy sentence also says that Crear prédica sends the chosen messages)
- **Main flow**: In the provider list in Settings, the Reader selects a provider (for example Google Gemini) and its URL and model are set without being shown. The Reader may enter their own key; when they ask a question, the request uses that key. The key is never written to logs and never shown in the chat or in a message.
- **When something goes wrong**: When a request fails with an authentication error, the Reader is pointed to the AI settings (`AC-FR021-03`, see `US-005`).
- **Screens**: `screens/settings-ai.html` (converted from the approved mockup `settings-ai.html`)

## `US-010` — Control my saved chats

- **Card**: As a Reader, I want to delete saved conversations or stop saving them, so that I control my data.
- **Requirements**: `FR-034`, `FR-035`
- **Acceptance criteria**: `AC-FR034-01`, `AC-FR034-02`, `AC-FR035-01`, `AC-FR035-02`, `AC-FR035-03`
- **Main flow**: With "Guardar historial" on, a conversation that ends is stored and listed in the saved chats. With it off, a finished conversation is not stored. The Reader can delete one conversation and confirm, and only that one is removed. The Reader can choose "Borrar todo" and confirm, and no conversation remains on the device.
- **When something goes wrong**: When a deletion fails, the data is kept and an error is shown.
- **Screens**: `screens/saved-chats.html`, `screens/settings-privacy.html` (converted from the approved mockups of the same names)
