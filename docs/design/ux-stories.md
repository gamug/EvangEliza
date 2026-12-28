# UX stories

Stories that touch the screens converted by WI-043: charlar, citation-preview, answer-sheet, settings-ai, saved-chats, settings-privacy, and the Preguntar a la IA entry of the verse menu. Each keeps its ID from `docs/PRODUCT.md` and lists the acceptance criteria of `.sdd/SPEC.md` that WI-043 covers. The decisions already approved in `docs/DESIGN.md` are not repeated here. The v2 pages in `screens/` do not exist yet, so `Screens` names the approved mockups that WI-043 converts.

## `US-005` — Ask a biblical question with trustworthy references

- **Card**: As a Reader, I want AI answers whose references I can open and trust, so that the AI never invents Scripture.
- **Requirements**: `FR-019`, `FR-020`, `FR-021`, `FR-025`, `FR-049`, `FR-051`
- **Acceptance criteria**: `AC-FR019-01`, `AC-FR020-01`, `AC-FR021-01`, `AC-FR021-02`, `AC-FR021-03`, `AC-FR025-02`, `AC-FR049-02`, `AC-FR049-03`, `AC-FR051-01`
- **Main flow**: The Reader writes a question in Charlar, or taps "Preguntar a la IA" in the verse menu of a verse (`UC-005` trigger), and picks the effort mode below the chat box. In "Buscar en detalle", with a provider and key configured, the provider expands the query over the local indexes (at most 3 rounds, at most 4 provider calls, 60 seconds in total) and the answer is shown. Only citations found in the retrieved verses are shown as interactive references; tapping one opens a preview with an open-chapter button. A citation that was not retrieved is not shown as a link. "Pensamiento profundo" is shown disabled with "llega en una versión posterior" before Release 4, and selecting it sends nothing. The Reader can select one or more messages, is offered Copiar, Compartir, and "Crear prédica", and a structured preaching text in Spanish appears as a message in the chat with Copiar and Compartir, with no sermon project created. No key appears in the chat or in any message.
- **When something goes wrong**: When the provider fails or the device is offline, the reason is shown in Spanish and the question stays for retry. When the provider does not answer within 60 seconds, the reason is shown in Spanish and the question stays for retry. When the provider returns an authentication error, the Reader is pointed to the AI settings.
- **Screens**: pending (approved mockups to convert: `charlar.html`, `citation-preview.html`, `answer-sheet.html`, `verse-menu.html`)

## `US-006` — Choose an AI provider

- **Card**: As a Reader, I want to pick a provider and use my own key, so that I control which AI service I use.
- **Requirements**: `FR-023`, `FR-024`, `FR-025`
- **Acceptance criteria**: `AC-FR023-01`, `AC-FR024-01`, `AC-FR025-02`
- **Main flow**: In the provider list in Settings, the Reader selects a provider (for example Google Gemini) and its URL and model are set without being shown. The Reader may enter their own key; when they ask a question, the request uses that key. The key is never written to logs and never shown in the chat or in a message.
- **When something goes wrong**: When a request fails with an authentication error, the Reader is pointed to the AI settings (`AC-FR021-03`, see `US-005`).
- **Screens**: pending (approved mockup to convert: `settings-ai.html`)

## `US-010` — Control my saved chats

- **Card**: As a Reader, I want to delete saved conversations or stop saving them, so that I control my data.
- **Requirements**: `FR-034`, `FR-035`
- **Acceptance criteria**: `AC-FR034-01`, `AC-FR034-02`, `AC-FR035-01`, `AC-FR035-02`, `AC-FR035-03`
- **Main flow**: With "Guardar historial" on, a conversation that ends is stored and listed in the saved chats. With it off, a finished conversation is not stored. The Reader can delete one conversation and confirm, and only that one is removed. The Reader can choose "Borrar todo" and confirm, and no conversation remains on the device.
- **When something goes wrong**: When a deletion fails, the data is kept and an error is shown.
- **Screens**: pending (approved mockups to convert: `saved-chats.html`, `settings-privacy.html`)
