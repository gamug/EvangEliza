# Technical Discovery Specification Package

## Application: Evangeliza

- **Project Name**: Evangeliza
- **Document Version**: `0.1.0`
- **Author**: gamug

---

## 1. Executive Summary & Vision

- **Problem Statement**: Spanish-speaking Christians and preachers lack a free Android app that unites a well-designed Bible reader, offline reference and exact-word search, on-device semantic retrieval for the AI modes, AI-assisted reasoning that never invents Scripture references, and a sermon workspace.
- **Vision**: A free Spanish Bible study companion for Android covering Leer → Investigar → Comprender → Predicar. The AI helps people discover, understand, connect, and organize Scripture; it never replaces Scripture with AI-generated interpretation. Every reference shown comes from the loaded Bible text.
- **Success Metrics**: (1) Search quality: for a fixed set of test queries (word queries such as "Jesús lloró" in the `Buscar` mode, and meaning queries such as "El perdón de los enemigos" in the local retrieval step of the `Buscar en detalle` mode), the expected reference appears in the top 5 results; the query set and pass threshold are defined with the test plan. (2) Citation integrity: 100% of AI citations rendered as links exist in the loaded Bible (checked by an automated test).
- **Personas**:
  - **Reader (everyday Christian)**: reads, searches, saves verses and asks questions. Pain points: finding a passage from a remembered idea, trusting AI answers.
  - **Preacher (pastor)**: prepares and delivers sermons. Pain points: gathering passages and context, structuring an outline, using the same tool in the pulpit, often without connectivity.

Both personas have equal weight. The Preacher uses every Reader use case.

**Data in the repository** (`bible/`): three public or permission-licensed Reina Valera files, each with a title and license header followed by `Verse ID, Book Name, Book Number, Chapter, Verse, Text`:

| File | Version | Coverage | License |
| :--- | :--- | :--- | :--- |
| `rv_1858.csv` | Reina Valera 1858 | New Testament only | Public domain |
| `rv_1909.csv` | Reina Valera 1909 | Full Bible | Public domain |
| `rvg_2004.csv` | Reina Valera Gómez 2004 | Full Bible | Free for non-profit use only; the app must stay free |

Reina Valera 1960 is excluded until permission is obtained.

**Boundaries**

- **Inside the system**: the Android app, the local database of Bible text, the on-device embedding index and search, local user data (bookmarks, highlights, notes, chats, sermons, settings).
- **Outside the system**: the LLM providers (DeepSeek, OpenAI, Google Gemini, Anthropic Claude) and the Google Play Store.
- **Out of scope for this package**: character life summaries and AI-generated lessons, passage comparison, AI sermon review, accounts and cloud sync, a proxy server that hides the API key, an English UI, Reina Valera 1960.

---

## 2. Use Case Specifications

### Use Case `UC-001`: Read and Navigate the Bible

- **Primary Actor**: Reader
- **Secondary Actors**: Android OS (local storage)
- **Brief Description**: The Reader opens a book, chapter, and verse in the selected version and reads it as a digital book, choosing a light, dark, or sepia theme. The app remembers where they stopped.
- **Preconditions**:
  - The Bible data for the selected version is loaded in the local database.
- **Triggers**:
  - The Reader opens the app or taps "La Biblia".

#### Basic Flow (Happy Path)
1. The Reader opens the Bible tab.
2. The system shows the last-read passage, or the first book on first launch.
3. The Reader selects a book, then a chapter, then optionally a verse.
4. The system shows the chapter text with verse numbers, in the font size and theme from Settings.
5. The Reader scrolls, or moves to the previous or next chapter.
6. The system records the position in the reading history.

#### Alternate Flow `UC-001-ALT1`: Return to a Previous Passage
1. At step 3, the Reader opens the reading history and picks an entry.
2. The system shows that passage. The flow rejoins at step 5.

#### Alternate Flow `UC-001-ALT2`: Open Surrounding Verses
1. At step 4, the Reader opens verses around the current one.
2. The system shows them without losing the current position. The flow rejoins at step 5.

#### Exception Flow `UC-001-EX1`: Passage Not Available
1. At step 3, if the chosen passage does not exist in the selected version, the system shows a message and the available books or chapters.
2. The use case ends without changing the reading position.

#### Postconditions
- **Success**: The reading position and history are saved locally.
- **Failure**: The previous reading position is unchanged.

#### Non-Functional Constraints
- **Performance**: A chapter renders in under 1 second on a mid-range device.
- **Security**: No network access is needed.

---

### Use Case `UC-002`: Choose a Bible Version

- **Primary Actor**: Reader
- **Secondary Actors**: Android OS (local storage)
- **Brief Description**: The Reader selects Reina Valera 1858 (New Testament only), 1909, or Gómez 2004 in Settings. The choice applies to the reader, search results, chat citations, and sermon verses.
- **Preconditions**:
  - At least one version is installed in the app.
- **Triggers**:
  - The Reader opens Settings → Bible → Version.

#### Basic Flow (Happy Path)
1. The Reader opens the version list.
2. The system lists the installed versions with their license note.
3. The Reader selects a version.
4. The system sets it as active and keeps the current book, chapter, and verse when they exist in it.
5. The system shows the reader in the new version.

#### Alternate Flow `UC-002-ALT1`: Partial Version (New Testament Only)
1. At step 3, if the Reader selects Reina Valera 1858, the system shows an alert in Settings that the version contains only the New Testament.
2. The Reader confirms. The system lists only the available books in all book pickers. The flow rejoins at step 5.
3. If the current passage is an Old Testament passage, the system opens the first available book.

#### Exception Flow `UC-002-EX1`: Version Data Missing or Corrupt
1. At step 3, if the version data cannot be loaded, the system keeps the previous version.
2. The system displays "No se pudo cargar esta versión".

#### Postconditions
- **Success**: The selected version persists across restarts.
- **Failure**: The previous version stays active.

#### Non-Functional Constraints
- **Performance**: The switch completes in under 2 seconds.
- **Security**: The license note of each version is visible in the app (needed for the non-profit Gómez 2004 license).

---

### Use Case `UC-003`: Interact with a Verse

- **Primary Actor**: Reader
- **Secondary Actors**: Android OS (clipboard)
- **Brief Description**: Tapping a verse opens a menu to copy, bookmark, highlight in a color, add a personal note, ask the AI, find related passages, or add the verse to a sermon.
- **Preconditions**:
  - A verse is visible in the reader, search results, or a verified citation.
- **Triggers**:
  - The Reader taps a verse.

#### Basic Flow (Happy Path)
1. The Reader taps a verse.
2. The system shows the verse menu: Copiar versículo, Guardar, Resaltar, Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, Añadir a sermón.
3. The Reader picks an action.
4. The system performs it and stores the result locally (bookmark, highlight color, note text) or opens the target use case (`UC-005`, `UC-004`, `UC-010`).
5. The system shows the change on the verse.

#### Alternate Flow `UC-003-ALT1`: Remove a Mark
1. At step 3, the Reader picks an action already applied to the verse.
2. The system offers to remove it and removes it on confirmation.

#### Exception Flow `UC-003-EX1`: Storage Failure
1. At step 4, if the local write fails, the system displays "No se pudo guardar".
2. The use case ends without partial data.

#### Postconditions
- **Success**: The bookmark, highlight, or note is stored locally against a stable verse identifier that does not depend on the version.
- **Failure**: No change to stored data.

#### Non-Functional Constraints
- **Performance**: The menu opens in under 200 ms.
- **Security**: Notes stay on the device.

---

### Use Case `UC-004`: Search Passages by Words or Reference

- **Primary Actor**: Reader
- **Secondary Actors**: None (the local Bible text)
- **Brief Description**: In the `Buscar` mode of Charlar the Reader types words ("Jesús lloró") or a reference ("Juan 3:16") and gets the matching verses, with no generated theology. The search works offline and needs no vectors. Search by meaning (an idea such as "El perdón de los enemigos") belongs to the `Buscar en detalle` mode (`UC-005`), which uses the on-device embedding model and vector index.
- **Preconditions**:
  - The Bible text of the selected version is installed on the device.
- **Triggers**:
  - The Reader types a query in Charlar in Buscar mode (the Charlar screen has no separate search tab), or taps "Buscar pasajes relacionados".

#### Basic Flow (Happy Path)
1. The Reader enters a query and submits it.
2. The system checks whether the query is a Bible reference.
3. The system finds the verses of the selected version that contain the words.
4. The system shows up to the configured maximum (default 15) results in Bible order, each with the reference, the verse text with the matched words marked, and a button to open the chapter.
5. The Reader opens a result, which opens the reader at that verse (`UC-001`) or the verse menu (`UC-003`).

#### Alternate Flow `UC-004-ALT1`: Direct Reference Typed
1. At step 2, if the query is a valid Bible reference, the system opens that passage and also lists exact-text results.

#### Alternate Flow `UC-004-ALT2`: Exact Phrase Match
1. At step 3, the system marks the matches with a visible "coincidencia exacta" mark. Exact-text matching ships in the MVP and ignores accents, capitalization, and the old spellings of the 1858 and 1909 versions (for example, "fue" matches "fué" and "a" matches "á").

#### Exception Flow `UC-004-EX1`: Index or Model Unavailable
1. In `Buscar en detalle`, if the embedding model or index cannot be loaded, the system displays "La búsqueda no está disponible" and offers the `Buscar` mode and reading.
2. The use case ends without crashing.

#### Postconditions
- **Success**: Results shown; the query is not sent to any network service.
- **Failure**: Reader and other features stay usable.

#### Non-Functional Constraints
- **Performance**: Results appear within 2 seconds on a mid-range device (Android 8.0 or later).
- **Security**: Queries never leave the device.

---

### Use Case `UC-005`: Ask the AI to Reason About a Question

- **Primary Actor**: Reader
- **Secondary Actors**: LLM provider (selected in `UC-006`)
- **Brief Description**: In "Charlar" mode the Reader asks a biblical question. Charlar is one screen with an effort mode: "Buscar" (the default) runs the local search offline and shows the passages as result cards in the chat, "Buscar en detalle" lets the provider expand the query over the local indexes, and "Pensamiento profundo" adds an offline Bible knowledge graph (Release 4; shown disabled before). In the AI modes the app retrieves passages from the local Bible, sends them to the provider, and shows an answer whose citations were checked against the retrieved verses. The answer follows the "Análisis bíblico" rules. From Release 2 the Reader can also select messages and use "Crear prédica" to get a preaching text with Copiar and Compartir.
- **Preconditions**:
  - A provider and API key are configured (`UC-006`) (not needed in Buscar mode).
  - The device has internet access (not needed in Buscar mode).
- **Triggers**:
  - The Reader submits a question in the Charlar screen with an AI effort mode (Buscar en detalle or Pensamiento profundo), or taps "Preguntar a la IA" on a verse.

#### Basic Flow (Happy Path)
1. The Reader enters a question.
2. The system retrieves relevant verses (`UC-004`) and expands them with surrounding verses from the local database.
3. The system gives each retrieved verse a stable identifier and sends the question and passages to the provider.
4. The provider returns an answer with citations as verse identifiers.
5. The system checks every citation against the retrieved records and discards unverified ones.
6. The system shows the answer, distinguishing quotation, explanation, and interpretation, with each verified reference as an interactive element (preview and open chapter in Release 1; add to sermon arrives with Release 2 and find related with Releases 3 and 4).
7. The system saves the conversation locally.

#### Alternate Flow `UC-005-ALT1`: Interpretation Differs Between Traditions
1. At step 6, if the topic has significant disagreement, the answer labels interpretations as interpretations and notes the disagreement.

#### Exception Flow `UC-005-EX1`: Provider or Network Failure
1. At step 3 or 4, if the request fails (offline, invalid key, rate limit, timeout), the system displays the reason in plain Spanish.
2. The system keeps the question so the Reader can retry.

#### Exception Flow `UC-005-EX2`: Unverified Citation
1. At step 5, if a citation is not among the retrieved records, the system never renders it as a link and shows only verified references.

#### Postconditions
- **Success**: The conversation is stored locally and every link points to a real verse in the loaded Bible.
- **Failure**: No unverified reference is shown.

#### Non-Functional Constraints
- **Performance**: The app waits at most 60 seconds before showing a timeout.
- **Security**: The API key is never logged or shown in chat. The question and retrieved verses are sent to the selected provider.

---

### Use Case `UC-006`: Configure an AI Provider and API Key

- **Primary Actor**: Reader
- **Secondary Actors**: LLM provider
- **Brief Description**: The Reader picks a provider (DeepSeek, OpenAI, Google Gemini, Anthropic Claude) in a list widget. The app sets the provider's URL and model in the background and uses the key from the build configuration by default; the Reader may replace it with their own.
- **Preconditions**:
  - None.
- **Triggers**:
  - The Reader opens Settings → AI.

#### Basic Flow (Happy Path)
1. The Reader opens AI settings.
2. The system shows the provider list with the active provider selected.
3. The Reader selects a provider.
4. The system sets the matching URL and model without showing them.
5. The Reader optionally enters their own API key.
6. The system stores the choice and key on the device and confirms.

#### Alternate Flow `UC-006-ALT1`: Use the Default Key
1. At step 5, the Reader leaves the key blank and the system uses the default key from the build configuration.

#### Exception Flow `UC-006-EX1`: Key Rejected
1. When a request later returns an authentication error (`UC-005-EX1`), the system points the Reader back to this screen.

#### Postconditions
- **Success**: Provider and key persist across restarts; the Reader's key overrides the default.
- **Failure**: The previous provider and key remain.

#### Non-Functional Constraints
- **Performance**: Changes apply immediately.
- **Security**: The user's key is stored encrypted on the device. The default key is a provider-capped key, rotated with each release, and the Reader can override it; it can still be extracted from the app, so it is an accepted risk recorded as `RSK-009`. A proxy that hides it is planned for a later phase.

---

### Use Case `UC-007`: Explore Verse Context

- **Primary Actor**: Preacher
- **Secondary Actors**: None (context comes only from the local Bible text)
- **Brief Description**: For a selected verse or passage, "Explorar contexto" shows the immediate surrounding verses, the full chapter, and related passages, retrieved directly from the database.
- **Preconditions**:
  - The passage exists in the selected version.
- **Triggers**:
  - The Preacher chooses "Explorar contexto" from the verse menu.

#### Basic Flow (Happy Path)
1. The Preacher selects a verse.
2. The system shows the immediate context (the surrounding verses).
3. The system shows the full chapter with the selected verse marked.
4. The system lists related passages from semantic search (`UC-004`).
5. The Preacher adds any shown verse to a sermon or opens it.

#### Alternate Flow `UC-007-ALT1`: Interpretive Caution
1. At step 2, if the Preacher wants an explanation, the app offers an AI note on context (requires `UC-005` preconditions) clearly marked as AI-generated.

#### Exception Flow `UC-007-EX1`: Related Passages Unavailable
1. At step 4, if search is unavailable, the system shows only steps 2 and 3.

#### Postconditions
- **Success**: Nothing is stored unless the Preacher saves a verse.
- **Failure**: No data change.

#### Non-Functional Constraints
- **Performance**: Context appears within 1 second without network.
- **Security**: Context is never reconstructed by the AI.

---

### Use Case `UC-008`: Explore Cross-References and Topics

- **Primary Actor**: Preacher
- **Secondary Actors**: LLM provider
- **Brief Description**: For a passage or theme, the Preacher sees connected passages and thematic groups. Connections from a curated dataset or explicit quotations are labeled "Verificada"; AI-suggested connections are labeled "Sugerida por IA". Both link to real verses.
- **Preconditions**:
  - A passage or topic is chosen.
- **Triggers**:
  - The Preacher chooses "Referencias cruzadas" on a passage, or enters a topic.

#### Basic Flow (Happy Path)
1. The Preacher selects a passage or enters a topic.
2. The system shows verified connections from a curated cross-reference dataset.
3. The system shows semantic matches from the on-device index as "Sugerida por IA" when no curated data exists. Verified connections come from the OpenBible.info cross-reference dataset (CC BY, derived mainly from the public-domain Treasury of Scripture Knowledge); the app shows an attribution line, and its verse numbering must be validated against the three Reina Valera files before use.
4. For a topic, the system organizes the passages into groups (for example, el perdón de Dios, el perdón entre personas). Group labels may be provider-generated; supporting verses come only from retrieval.
5. The Preacher opens or adds any passage to a sermon.

#### Exception Flow `UC-008-EX1`: Provider Unavailable
1. At step 4, if the provider is unavailable, the system shows the verified and semantic results without groups.

#### Postconditions
- **Success**: Each connection is shown with its origin label.
- **Failure**: No unlabeled or unverified connection is shown.

#### Non-Functional Constraints
- **Performance**: Verified connections load offline.
- **Security**: Only verse text and the topic are sent to the provider.

---

### Use Case `UC-009`: Create a Sermon Project

- **Primary Actor**: Preacher
- **Secondary Actors**: Android OS (local storage)
- **Brief Description**: The Preacher starts a sermon from a theme, a passage, or a question, giving it a title, main text, theme, and goal. It becomes a project that collects verses, notes, chats, and an outline.
- **Preconditions**:
  - None.
- **Triggers**:
  - The Preacher taps "Preparar Predicación" → "Nuevo".

#### Basic Flow (Happy Path)
1. The Preacher chooses the starting point: por tema, por pasaje, or por pregunta.
2. The Preacher enters the theme, passage, or question and a title.
3. The system creates the project with its fields (title, main text, theme, goal, type, duration) and an empty outline.
4. The system opens the project workspace (`UC-010`).

#### Alternate Flow `UC-009-ALT1`: Use the Settings Defaults
1. At step 3, the system fills the type and duration from Settings (defaults: Expositivo, 30 minutos).

#### Exception Flow `UC-009-EX1`: Invalid Passage
1. At step 2, if the passage does not exist in the selected version, the system asks for a valid reference.

#### Postconditions
- **Success**: A sermon project is stored locally.
- **Failure**: No project is created.

#### Non-Functional Constraints
- **Performance**: Creation completes in under 1 second.
- **Security**: Sermons stay on the device.

---

### Use Case `UC-010`: Edit a Structured Sermon Outline

- **Primary Actor**: Preacher
- **Secondary Actors**: Android OS (local storage)
- **Brief Description**: The Preacher edits the outline as separate sections (introduction, context, main points, supporting passages, applications, conclusion), reorders them, and adds verses from the reader or search. The Preacher controls the interpretation.
- **Preconditions**:
  - A sermon project exists (`UC-009`).
- **Triggers**:
  - The Preacher opens a project, or uses "Añadir a sermón" on a verse.

#### Basic Flow (Happy Path)
1. The Preacher opens the project outline.
2. The system shows the sections as separate editable items.
3. The Preacher edits a section, adds or removes sections, or reorders them.
4. The Preacher adds a verse from the reader or from search results to a section.
5. The system saves each change as structured data.

#### Alternate Flow `UC-010-ALT1`: Add to the Current Study
1. At step 4, from a search result, the Preacher taps "Añadir al estudio actual" and the verse joins the active project without leaving the screen.

#### Exception Flow `UC-010-EX1`: Save Failure
1. At step 5, if the write fails, the system keeps the edit in memory, tells the Preacher, and retries.

#### Postconditions
- **Success**: Sections and their verses are stored as structured data; editing one section does not alter the others.
- **Failure**: The last saved state remains.

#### Non-Functional Constraints
- **Performance**: Edits save within 500 ms and the editor works offline.
- **Security**: Sermon data stays on the device.

---

### Use Case `UC-011`: Generate an AI-Suggested Sermon Outline

- **Primary Actor**: Preacher
- **Secondary Actors**: LLM provider
- **Brief Description**: Given a project's theme or passage, type (expositivo, temático, textual, biográfico, doctrinal) and duration, the app proposes a structured outline with supporting passages. The AI proposes; the Preacher accepts, edits, or discards each section.
- **Preconditions**:
  - A sermon project exists and a provider is configured with internet access.
- **Triggers**:
  - The Preacher taps "Sugerir bosquejo" in the workspace.

#### Basic Flow (Happy Path)
1. The Preacher chooses the sermon type and duration.
2. The system retrieves the main text with its context and related passages from the local Bible.
3. The system asks the provider for a structured outline citing only retrieved verse identifiers.
4. The system checks every citation as in `UC-005`.
5. The system shows the proposal as suggested sections, marked "Sugerido por IA".
6. The Preacher accepts, edits, or rejects each section; accepted sections join the outline (`UC-010`).

#### Alternate Flow `UC-011-ALT1`: Regenerate One Section
1. At step 6, the Preacher asks to regenerate one section; the other sections are untouched.

#### Exception Flow `UC-011-EX1`: Provider or Network Failure
1. At step 3, if the request fails, the system shows the reason and leaves the outline unchanged.

#### Postconditions
- **Success**: Only the sections the Preacher accepted are stored, each with verified citations.
- **Failure**: The outline is unchanged.

#### Non-Functional Constraints
- **Performance**: The app waits at most 90 seconds before showing a timeout.
- **Security**: Same as `UC-005`.

---

### Use Case `UC-012`: Deliver a Sermon in Preaching Mode

- **Primary Actor**: Preacher
- **Secondary Actors**: Android OS (screen control)
- **Brief Description**: Preaching mode shows the sermon as a distraction-free, large-type, high-contrast presentation with expandable supporting verses, quick access to notes, and a timer, fully offline.
- **Preconditions**:
  - A sermon project with at least one section exists.
- **Triggers**:
  - The Preacher taps "Modo Predicación".

#### Basic Flow (Happy Path)
1. The Preacher opens a project and starts preaching mode.
2. The system shows the first section in large type and keeps the screen on.
3. The Preacher moves between sections and expands supporting verses.
4. The Preacher opens quick notes or the sermon timer.
5. The Preacher exits preaching mode.

#### Exception Flow `UC-012-EX1`: Interrupted Session
1. At any step, if the app is interrupted, the system restores the same section when it returns.

#### Postconditions
- **Success**: The sermon is unchanged; the screen-on request is released.
- **Failure**: The sermon is unchanged.

#### Non-Functional Constraints
- **Performance**: Works with no network.
- **Security**: No data leaves the device.

---

### Use Case `UC-013`: Manage Saved Chats and Personal Data

- **Primary Actor**: Reader
- **Secondary Actors**: Android OS (local storage)
- **Brief Description**: The Reader reviews saved Charlar conversations and deletes one conversation or all of them. Chat saving is controlled in Settings. Bookmarks, highlights, notes, and sermons are listed and removable.
- **Preconditions**:
  - None.
- **Triggers**:
  - The Reader opens Chat history or Settings → Privacy.

#### Basic Flow (Happy Path)
1. The Reader opens the list of saved conversations.
2. The Reader opens or deletes one conversation, or chooses "Borrar todo".
3. The system asks for confirmation and deletes the selected data permanently.

#### Alternate Flow `UC-013-ALT1`: Turn Off Saving
1. The Reader turns off "Guardar historial" and new conversations are not stored.

#### Exception Flow `UC-013-EX1`: Delete Failure
1. At step 3, if deletion fails, the system keeps the data and shows an error.

#### Postconditions
- **Success**: The deleted data no longer exists on the device.
- **Failure**: Data is unchanged.

#### Non-Functional Constraints
- **Performance**: Deletion completes in under 1 second.
- **Security**: Deleted chats are not recoverable by the app.

---

### Use Case `UC-014`: Filter Search by Scope

- **Primary Actor**: Reader
- **Secondary Actors**: On-device embedding model and vector index
- **Brief Description**: The Reader limits a search to one book, a testament, or the whole Bible. The filter applies to semantic and exact-text results.
- **Preconditions**:
  - The vector index and text index of the selected version are installed.
- **Triggers**:
  - The Reader opens the scope selector in Charlar in Buscar mode.

#### Basic Flow (Happy Path)
1. The Reader opens the scope selector.
2. The system lists "Toda la Biblia", the testaments, and the books available in the selected version.
3. The Reader picks a scope and submits a query.
4. The system returns results only from that scope, up to the configured maximum.

#### Alternate Flow `UC-014-ALT1`: Partial Version
1. At step 2, if the selected version is Reina Valera 1858, the system offers only the New Testament and its books.

#### Exception Flow `UC-014-EX1`: No Results in Scope
1. At step 4, if nothing in the scope matches, the system tells the Reader and offers to search the whole Bible.

#### Postconditions
- **Success**: The scope is shown with the results; no data is stored except the last used scope.
- **Failure**: The previous results stay visible.

#### Non-Functional Constraints
- **Performance**: Same 2-second target as `UC-004`.
- **Security**: Queries never leave the device.

---

### Use Case `UC-015`: Browse Topics and People

- **Primary Actor**: Reader
- **Secondary Actors**: Android OS (local storage)
- **Brief Description**: The Reader searches or browses a list of topics (from Nave's Topical Bible) and people (from STEPBible TIPNR) and opens the verses linked to one. Names are shown in Spanish, translated once at build time and labeled "Traducido por IA". Browsing and search only: no generated life summaries or lessons.
- **Preconditions**:
  - The topic and people data is installed on the device.
- **Triggers**:
  - The Reader opens "Temas y personajes", or taps a person or topic name.

#### Basic Flow (Happy Path)
1. The Reader opens "Temas y personajes" and chooses Temas or Personajes.
2. The system lists entries in Spanish with a note that the names were translated by AI.
3. The Reader searches by text, in Spanish or in the original English name, or scrolls the list.
4. The Reader opens an entry.
5. The system lists the linked verses from the selected version, grouped by book, with a button to open each in the reader.

#### Alternate Flow `UC-015-ALT1`: Add to a Study
1. At step 5, the Reader adds the verses to the active sermon project (`UC-010`).

#### Exception Flow `UC-015-EX1`: Verses Missing in the Selected Version
1. At step 5, if some linked verses are not in the selected version (for example, Old Testament verses in Reina Valera 1858), the system shows only the available verses and states how many are hidden.

#### Postconditions
- **Success**: Nothing is stored unless the Reader adds verses to a sermon.
- **Failure**: No data change.

#### Non-Functional Constraints
- **Performance**: Lists open within 1 second without network.
- **Security**: Attribution for each dataset is visible in the app.

---

## 3. Functional Requirements & User Stories

### Functional Requirements (EARS Syntax)

| Requirement ID | EARS Pattern | Statement | MoSCoW Priority | Traceability |
| :--- | :--- | :--- | :--- | :--- |
| `FR-002` | Ubiquitous | The system shall store the Bible text of every installed version in a local database so that reading works without internet. | Must Have | `UC-001` |
| `FR-003` | Event-Driven | WHEN the Reader selects a book and chapter, the system shall display that chapter with verse numbers in the selected version within 1 second. | Must Have | `UC-001` |
| `FR-004` | Ubiquitous | The system shall offer light, dark, and sepia themes and a configurable font size for the reader. | Must Have | `UC-001` |
| `FR-005` | Event-Driven | WHEN the Reader leaves a passage, the system shall record it in the reading history and restore the last position at the next launch. | Must Have | `UC-001` |
| `FR-006` | Event-Driven | WHEN the Reader selects a Bible version in Settings, the system shall apply it to the reader, search, chat citations, and sermon verses and keep it across restarts. | Must Have | `UC-002` |
| `FR-007` | Event-Driven | WHEN the Reader selects Reina Valera 1858, the system shall show an alert that it contains only the New Testament and list only the available books in every book picker. | Must Have | `UC-002` |
| `FR-008` | Ubiquitous | The system shall display the license note of each Bible version in the app. | Must Have | `UC-002` |
| `FR-009` | Unwanted / Error | IF the data of a selected version cannot be loaded, THEN the system shall keep the previous version and display "No se pudo cargar esta versión". | Must Have | `UC-002` |
| `FR-010` | Event-Driven | WHEN the Reader taps a verse, the system shall show a menu with Copiar versículo, Guardar, Resaltar, Añadir nota, Preguntar a la IA, Buscar pasajes relacionados, and Añadir a sermón. | Must Have | `UC-003` |
| `FR-011` | Event-Driven | WHEN the Reader saves a bookmark, highlight, or note, the system shall store it locally against a verse identifier that does not depend on the version. | Must Have | `UC-003` |
| `FR-012` | Unwanted / Error | IF a local write fails, THEN the system shall display "No se pudo guardar" and leave no partial data. | Must Have | `UC-003` |
| `FR-013` | Event-Driven | WHEN the local retrieval of `Buscar en detalle` or `Pensamiento profundo` (FR-049) receives a query, the system shall embed it on the device and return up to the configured maximum results (default 15) within 2 seconds. | Must Have | `UC-004` |
| `FR-014` | Ubiquitous | The system shall run reference, exact-text, and semantic retrieval without network access, and the `Buscar` mode and the semantic retrieval shall never send the query to any network service; the AI modes (`Buscar en detalle`, `Pensamiento profundo`, FR-049) send data only to the provider the user selected, after the S-14 privacy notice. | Must Have | `UC-004` |
| `FR-015` | Event-Driven | WHEN a `Buscar` result is shown, the system shall display its reference, the verse text with the matched words marked, and a button to open the chapter. | Must Have | `UC-004` |
| `FR-016` | Event-Driven | WHEN the query is a valid Bible reference, the system shall open that passage in addition to listing exact-text results. | Must Have | `UC-004` |
| `FR-017` | Unwanted / Error | IF the embedding model or index cannot be loaded, THEN the AI modes shall display "La búsqueda no está disponible" and reading and the `Buscar` mode shall keep working. | Must Have | `UC-004` |
| `FR-038` | Event-Driven | WHEN the query matches words in the text, the system shall list those verses marked "coincidencia exacta", ignoring accents, capitalization, and old spellings of the 1858 and 1909 versions. | Must Have | `UC-004` |
| `FR-018` | Event-Driven | WHEN the Reader submits a question in `Buscar en detalle` mode, the system shall retrieve relevant verses with their surrounding context from the local database and send them to the selected provider with stable verse identifiers. | Must Have | `UC-005` |
| `FR-019` | Event-Driven | WHEN the provider returns an answer, the system shall check every citation against the retrieved verses and render only verified citations as interactive references. | Must Have | `UC-005` |
| `FR-020` | Unwanted / Error | IF a citation is not among the retrieved verses, THEN the system shall not render it as a link. | Must Have | `UC-005` |
| `FR-021` | Unwanted / Error | IF a provider request fails, or an answer takes more than 60 seconds in `Buscar en detalle` or `Crear prédica`, or more than 180 seconds in total in `Pensamiento profundo`, THEN the system shall display the reason in Spanish and keep the question for retry. | Must Have | `UC-005` |
| `FR-022` | Ubiquitous | The system shall present AI answers under the "Análisis bíblico" rules: prioritize the biblical text, label interpretations as interpretations, acknowledge significant disagreements, and never present a denominational position as a universal biblical fact. | Must Have | `UC-005` |
| `FR-023` | Event-Driven | WHEN the Reader selects a provider from the list (DeepSeek, OpenAI, Google Gemini, Anthropic Claude), the system shall set its URL and model automatically. | Must Have | `UC-006` |
| `FR-024` | Optional | WHERE the Reader enters their own API key, the system shall use it instead of the default key and store it encrypted on the device. | Must Have | `UC-006` |
| `FR-025` | Ubiquitous | The system shall never write an API key to logs or show it in chat. | Must Have | `UC-006` |
| `FR-026` | Ubiquitous | The system shall keep bookmarks, highlights, notes, chats, sermons, and settings only on the device and shall not require an account. | Must Have | `UC-003` |
| `FR-027` | Ubiquitous | The system shall provide its user interface in Spanish and run on Android 8.0 (API 26) or later. | Must Have | `UC-001` |
| `FR-028` | Event-Driven | WHEN the Preacher creates a sermon from a theme, passage, or question, the system shall create a project with title, main text, theme, goal, type, and duration, using Settings defaults for type and duration. | Should Have | `UC-009` |
| `FR-029` | Ubiquitous | The system shall store each sermon as separate editable sections so that editing one section does not alter the others. | Should Have | `UC-010` |
| `FR-030` | Event-Driven | WHEN the Preacher uses Añadir a sermón on a verse, the system shall add it to the chosen section of the active project. | Should Have | `UC-010` |
| `FR-031` | Event-Driven | WHEN the Preacher requests a suggested outline, the system shall ask the provider for sections citing only retrieved verses, verify the citations, and show them as "Sugerido por IA" within 90 seconds. | Should Have | `UC-011` |
| `FR-032` | Event-Driven | WHEN the Preacher accepts a suggested section, the system shall store only the accepted sections and leave the other sections unchanged. | Should Have | `UC-011` |
| `FR-033` | Event-Driven | WHEN the Preacher selects Explorar contexto, the system shall show the surrounding verses and the full chapter from the local database and list related passages found by semantic search (`FR-013`), with the curated cross-references added when they ship (`FR-036`). | Should Have | `UC-007` |
| `FR-034` | State-Driven | WHILE "Guardar historial" is on, the system shall save each Charlar conversation locally, in any mode. | Should Have | `UC-013` |
| `FR-035` | Event-Driven | WHEN the Reader deletes one conversation or chooses Borrar todo, the system shall remove the selected data permanently after confirmation. | Should Have | `UC-013` |
| `FR-036` | Ubiquitous | The system shall label every cross-reference as "Verificada" or "Sugerida por IA" and link only to verses in the loaded Bible. | Should Have | `UC-008` |
| `FR-037` | Event-Driven | WHEN the Preacher starts Modo Predicación, the system shall show the sermon in large high-contrast type with expandable supporting verses, notes, and a timer, keep the screen on, and work without network. | Should Have | `UC-012` |
| `FR-039` | Ubiquitous | The system shall show the attribution "Referencias cruzadas de OpenBible.info, CC BY" wherever verified cross-references are displayed. | Should Have | `UC-008` |
| `FR-040` | Event-Driven | WHEN the Reader selects a scope (whole Bible, a testament, or a book), the system shall restrict semantic and exact-text results to that scope and offer only the books available in the selected version. | Should Have | `UC-014` |
| `FR-041` | Event-Driven | WHEN the Reader opens Temas y personajes, the system shall list topics from Nave's Topical Bible and people from STEPBible TIPNR with names in Spanish and searchable by Spanish or original English text. | Should Have | `UC-015` |
| `FR-042` | Event-Driven | WHEN the Reader opens a topic or person, the system shall list its linked verses from the selected version and state how many linked verses are not available in that version. | Should Have | `UC-015` |
| `FR-043` | Ubiquitous | The system shall label every translated topic or person name "Traducido por IA" and keep the original English name available. | Should Have | `UC-015` |
| `FR-044` | Ubiquitous | The system shall show the attribution required by the Nave's and STEPBible TIPNR datasets wherever their data is displayed. | Should Have | `UC-015` |
| `FR-045` | Event-Driven | WHEN the Reader selects a Bible version whose vectors are not installed, the system shall offer to download them from the hosting repository and keep semantic search for that version off until the download completes and passes the metadata check. | Must Have | `UC-002` |
| `FR-046` | Unwanted / Error | IF the vector download fails or is interrupted, THEN the system shall keep reading and exact-text search available, resume or retry the download, and display the reason. | Must Have | `UC-002` |
| `FR-049` | Event-Driven | WHEN the Reader uses Charlar, the system shall provide one chat screen, named Charlar in the bottom bar, with an effort mode selected from a list below the chat box: `Buscar` (local reference and exact-text search, with no vectors and no network request, the default), `Buscar en detalle` (the selected provider expands the query, with at most 3 rounds and 60 seconds in total, over the local indexes before the answer), and `Pensamiento profundo` (offline Bible knowledge-graph traversal combined with retrieved verses, shown disabled until Release 4). | Must Have | `UC-005` |
| `FR-050` | Ubiquitous | The system shall store on the device, after a download the Reader accepts, a Bible knowledge graph of concepts, characters, and theological relationships and traverse it without network access to supply structured context alongside verse identifiers in `Pensamiento profundo` mode (Release 4). | Should Have | `UC-005` |
| `FR-051` | Event-Driven | WHEN the Reader selects one or more messages in Charlar, the system shall offer Copiar, Compartir, and `Crear prédica` for them; WHEN the Reader chooses `Crear prédica`, the system shall generate a structured preaching text in Spanish grounded in the selected messages and their verified citations and show it as a message in the chat with Copiar and Compartir, without creating a sermon project (Release 2). | Should Have | `UC-005` |

`FR-049`, `FR-050`, and `FR-051` are three requirements added by the user on 2026-12-18 (WI-038); the user approved amending this document for them. Separately, two earlier requirements added after discovery are recorded in `.sdd/SPEC.md` only. `FR-050` is Should Have and ships in Release 4. `FR-051` is Should Have and ships in Release 2: on 2026-12-30 the user moved it out of Release 1 to close the MVP sooner.

- **MVP Won't Have**: Won't Have: character life summaries and AI-generated lessons, passage comparison, AI sermon review, accounts and cloud sync, a proxy server that hides the API key, an English user interface, and Reina Valera 1960 (until permission is obtained).

### Non-Functional Requirements (NFRs)

- **Performance**: Chapter render under 1 s; semantic search under 2 s; AI answer timeout 60 s; outline timeout 90 s; measured on a mid-range device running Android 8.0 or later.
- **Reliability & Availability**: Reading, search, notes, and sermon editing work with no internet. Only AI answers and AI outlines need a connection.
- **Security**: User data stays on the device. A user-entered API key is stored encrypted and never logged. The default key can be extracted from the app (see `RSK-009`).
- **Maintainability**: Automated test coverage of at least 80% for domain and data code (UI code is excluded from the target).

### User Story `US-001`: Read the Bible in a chosen version

- **Card**: As a Reader, I want to read any chapter in Reina Valera 1909, 1858 (NT), or Gómez 2004, so that I can read the version I prefer.
- **Epic**: Reader
- **Priority**: Must Have
- **Traceability**: `FR-002`, `FR-003`, `FR-006`, `FR-007`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Switch to a full version
  GIVEN the Reader is on Juan 3
  WHEN they select Reina Valera Gómez 2004 in Settings
  THEN Juan 3 is displayed in that version within 1 second

SCENARIO 2: Partial version
  GIVEN the Reader selects Reina Valera 1858
  WHEN the selection is confirmed
  THEN an alert says it contains only the New Testament
  AND book pickers list only New Testament books
```

### User Story `US-002`: Customize the reading experience

- **Card**: As a Reader, I want light, dark, and sepia themes and a font size, so that I can read comfortably.
- **Epic**: Reader
- **Priority**: Must Have
- **Traceability**: `FR-004`, `FR-005`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Change theme
  GIVEN the Reader is reading
  WHEN they choose the sepia theme
  THEN the reader uses it immediately and after a restart

SCENARIO 2: Resume
  GIVEN the Reader closed the app on Salmos 23
  WHEN they open the app
  THEN Salmos 23 is displayed
```

### User Story `US-003`: Save and mark verses

- **Card**: As a Reader, I want to bookmark, highlight, and annotate verses, so that I can return to what matters to me.
- **Epic**: Reader
- **Priority**: Must Have
- **Traceability**: `FR-010`, `FR-011`, `FR-012`, `FR-026`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Highlight
  GIVEN the Reader tapped Juan 3:16
  WHEN they choose Resaltar and a color
  THEN the verse is shown highlighted in every version

SCENARIO 2: Write failure
  GIVEN local storage is full
  WHEN the Reader saves a note
  THEN "No se pudo guardar" is displayed and no partial note exists
```

### User Story `US-004`: Find a passage from an idea

- **Card**: As a Reader, I want to type words or a reference and get matching verses offline, so that I can find a passage I partly remember.
- **Epic**: Search
- **Priority**: Must Have
- **Traceability**: `FR-013`, `FR-014`, `FR-015`, `FR-016`, `FR-017`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Exact words offline
  GIVEN the device is in airplane mode and Charlar is in Buscar mode
  WHEN the Reader searches "Jesús lloró"
  THEN up to 15 verses containing those words are listed within 2 seconds
  AND each shows its reference, its text with the matched words marked, and "coincidencia exacta"

SCENARIO 2: Direct reference
  GIVEN the Reader types "Juan 3:16"
  WHEN they submit
  THEN Juan 3:16 opens
```

### User Story `US-005`: Ask a biblical question with trustworthy references

- **Card**: As a Reader, I want AI answers whose references I can open and trust, so that the AI never invents Scripture.
- **Epic**: AI Chat
- **Priority**: Must Have
- **Traceability**: `FR-018`, `FR-019`, `FR-020`, `FR-021`, `FR-022`, `FR-049`, `FR-050`, `FR-051`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Verified citations
  GIVEN a provider and key are configured
  WHEN the Reader asks "¿Qué enseña la Biblia sobre la fe y las obras?"
  THEN the answer shows only citations found in the retrieved verses
  AND tapping one shows a preview with an open-chapter button

SCENARIO 2: Invented citation
  GIVEN the provider cites a verse that was not retrieved
  WHEN the answer is shown
  THEN that citation is not rendered as a link

SCENARIO 3: Provider failure
  GIVEN the device is offline
  WHEN the Reader submits a question
  THEN the reason is displayed in Spanish and the question stays for retry

SCENARIO 4: Buscar mode offline
  GIVEN the device is in airplane mode and Charlar is in Buscar mode
  WHEN the Reader submits "Jesús lloró" or "Juan 3:16"
  THEN the passages are shown as result cards in the chat, each with its reference, text, and an open-chapter button
  AND no request leaves the device and no provider, key, or vector file is needed

SCENARIO 5: Buscar en detalle
  GIVEN a provider and key are configured and Charlar is in Buscar en detalle mode
  WHEN the Reader submits a topic question
  THEN the provider expands the query over the local indexes in at most 3 rounds and 60 seconds in total
  AND the answer shows only citations found in the retrieved verses

SCENARIO 6: Pensamiento profundo
  GIVEN the offline knowledge graph has shipped (Release 4)
  WHEN the Reader submits a conceptual, character, or theological question in Pensamiento profundo mode
  THEN the graph and the verses retrieved with it are sent under the Análisis bíblico rules
  AND every reference shown is backed by a retrieved verse
  (Before Release 4 the mode is shown disabled with "llega en una versión posterior".)

SCENARIO 7: Crear prédica
  GIVEN message selection and Crear prédica have shipped (Release 2)
  AND the Reader has selected one or more messages in Charlar, which offers Copiar, Compartir, and "Crear prédica"
  WHEN the Reader taps "Crear prédica"
  THEN a structured preaching text in Spanish is shown as a message in the chat with Copiar and Compartir
  AND only verified citations are shown as references and no sermon project is created
  (Before Release 2 messages cannot be selected and "Crear prédica" is not shown.)
```

### User Story `US-006`: Choose an AI provider

- **Card**: As a Reader, I want to pick a provider and use my own key, so that I control which AI service I use.
- **Epic**: AI Chat
- **Priority**: Must Have
- **Traceability**: `FR-023`, `FR-024`, `FR-025`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Select provider
  GIVEN the provider list in Settings
  WHEN the Reader selects Google Gemini
  THEN its URL and model are set without being shown

SCENARIO 2: Own key
  GIVEN the Reader entered their own key
  WHEN they ask a question
  THEN the request uses their key and the key is not written to logs
```

### User Story `US-007`: Start and edit a sermon

- **Card**: As a Preacher, I want a sermon project with an editable structured outline and verses from the reader or search, so that I can prepare a message in one place.
- **Epic**: Sermon Workspace
- **Priority**: Should Have
- **Traceability**: `FR-028`, `FR-029`, `FR-030`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Create from a passage
  GIVEN the Preacher taps Nuevo
  WHEN they choose por pasaje and enter Romanos 8:28
  THEN a project with an empty outline opens

SCENARIO 2: Add a verse
  GIVEN an open project
  WHEN the Preacher uses Añadir a sermón on a search result
  THEN the verse appears in the chosen section and other sections are unchanged
```

### User Story `US-008`: Get an AI outline I can accept or reject

- **Card**: As a Preacher, I want a suggested outline with verified supporting passages, so that I start from a structure while keeping control of the interpretation.
- **Epic**: Sermon Workspace
- **Priority**: Should Have
- **Traceability**: `FR-031`, `FR-032`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Accept one section
  GIVEN a suggested outline is shown
  WHEN the Preacher accepts one section
  THEN only that section joins the outline

SCENARIO 2: Timeout
  GIVEN the provider does not answer in 90 seconds
  WHEN the timeout is reached
  THEN the outline is unchanged and a message is shown
```

### User Story `US-009`: Understand a verse in context

- **Card**: As a Preacher, I want the surrounding verses and chapter of a verse, so that I do not interpret it out of context.
- **Epic**: Study
- **Priority**: Should Have
- **Traceability**: `FR-033`, `FR-036`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Explore context
  GIVEN the Preacher selected Filipenses 4:13
  WHEN they choose Explorar contexto
  THEN the surrounding verses and chapter are shown from the local database

SCENARIO 2: Labeled connections
  GIVEN related passages are listed
  WHEN a connection is not from a curated dataset
  THEN it is labeled "Sugerida por IA"
```

### User Story `US-010`: Control my saved chats

- **Card**: As a Reader, I want to delete saved conversations or stop saving them, so that I control my data.
- **Epic**: Privacy
- **Priority**: Should Have
- **Traceability**: `FR-034`, `FR-035`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Delete all
  GIVEN saved conversations exist
  WHEN the Reader chooses Borrar todo and confirms
  THEN no conversation remains on the device

SCENARIO 2: Saving off
  GIVEN "Guardar historial" is off
  WHEN the Reader finishes a conversation
  THEN it is not stored
```

### User Story `US-011`: Preach from the app

- **Card**: As a Preacher, I want a distraction-free preaching mode that works offline, so that I can deliver the sermon I prepared.
- **Epic**: Sermon Workspace
- **Priority**: Should Have
- **Traceability**: `FR-037`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Offline delivery
  GIVEN a sermon with sections and airplane mode on
  WHEN the Preacher starts Modo Predicación
  THEN sections show in large type, the screen stays on, and the timer is available
```

### User Story `US-012`: Search within a book or testament

- **Card**: As a Reader, I want to limit a search to a book or testament, so that results stay in the part of the Bible I am studying.
- **Epic**: Search
- **Priority**: Should Have
- **Traceability**: `FR-040`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Book scope
  GIVEN the Reader selected the scope Romanos
  WHEN they search "justificación por la fe"
  THEN every result is from Romanos

SCENARIO 2: Partial version
  GIVEN Reina Valera 1858 is selected
  WHEN the Reader opens the scope selector
  THEN only the New Testament and its books are offered
```

### User Story `US-013`: Browse verses by topic or person

- **Card**: As a Preacher, I want to open a topic or a person and see its verses, so that I can gather passages for a sermon without remembering references.
- **Epic**: Study
- **Priority**: Should Have
- **Traceability**: `FR-041`, `FR-042`, `FR-043`, `FR-044`

#### Acceptance Criteria (Given-When-Then)
```gherkin
SCENARIO 1: Open a person
  GIVEN the Preacher opened Personajes
  WHEN they search "David" and open the entry
  THEN linked verses from the selected version are listed and openable in the reader

SCENARIO 2: Translated name
  GIVEN a topic name was translated at build time
  WHEN it is displayed
  THEN it is labeled "Traducido por IA" and its English name is available

SCENARIO 3: Missing verses
  GIVEN Reina Valera 1858 is selected
  WHEN the Preacher opens a topic with Old Testament verses
  THEN only New Testament verses are listed and the hidden count is shown
```

---

## 4. Technology Stack Selection & MCDM Matrix

### Multi-Criteria Decision-Making (MCDM) Evaluation

Weights (1-5) reflect project priorities: **5** critical to project success, **3** important for operations or developer speed, **1** minor preference. Scores are 1-5; the weighted total is the sum of weight × score. The scores are the author's judgment from the answers gathered in discovery (team skills: Kotlin, Android, Compose; preference for no extra dependencies; offline operation) and from the sources listed below, not benchmark results. Dependency Minimalism carries weight 5 because the product owner asked for it.

#### Category: UI Framework

| Criteria | Weight (1-5) | Option A: Jetpack Compose (Kotlin) | Option B: Android Views (XML) | Option C: React Native (Expo) |
| :--- | :---: | :---: | :---: | :---: |
| **Performance & Latency** | 5 | 4 | 3 | 3 |
| **Team Skill Alignment** | 5 | 5 | 5 | 2 |
| **Ecosystem & Library Compatibility** | 3 | 4 | 4 | 5 |
| **Maintainability & Type Safety** | 4 | 5 | 3 | 3 |
| **Dependency Minimalism (user preference)** | 5 | 4 | 4 | 2 |
| **AI Ecological Adaptability** | 2 | 3 | 3 | 4 |
| **LLM AI Coding Proficiency** | 3 | 5 | 4 | 5 |
| **Weighted Total** | -- | **118** | **102** | **85** |

**Decision**: Jetpack Compose. It scores highest (118 vs 102 and 85) because the team already knows Kotlin and Compose, and the Bible reader needs custom typography, verse-level interaction, and interactive citation components (`FR-004`, `FR-010`, `FR-019`).


#### Category: Local Data, Exact-Text Search, and Vector Search

| Criteria | Weight (1-5) | Option A: Room/SQLite + FTS + in-memory cosine scan (Kotlin) | Option B: ObjectBox (HNSW vector index) | Option C: SQLite + sqlite-vec extension |
| :--- | :---: | :---: | :---: | :---: |
| **Performance & Latency** | 5 | 4 | 5 | 4 |
| **Team Skill Alignment** | 5 | 4 | 4 | 3 |
| **Ecosystem & Library Compatibility** | 3 | 4 | 3 | 3 |
| **Maintainability & Type Safety** | 4 | 5 | 3 | 3 |
| **Dependency Minimalism (user preference)** | 5 | 4 | 2 | 2 |
| **AI Ecological Adaptability** | 2 | 3 | 3 | 3 |
| **LLM AI Coding Proficiency** | 3 | 4 | 3 | 3 |
| **Weighted Total** | -- | **110** | **91** | **81** |

**Decision**: Room over SQLite, with a normalized text column for exact-text search (`FR-038`) and an in-memory cosine scan over int8 vectors for semantic search (`FR-013`). Per version, about 31,000 verses × 384 dimensions is roughly 12 MB and one scan is about 12 million multiply-adds, so no vector database is needed. This adds no dependency beyond Room. ObjectBox and sqlite-vec are rejected as extra native dependencies for a corpus this small.


#### Category: On-Device Embedding Runtime

| Criteria | Weight (1-5) | Option A: ONNX Runtime Mobile (Android) | Option B: LiteRT (TensorFlow Lite) | Option C: Pure Kotlin inference |
| :--- | :---: | :---: | :---: | :---: |
| **Performance & Latency** | 5 | 4 | 4 | 1 |
| **Team Skill Alignment** | 5 | 4 | 4 | 2 |
| **Ecosystem & Library Compatibility** | 3 | 3 | 3 | 2 |
| **Maintainability & Type Safety** | 4 | 4 | 3 | 2 |
| **Dependency Minimalism (user preference)** | 5 | 3 | 3 | 5 |
| **AI Ecological Adaptability** | 2 | 5 | 4 | 2 |
| **LLM AI Coding Proficiency** | 3 | 4 | 3 | 1 |
| **Weighted Total** | -- | **102** | **93** | **61** |

**Decision**: ONNX Runtime Mobile running multilingual-e5-small (int8). The model is published as ONNX, it covers Spanish, and the int8 build is about 113 to 118 MB (to be confirmed for the exact export). Pure Kotlin inference was scored for completeness but is not realistic for a transformer. The tokenizer is written in Kotlin.


#### Category: Provider HTTP Client

| Criteria | Weight (1-5) | Option A: OkHttp + kotlinx.serialization | Option B: Ktor Client | Option C: Retrofit |
| :--- | :---: | :---: | :---: | :---: |
| **Performance & Latency** | 5 | 4 | 4 | 4 |
| **Team Skill Alignment** | 5 | 5 | 4 | 4 |
| **Ecosystem & Library Compatibility** | 3 | 5 | 5 | 4 |
| **Maintainability & Type Safety** | 4 | 4 | 5 | 4 |
| **Dependency Minimalism (user preference)** | 5 | 4 | 3 | 3 |
| **AI Ecological Adaptability** | 2 | 3 | 3 | 3 |
| **LLM AI Coding Proficiency** | 3 | 5 | 4 | 5 |
| **Weighted Total** | -- | **117** | **108** | **104** |

**Decision**: OkHttp with kotlinx.serialization. One small provider interface has one adapter per API format: DeepSeek, OpenAI, and Gemini via OpenAI-compatible endpoints, and Anthropic Claude through its own adapter (`FR-023`).


#### Category: Index Build Tooling (offline, one-time)

| Criteria | Weight (1-5) | Option A: Kotlin/JVM Gradle module + ONNX Runtime | Option B: Python script (sentence-transformers) |
| :--- | :---: | :---: | :---: |
| **Performance & Latency** | 5 | 3 | 5 |
| **Team Skill Alignment** | 5 | 5 | 4 |
| **Ecosystem & Library Compatibility** | 3 | 4 | 5 |
| **Maintainability & Type Safety** | 4 | 4 | 3 |
| **Dependency Minimalism (user preference)** | 5 | 5 | 1 |
| **AI Ecological Adaptability** | 2 | 3 | 5 |
| **LLM AI Coding Proficiency** | 3 | 4 | 5 |
| **Weighted Total** | -- | **111** | **102** |

**Decision**: A Kotlin/JVM Gradle module that reuses the app's tokenizer and ONNX Runtime to embed every verse and produce the per-version vector files. This avoids Python (as you asked) and guarantees the build and the app tokenize identically. Python stays a fallback if the Kotlin tokenizer cannot match the reference output.

#### Selected Stack

- **Frontend**: Native Android in Kotlin with Jetpack Compose, minimum Android 8.0 (API 26), 4 GB RAM reference device.
- **Backend**: N/A. There is no application server. The app calls the selected LLM provider directly (OkHttp with kotlinx.serialization). A key-hiding proxy is a later phase.
- **Data storage**: Room over SQLite on the device for Bible text, user data, and sermons. Vector files are int8 arrays loaded in memory and scanned with cosine similarity. One index per Bible version: Reina Valera 1858 (New Testament), 1909, and Gómez 2004.
- **Topics and people**: Nave's Topical Bible (topics) and STEPBible TIPNR (people and places) are converted offline into verse-link tables in Room, with Spanish names translated once at build time by an LLM and labeled as AI-translated. Scope filters use book ranges over the same verse-ordered data. No new runtime dependency.
- **Embeddings**: multilingual-e5-small (int8) through ONNX Runtime Mobile, with a Kotlin tokenizer. Vector files and the model are built offline with a Kotlin/JVM module.
- **DevOps / hosting**: Source on GitHub. Reina Valera Gómez 2004 is the default version: its text, its vectors, and the embedding model are part of the Google Play install, so semantic search works offline right after install. The text of the other versions is bundled; their vectors are downloaded when the Reader selects the version, from a public Hugging Face dataset repository. The `HF_TOKEN` in `.env` is for uploading files from the developer machine only and is never shipped in the app. Distribution through Google Play.

### Validation Spikes Required Before Build

- Measure retrieval quality of multilingual-e5-small on Spanish test queries over the 1858 and 1909 old spellings, against the success metric in section 1.
- Confirm that ONNX Runtime Mobile supports 16 KB page sizes, with LiteRT as the alternative (`RSK-014`).
- Confirm the Kotlin tokenizer reproduces the reference tokenizer output.
- Measure model load time, memory, and search latency on a 4 GB RAM, 2021-era device.
- Validate OpenBible.info, Nave's, and TIPNR verse numbering against the three Reina Valera files.
- Confirm the license and required attribution of STEPBible TIPNR (a secondary source says CC BY 4.0) and which Nave's edition is public domain.
- Check the quality of AI-translated topic and person names on a sample, with a Spanish reviewer.
- Confirm that the Play install (model about 113 to 118 MB, plus default-version text and vectors) fits Google Play's size limits, using an install-time asset pack if needed (limits not verified here).
- Define the progress, resume, and failure handling of the on-demand vector download for the other versions (`FR-045`, `FR-046`).

### Known Limitations and Switch Triggers

Recorded from the stack discussion. Each limitation links to a risk in section 7. Figures are estimates until the spikes above measure them.

| Area | Limitation or constraint | Risk | Switch trigger or required check |
| :--- | :--- | :--- | :--- |
| In-memory vector scan | Cost grows linearly with the vector count. About 31,000 verses × 384 dimensions is roughly 12 million multiply-adds per query. The query embedding by the transformer is probably the larger cost on a 4 GB device. | `RSK-001`, `RSK-002` | Move to an approximate index (ObjectBox or sqlite-vec, neither verified here) if measured search exceeds 2 s, or if a search must cover more than about 100,000 vectors (for example, multi-verse passages or several versions at once). |
| In-memory vector scan | int8 quantization loses some retrieval quality, and results depend on exact preprocessing. | `RSK-003` | Measure against the search-quality metric in section 1 before release. |
| Vectors and model | Vectors are valid only for the exact model, tokenizer, and text preprocessing (including the e5 "query:" and "passage:" prefixes) that produced them. A mismatch silently degrades results. | `RSK-004` | Index files carry a metadata header (model ID, dimension, preprocessing version) that the app checks and rejects on mismatch. |
| Vectors and model | The index is static. Adding a Bible version (such as RV 1960 later) or changing the model needs a rebuild and new hosted files. | `RSK-016` | Index build is a repeatable module (see Selected Stack). |
| Search ranking | Combining semantic and exact-text results (`FR-038`) is custom ranking code, for example reciprocal rank fusion. Cosine scores from e5 models cluster in a narrow range, so the relevance indicator (`FR-015`) needs rescaling. | `RSK-005`, `RSK-015` | Calibrate the indicator on the test query set. |
| Tokenizer | The phone must tokenize queries in Kotlin. If the Kotlin tokenizer differs from the reference, query vectors drift from the index. | `RSK-006` | Parity test against the reference tokenizer. Fall back to Python for the build only, and keep Python as a test oracle. |
| Python and vector database | Python adds a second toolchain and does not remove the Kotlin tokenizer. A vector database adds a native library, approximate results, database-specific index files, and an unverified license check, to solve a scale problem not yet present. | `RSK-001`, `RSK-006` | Revisit if either trigger above fires. |
| Metadata search | Book, chapter, testament, and version filters are supported through Room and verse-ordered ranges (`FR-040`). Topics and people come only from the English datasets in Selected Stack. There are no scores for Nave's, no curated Spanish names, and no genre, author, or period metadata. | `RSK-013`, `RSK-012` | Translate names offline, label them as AI, and review a sample. |
| Hosting and install size | The default version (Gómez 2004) and the model ship in the Play install, which makes the install large. The vectors for 1909 and 1858 are downloaded on selection; until then semantic search is off for that version. | `RSK-007`, `RSK-018` | Resumable download with clear failure handling. Check the install against Play size limits. |
| Secrets | `HF_TOKEN` is for uploading from the developer machine. A token inside the APK can be extracted, as can the default LLM API key. | `RSK-008`, `RSK-009` | Public download repository, no token in the app. Capped, rotated default key with a user override. |
| Android runtime | ONNX Runtime Mobile support for 16 KB page sizes was not verified. | `RSK-014` | Check before adopting it. |

### Sources

- Embedding model coverage and size: [multilingual-e5-small ONNX exports](https://huggingface.co/hotchpotch/vespa-onnx-intfloat-multilingual-e5-small/tree/main), [Naver memo-team export with a Kotlin tokenizer](https://huggingface.co/memo-team/e5-small-koenhanja-fp16).
- Alternative considered: [EmbeddingGemma](https://huggingface.co/blog/embeddinggemma) (308M parameters, 768 dimensions; on-device file size not verified).
- Hosting limits: [GitHub Releases documentation](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases).

---

## 5. Architecture Decision Records (ADRs)

### `adr-001`: Build a native Android app with Kotlin and Jetpack Compose

- **Context**: The product is a Bible reader with custom typography, verse-level interaction, and interactive citation components, delivered as a free Android app on Google Play. The team knows Kotlin and Compose.
- **Decision Drivers**:
  - **Business goal**: Deliver a polished reading experience on Android only.
  - **Technical constraint**: Min SDK 26 (Android 8.0); on-device ONNX inference and local storage.
  - **Quality attribute**: Smooth rendering of long text and fast verse interaction.
- **Considered Options**:
  1. Kotlin with Jetpack Compose
  2. Android Views (XML) with Kotlin
  3. React Native with Expo
- **Decision**: Use Kotlin with Jetpack Compose. It scored highest in the stack matrix (118 against 102 and 85) and matches the team's skills.
- **Consequences (Positive)**: Direct access to Android APIs and ONNX Runtime; strong typography and custom components; team already productive.
- **Consequences (Trade-offs)**: Android only; no iOS version.
- **Mitigation**: iOS is out of scope; shared business logic can be separated later if needed.
- **Rejected Options**: Android Views: mature but slower to build custom UI (score 102). React Native: cross-platform but weaker native inference and typography fit (score 85).
- **Traceability**: `UC-001`, `UC-003`, `FR-004`, `FR-010`, `FR-027`
- **External Docs**: Section 4 MCDM matrix, UI Framework

### `adr-002`: Local-first architecture without an application server

- **Context**: The app must work in church services without connectivity, user data must stay private, and the product is free with no budget for servers. Only AI answers and AI outlines need the internet. A hosted backend would add cost, an account system, and a point of failure.
- **Decision Drivers**:
  - **Business goal**: Free app with no operating cost; privacy of notes and sermons.
  - **Technical constraint**: No account or backend; calls to LLM providers go directly from the device.
  - **Quality attribute**: Offline reading, search, notes, and sermon editing.
- **Considered Options**:
  1. Local-first app, direct provider calls, no accounts
  2. FastAPI and PostgreSQL backend with accounts and sync
  3. Local-first now, backend later for a key proxy
- **Decision**: Run everything on the device. All user data (bookmarks, highlights, notes, chats, sermons, settings) is stored locally with no accounts. AI features call the selected provider directly. A key-hiding proxy remains a later phase.
- **Consequences (Positive)**: No server cost or maintenance; works offline; user data stays on the device.
- **Consequences (Trade-offs)**: No cross-device sync or backup; the default API key sits in the app and can be extracted; AI cannot be centrally rate-limited.
- **Mitigation**: Provider-side spending cap and key rotation; user key override; planned proxy; export or backup can be added later.
- **Rejected Options**: Backend with accounts: central control and sync, but cost, maintenance, and a conflict with the offline requirement. Proxy now: hides the key but adds the server the project avoids.
- **Traceability**: `FR-002`, `FR-024`, `FR-026`, `UC-005`, `UC-006`
- **External Docs**: Section 1 boundaries; risks `RSK-008`, `RSK-009`

### `adr-003`: Store Bible text and user data in Room over SQLite

- **Context**: The app holds three Bible versions (about 31,000 verses each, one New Testament only) and user data, and needs exact-text search that ignores accents and old spellings, book and testament filters, and verse links for topics, people, and cross-references.
- **Decision Drivers**:
  - **Business goal**: Fast reading, search, and filtering with no extra dependency.
  - **Technical constraint**: Android-native storage; text normalization for exact search.
  - **Quality attribute**: Chapter render under 1 second; exact-text search without network.
- **Considered Options**:
  1. Room over SQLite with a normalized text column and verse-ordered rows
  2. SQLDelight
  3. ObjectBox
- **Decision**: Use Room over SQLite. Each verse row also stores a normalized form (no accents, lowercase, modern spelling mapping) used for exact-text matching, and rows are ordered so a book or testament is a contiguous range for scope filters.
- **Consequences (Positive)**: No dependency beyond Jetpack; simple filters and joins for topics, people, and cross-references; well-known tooling.
- **Consequences (Trade-offs)**: Exact-text search quality depends on a hand-built normalization map for the old spellings.
- **Mitigation**: Test the normalization with a list of spelling pairs from the 1858 and 1909 text.
- **Rejected Options**: SQLDelight: good SQL typing but adds a library for no clear gain. ObjectBox: not needed for this relational data.
- **Traceability**: `FR-002`, `FR-003`, `FR-011`, `FR-038`, `FR-040`, `UC-004`, `UC-014`
- **External Docs**: Section 4 matrix, Local Data category

### `adr-004`: Run semantic search on the device with e5-small, ONNX Runtime, and an in-memory vector scan

- **Context**: Semantic search is a Must Have and must work offline and send no queries to any service. Each version has about 31,000 verses (the 1858 version about 8,000). The product owner prefers no extra dependencies.
- **Decision Drivers**:
  - **Business goal**: Find a passage from an idea with no network and no extra dependency.
  - **Technical constraint**: Spanish coverage; ONNX export available; Kotlin tokenizer; 4 GB RAM reference device.
  - **Quality attribute**: Search within 2 seconds; top-5 relevance success metric.
- **Considered Options**:
  1. multilingual-e5-small (int8) with ONNX Runtime Mobile and an in-memory cosine scan
  2. EmbeddingGemma with a vector database
  3. Embeddings through the provider API (online search)
- **Decision**: Embed the query on the device with multilingual-e5-small (int8) through ONNX Runtime Mobile and a Kotlin tokenizer. Keep one int8 index per Bible version in memory-mapped files and scan it with cosine similarity. Each index file carries a metadata header (model ID, dimension, preprocessing version) that the app checks.
- **Consequences (Positive)**: Offline and private; exact nearest neighbours; no vector database; about 12 MB of vectors per full version.
- **Consequences (Trade-offs)**: Linear scan cost, int8 accuracy loss, a roughly 113 to 118 MB model, uncalibrated scores, and the need to keep vectors and model in step (see the limitations table in section 4).
- **Mitigation**: Spikes measure latency, memory, and quality. Switch triggers to an approximate index are defined in section 4. Metadata header and parity tests guard mismatches.
- **Rejected Options**: EmbeddingGemma: stronger in general but larger, with an unverified on-device size. Provider embeddings: needs internet and sends queries out. Vector database: adds a native dependency for a scale not yet reached.
- **Traceability**: `FR-013`, `FR-014`, `FR-015`, `FR-016`, `FR-017`, `UC-004`
- **External Docs**: Section 4 matrices and limitations; risks `RSK-001`, `RSK-003`, `RSK-004`, `RSK-005`

### `adr-005`: Build the vector indexes offline with a Kotlin/JVM module

- **Context**: Vectors for each Bible version must be produced from the verse text before release, and the phone must tokenize queries in Kotlin. A build tokenizer that differs from the app's tokenizer would silently degrade search.
- **Decision Drivers**:
  - **Business goal**: No second language toolchain.
  - **Technical constraint**: Same tokenizer and ONNX Runtime on both sides.
  - **Quality attribute**: Identical tokenization in the build and in the app.
- **Considered Options**:
  1. Kotlin/JVM Gradle module reusing the app's tokenizer
  2. Python script with sentence-transformers
  3. Python build with a Kotlin app tokenizer and a parity test
- **Decision**: Build the indexes with a Kotlin/JVM Gradle module that shares the app's tokenizer and ONNX Runtime code. Python is kept only as a test oracle for tokenizer parity and as a build fallback if the Kotlin tokenizer cannot match the reference.
- **Consequences (Positive)**: One tokenizer to maintain; no Python in the toolchain; index build is repeatable.
- **Consequences (Trade-offs)**: More effort on the Kotlin tokenizer; fewer ready-made evaluation tools than Python.
- **Mitigation**: Parity test against the reference tokenizer early; Python fallback.
- **Rejected Options**: Python only: easy build but a second toolchain and a second tokenizer implementation. Hybrid: tolerable, held as the fallback.
- **Traceability**: `FR-013`, `FR-014`, `UC-004`
- **External Docs**: Section 4 matrix, Index Build Tooling; risk `RSK-006`

### `adr-006`: Ship the default version in the install and fetch other vectors on demand

- **Context**: Reina Valera Gómez 2004 is the default version. The embedding model and vectors are large, and the other versions are optional. A token inside the app can be extracted, and Google Drive is unreliable for app assets.
- **Decision Drivers**:
  - **Business goal**: A working offline search right after install; a modest install otherwise.
  - **Technical constraint**: Google Play size limits; public hosting with no credentials in the app.
  - **Quality attribute**: Search offline from first launch for the default version.
- **Considered Options**:
  1. Default version, model, and vectors in the Play install; other vectors downloaded on selection from Hugging Face
  2. Everything downloaded on first run
  3. Bundle all three versions' vectors
- **Decision**: Include the Gómez 2004 text and vectors and the embedding model in the Google Play install (using an install-time asset pack if needed). Bundle the text of 1909 and 1858 and download their vectors from a public Hugging Face dataset repository when the Reader selects them. The Hugging Face token is for uploads only and never ships in the app.
- **Consequences (Positive)**: Offline semantic search from the first launch; small downloads; no credentials in the app.
- **Consequences (Trade-offs)**: A large install; semantic search for 1909 and 1858 depends on a download; reliance on a third-party host.
- **Mitigation**: Resumable downloads with a metadata check, exact-text search and reading available meanwhile, and a check of the install against Play limits.
- **Rejected Options**: First-run download: leaves search unavailable at first. Bundle all: simplest but a larger install for versions many users never select.
- **Traceability**: `FR-006`, `FR-008`, `FR-045`, `FR-046`, `UC-002`
- **External Docs**: Risks `RSK-007`, `RSK-008`, `RSK-010`, `RSK-018`

### `adr-007`: Call LLM providers through one interface with an adapter per provider

- **Context**: The user can pick DeepSeek, OpenAI, Google Gemini, or Anthropic Claude. Their request formats differ, and the default API key comes from build configuration with a user override.
- **Decision Drivers**:
  - **Business goal**: Let the user choose a provider without the app depending on one.
  - **Technical constraint**: Three providers expose OpenAI-compatible endpoints; Claude has its own format.
  - **Quality attribute**: Provider changes need no UI changes; keys never leak into logs.
- **Considered Options**:
  1. OkHttp with kotlinx.serialization and a provider interface with adapters
  2. Ktor Client
  3. One SDK per provider
- **Decision**: Define a provider interface with one adapter per provider and a preset table (URL and model) set when the user picks a provider. Use OkHttp with kotlinx.serialization. A user-entered key is stored encrypted and overrides the default key; keys are never logged.
- **Consequences (Positive)**: Small dependency footprint; adding a provider is one adapter; the preset hides URL and model from the user.
- **Consequences (Trade-offs)**: Adapters must follow provider API changes; streaming and error handling are written per adapter.
- **Mitigation**: Contract tests per adapter with recorded responses; default model names in one preset table.
- **Rejected Options**: Ktor Client: similar but a larger dependency. Provider SDKs: more dependencies and different versions to track.
- **Traceability**: `FR-021`, `FR-023`, `FR-024`, `FR-025`, `UC-005`, `UC-006`
- **External Docs**: Section 4 matrix, Provider HTTP Client

### `adr-008`: Enforce citations with verse-ID tags validated by the app

- **Context**: AI answers must never show a Bible reference that is not in the loaded Bible. The four providers differ in structured-output support, so the mechanism cannot rely on JSON mode.
- **Decision Drivers**:
  - **Business goal**: Trust in AI answers; Scripture is never invented.
  - **Technical constraint**: Works the same with all four providers.
  - **Quality attribute**: 100% of rendered citations exist in the retrieved verses (success metric).
- **Considered Options**:
  1. Verse-ID tags in plain text, parsed and validated by the app
  2. Provider JSON mode with a citations array
  3. Parse written references after the answer
- **Decision**: Send each retrieved verse with a tag such as `[v:19-23-1]` and instruct the model to cite only those tags. The app extracts tags from the answer, keeps only tags it sent, renders them as interactive references, and drops the rest. Interpretations are labeled under the Análisis bíblico rules.
- **Consequences (Positive)**: Provider-independent; the check is deterministic and testable; invented references never become links.
- **Consequences (Trade-offs)**: The model can still misuse a valid tag (cite a verse that does not support the claim); answers may omit citations.
- **Mitigation**: The success metric counts only existence, so the limit is documented; the sermon reviewer (a later phase) can check support.
- **Rejected Options**: JSON mode: cleaner but uneven across providers. Parsing written references: fragile with Spanish book names and ranges.
- **Traceability**: `FR-018`, `FR-019`, `FR-020`, `FR-022`, `UC-005`, `UC-011`
- **External Docs**: Section 1 success metrics; risks `RSK-004`

### `adr-009`: Identify verses with a version-independent identifier

- **Context**: Bookmarks, highlights, notes, sermons, topic links, and citations must survive a change of Bible version, and the three CSV files share Book Number, Chapter, and Verse columns.
- **Decision Drivers**:
  - **Business goal**: Switching version does not lose the user's data.
  - **Technical constraint**: The files carry Book Number (1 to 66), Chapter, and Verse; the 1858 file is New Testament only.
  - **Quality attribute**: Stable references across versions.
- **Considered Options**:
  1. Identifier made of book number, chapter, and verse, for example 19-23-1
  2. Per-version row IDs from the files
  3. Reference text such as Salmos 23:1
- **Decision**: Identify every verse as book number, chapter, and verse (for example 19-23-1) and store user data against it. Version-specific text is looked up by this identifier and a version code.
- **Consequences (Positive)**: Data is portable across versions; the same identifier works for vectors, topic links, and citations.
- **Consequences (Trade-offs)**: A verse missing in a version has no text there (for example, Old Testament verses in 1858); numbering differences between versions break the match.
- **Mitigation**: Validate numbering across the three files and the link datasets; show how many linked verses are hidden (`FR-042`).
- **Rejected Options**: Per-version IDs: tie data to one version. Reference text: depends on language and book names.
- **Traceability**: `FR-011`, `FR-019`, `FR-042`, `UC-002`, `UC-003`
- **External Docs**: Risk `RSK-012`

### `adr-010`: Load topics, people, and cross-references as offline verse-link tables

- **Context**: Topics (Nave's Topical Bible), people (STEPBible TIPNR), and verified cross-references (OpenBible.info) are English datasets keyed by verse. The Spanish user needs Spanish names, and no curated Spanish source was found.
- **Decision Drivers**:
  - **Business goal**: Topic and people search and verified connections without a server.
  - **Technical constraint**: Datasets are English; licenses need attribution or verification.
  - **Quality attribute**: Browsing works offline; names marked when AI-translated.
- **Considered Options**:
  1. Convert the datasets offline into Room tables with AI-translated Spanish names labeled as such
  2. Show English names only
  3. Query an LLM at runtime for topics
- **Decision**: Convert the datasets offline into Room tables of verse links. Translate topic and person names once at build time with an LLM, store the English name beside them, and label them "Traducido por IA". Show the required attributions in the app.
- **Consequences (Positive)**: Works offline; no runtime AI cost; verified links stay separate from AI-suggested ones.
- **Consequences (Trade-offs)**: Translation errors; dataset licenses and verse numbering must be verified; no curated Spanish names.
- **Mitigation**: Spanish reviewer samples the translations; license checks and numbering validation before use.
- **Rejected Options**: English names only: a weaker experience. Runtime LLM topics: unverified and needs internet.
- **Traceability**: `FR-036`, `FR-039`, `FR-041`, `FR-042`, `FR-043`, `FR-044`, `UC-008`, `UC-015`
- **External Docs**: Risks `RSK-011`, `RSK-012`, `RSK-013`

---

## 6. Development Environment Setup

- **Target platforms**: Windows 11 (the developer machine). CI runs on GitHub-hosted Linux. Other platforms are not supported for development.
- **Source hosting**: GitHub, repository `gamug/EvangEliza`, accessed through the GitHub CLI (`gh`), which is already authenticated on the developer machine.
- **Runtimes and version managers**: JDK 17 (Temurin) selected through the Gradle toolchain, so builds use it regardless of the default JDK (17 and 25 are installed). Gradle through the committed Gradle wrapper. Kotlin, the Android Gradle Plugin, and all libraries are pinned in a Gradle version catalog (`gradle/libs.versions.toml`), with dependency locking (a committed lockfile). Minimum Android SDK 26. The compile and target SDK are chosen at setup from Google Play's current requirement (not verified here). The Android SDK is installed through Android Studio's setup wizard at `D:\Android\Sdk` (not yet done at the time of writing).
- **Environment isolation**: Host-only. Android builds, the emulator, and device debugging run on the machine, and containers add little for them.
- **Local services**: None. There is no backend and no database server. A physical Android phone, or an emulator started from Android Studio's Device Manager or the command line, runs the app.
- **Editor configuration**: Android Studio (release 2026.2.3.6, portable ZIP installed at `D:\Android\AndroidStudio`; the Android SDK goes to `D:\Android\Sdk`, and emulator devices and Android user settings to `D:\Android\.android` through the user variables `ANDROID_USER_HOME` and `ANDROID_AVD_HOME`). It provides Jetpack Compose previews and the emulator. Shared project settings stay in the committed `.editorconfig` and Gradle files; the IDE's own `.idea/` folder is not committed (added to `.gitignore` during environment setup, WI-004). Claude Code runs from a terminal opened beside the IDE. The Gradle JDK in the IDE is set to JDK 17 to match the Gradle toolchain. The IDE decision was changed from VS Code only on 2026-12-15 so that previews are available (`RSK-019`).
- **Configuration variables**: `.env.example` is committed and lists every key: `LLM_API_KEY` (the default key of the default provider), `DEFAULT_LLM_PROVIDER` (`deepseek`), and `HF_TOKEN` (used only to upload index and model files from the developer machine, never read by the app). The provider's URL and model come from the app's preset table, so `LLM_URL` and `LLM_MODEL` are not part of the default configuration. The real `.env` stays local and is already listed in `.gitignore`.
- **Code quality**: ktlint (formatting), detekt (static analysis), and Android Lint, run by the pre-commit hook and in CI. Unit tests run with a JaCoCo coverage report that enforces 80% for domain and data code (UI code excluded).
- **Verification command**: `./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug` followed by `gitleaks detect`. It builds a debug APK, runs the checks and unit tests, and scans for secrets. Run from Git Bash on Windows.

---

## 7. Risk Assessment & MVP Roadmap

### Risk Matrix

Impact and Probability use 1 (Low) to 3 (High); Score = Impact × Probability. A score of 6 or more requires a mitigation plan. Drafted from the discovery discussion; scores are the author's judgment. gamug reviewed them in Phase 6 on 2026-12-15 and kept them as drafted, with a Phase 0 spike gate added for the four highest technical risks.

| Risk ID | Description | Impact | Probability | Score | Mitigation Plan |
| :--- | :--- | :---: | :---: | :---: | :--- |
| `RSK-001` | Semantic search (query embedding plus vector scan) exceeds the 2-second target on a 4 GB, 2021-era device. | High (3) | Medium (2) | **6** | Spike measures model load, memory, and latency early. Trigger to move to an approximate index if the target is missed. |
| `RSK-002` | Vector count grows past what a linear scan handles (passage-level vectors, several versions searched together). | Medium (2) | Low (1) | **2** | Keep verse-level vectors in the MVP. Revisit the index choice if more than about 100,000 vectors must be searched at once. |
| `RSK-003` | int8 quantization or the old spellings of RV 1858 and 1909 lower retrieval quality below the top-5 metric. | High (3) | Medium (2) | **6** | Evaluate on a Spanish test query set. Use normalized text for embedding if needed. Compare higher precision if the metric is missed. |
| `RSK-004` | Vectors, model, tokenizer, or e5 prefixes are mismatched, silently degrading search. | High (3) | Medium (2) | **6** | Metadata header on every index file, checked by the app. Automated test that rebuilds a sample and compares results. |
| `RSK-005` | The relevance indicator is misleading because e5 cosine scores are not calibrated. | Low (1) | High (3) | **3** | Rescale the indicator using the test query set, or show rank instead of a percentage. |
| `RSK-006` | The Kotlin tokenizer cannot reproduce the reference tokenizer output. | High (3) | Medium (2) | **6** | Parity test early. Python as a test oracle, and as the build tool only if parity fails. |
| `RSK-007` | Semantic search for Reina Valera 1909 or 1858 is unavailable until its vector download (about 12 MB or 3 MB) finishes or fails (poor connection, hosting outage). | Medium (2) | Medium (2) | **4** | Resumable download, clear progress and retry, exact-text search and reading work meanwhile. Verify the hosting repository stays public and stable. |
| `RSK-018` | The Play install (model about 113 to 118 MB plus default-version data) exceeds Google Play's size limits or discourages installs. | High (3) | Medium (2) | **6** | Verify Play limits early. Use an install-time asset pack for the model and vectors, and prefer the smallest model export that passes the quality metric. |
| `RSK-019` | The IDE preview or the emulator hides a UI problem that appears only on a real low-RAM device, or the IDE and the command-line Gradle build drift apart (different JDK or settings). | Low (1) | Medium (2) | **2** | Set the IDE's Gradle JDK to JDK 17, run the verification command (not only the IDE build) before each push, and check each work item's UI on an emulator or a phone. Keep composables small, with previews. |
| `RSK-008` | The Hugging Face token is shipped inside the app and extracted. | High (3) | Low (1) | **3** | Token used only for uploads from the developer machine. Download from a public repository. Add a check that the token is not in app builds. |
| `RSK-009` | The bundled default LLM API key is extracted and abused. | Medium (2) | High (3) | **6** | Provider-side spending cap, key rotation each release, user override in Settings. Proxy planned for a later phase. |
| `RSK-010` | Redistribution terms are not met: Gómez 2004 is free for non-profit use only, and RV 1960 permission is pending. | High (3) | Medium (2) | **6** | Keep the app free, show each version's license note (`FR-008`), confirm Google Play acceptance of the restriction before release, exclude RV 1960 until permission is granted. |
| `RSK-011` | Dataset licenses or attribution are missed: OpenBible (CC BY), STEPBible TIPNR (unverified), Nave's (some editions are not public domain). | Medium (2) | Medium (2) | **4** | Confirm each license and edition before use. Show attributions in the app (`FR-039`, `FR-044`). |
| `RSK-012` | Verse numbering differs between the datasets and the three Reina Valera files, creating wrong or missing links. | Medium (2) | High (3) | **6** | Validate numbering per dataset and version before use. Report unmatched links. RV 1858 is New Testament only. |
| `RSK-013` | AI-translated topic and person names contain errors or misleading terms. | Medium (2) | Medium (2) | **4** | Label as AI-translated (`FR-043`), keep the English name, review a sample with a Spanish reviewer. |
| `RSK-014` | ONNX Runtime Mobile does not support 16 KB page sizes required for Google Play. | High (3) | Medium (2) | **6** | Verify before adopting. Check LiteRT as the alternative in the runtime matrix. |
| `RSK-015` | Hybrid ranking of semantic and exact-text results is custom code that is hard to tune. | Medium (2) | Medium (2) | **4** | Start with simple reciprocal rank fusion and tune on the test query set. |
| `RSK-016` | Adding a Bible version or changing the model requires rebuilding and re-hosting the index files. | Low (1) | Medium (2) | **2** | Repeatable index build module and versioned file names. |
| `RSK-017` | The first release holds every Must and Should Have group, which is too large to deliver and test as one release. | High (3) | High (3) | **9** | Split the groups into phased releases in the roadmap (Phase 6). Done 2026-12-15: Release 1 holds only Must Have; four Should Have groups follow in Releases 2 to 4. Remaining exposure: Release 1 is still large, so the Phase 0 spike gate runs first. |

### Phased Roadmap

Decided by gamug on 2026-12-15. The MVP holds every Must Have requirement plus two Should Have requirements, `FR-034` and `FR-035` (save toggle and delete for AI conversations), which move into Release 1 because the AI chat saves conversations and the user must be able to delete them. They keep their Should Have priority. Nothing else is in the MVP. Each Should Have group becomes a later release. No calendar dates are set: each release ends when its exit criteria hold, and the order below can change only through a re-approval.

- **Phase 0, Spike gate (before Release 1 building starts)**: Four of the validation spikes in section 4 run on a 4 GB, 2021-era device or an emulator set to match. Each bullet below states its pass condition; if one fails, its mitigation is applied and the plan is revisited before building continues.
  - ONNX Runtime Mobile supports 16 KB page sizes, with LiteRT as the alternative (`RSK-014`).
  - The Kotlin tokenizer matches the reference tokenizer output (`RSK-006`).
  - Query embedding plus the vector scan answers within 2 seconds, with the model load and memory measured (`RSK-001`).
  - The Play install, with the model and default-version data, fits Google Play's size limits (`RSK-018`).
- **MVP, Release 1 (use cases `UC-001` to `UC-006` and `UC-013`)**: Read and navigate, choose a Bible version, interact with a verse and notes, Charlar as one screen (the bottom bar has the tabs Leer, Charlar, and Ajustes) with the Buscar mode (offline reference and exact search), the Buscar en detalle mode, and Pensamiento profundo shown disabled, provider setup, and saved-chat controls. Requirements: `FR-002` to `FR-027`, `FR-034`, `FR-035`, `FR-038`, `FR-045`, `FR-046`, `FR-049` (amended by the user on 2026-12-18). Exit criteria: search meets the top-5 quality metric on the Spanish test query set, citation integrity is 100% on the test set, the verification command passes, and the app is released on Google Play with the license notes of `FR-008`. Open risks tracked here: `RSK-003`, `RSK-004`, `RSK-007`, `RSK-009`, `RSK-010`, `RSK-015`.
- **Release 2, Sermon workspace (Should Have, `UC-009` to `UC-011`, and message selection in `UC-005`)**: Create a sermon project, edit a structured outline with verses added from the reader or search, generate an AI-suggested outline, and select chat messages to copy, share, or turn into a prédica (Crear prédica). Requirements: `FR-028` to `FR-032`, `FR-051`. Gives the Preacher persona its main value.
- **Release 3, Verse context (Should Have, `UC-007`)**: Verse context explorer with surrounding verses, the full chapter, and related passages found by semantic search. Requirement: `FR-033`.
- **Release 4, Study data and delivery (Should Have, `UC-008`, `UC-012`, `UC-014`, `UC-015`)**: Cross-references and topics, preaching mode, search by scope, and browsing topics and people, and the offline Bible knowledge graph for Pensamiento profundo. Requirements: `FR-036`, `FR-037`, `FR-039` to `FR-044`, `FR-050`. This release depends on the dataset license and numbering checks and the AI translation review (the section 4 spikes; `RSK-011`, `RSK-012`, `RSK-013`), which run before it starts.
- **Not scheduled (outside this plan)**: a proxy server that hides the default API key (`RSK-009`), Reina Valera 1960 once permission is granted (`RSK-010`), an English user interface, and the other Won't Have items in section 3. Each needs its own decision and approval to enter a release.

---

## 8. Governance & Workflow

- **Version control**: Integration branch `master`. No direct commits to `master`: every change goes through a pull request with CI passing. Unrelated work never goes on the branch of an open pull request; it gets its own branch and pull request.
- **Commits**: Conventional Commits with the template's `[FR][WI][TASK]` suffix, enforced by a commit-msg hook kept in a committed `.githooks/` directory and enabled with `core.hooksPath` (author's call: it needs no Python or Node). The hooks and CI run gitleaks as the secret scanner, configured to catch `LLM_API_KEY` and `HF_TOKEN`.
- **CI**: The ordered gates run in the inherited `.github/workflows/validators.yml`, which is the project's CI file: (1) gitleaks, (2) ktlint, (3) detekt, (4) Android Lint, (5) unit tests with the JaCoCo coverage check, (6) debug APK build. The discovery and format checks from the template stay. The gate order is the author's call.
- **Tool configuration**: Canonical files: `.editorconfig` (ktlint), `config/detekt/detekt.yml`, `lint.xml`, `gradle/libs.versions.toml`, and `.gitleaks.toml`. Layout (author's call): Gradle module `app/` for the Android app, with `src/main`, `src/test` (unit tests), and `src/androidTest`; Gradle module `index-builder/` for the Kotlin/JVM index build. Test fixtures are small hand-made excerpts under `src/test/resources`, never full Bible files or full vector files, so test data respects each version's license.
- **Coding agent**: Claude Code. Instruction file `CLAUDE.md`, created with `/init` if missing, not tracked in Git (`CLAUDE.md` is added to `.gitignore` during environment setup, WI-004). It must reference `docs/PRODUCT.md`, `adr.md`, `.sdd/constitution.md`, `.sdd/SPEC.md`, `.sdd/PLAN.md`, and `.sdd/TASKS.md`.
- **Agent limits**: The agent needs the developer's approval before adding a dependency or library (including Gradle plugins and native libraries), changing architecture or an ADR, changing data or schema (Room schema, index file format, verse identifier format), and changing CI, hooks, or secrets handling. Destructive-history boundary: no force-push, and no hard reset or discarding of changes, without approval. After pushing a pull request branch, the agent leaves the working tree on that branch.
- **Naming**: These terms must not be renamed: Charlar and Buscar (Buscar is the default offline mode of Charlar); Preparar Predicación and Modo Predicación; Análisis bíblico; the trust labels Verificada, Sugerida por IA, and Traducido por IA.
- **Governance**: Constitution version `1.0.0`, ratified on the date `docs/PRODUCT.md` is approved by gamug, with amendments logged in `.sdd/CHANGELOG.md`.

---

## 9. Approval

- **Approved by**: gamug
- **First approved on**: 2026-12-15
- **Approved on**: 2026-12-31
- **Approved content**: sha256:21e88f5c4e4cf895e91bc9edffb8bcc18791d5dbf2ac0d2dbb792e0d8554ca3c

## Configuration Decisions

Source is `PRODUCT.md § <section>` (an existing heading, or its number, with no subsections and whose text contains the value) or `user, YYYY-MM-DD` for values the user decided or confirmed. Lists and maps are recorded as compact JSON; escape `|` as `\|`.

| Key | Value | Source |
| :--- | :--- | :--- |
| `agent.destructive_history_boundary` | {"force-push":"no force-push","hard reset or discarding changes":"no hard reset or discarding of changes","exception":"without approval"} | PRODUCT.md § Governance & Workflow |
| `agent.init_command_if_missing` | /init | PRODUCT.md § Governance & Workflow |
| `agent.instruction_file` | CLAUDE.md | PRODUCT.md § Governance & Workflow |
| `agent.leave_on_pr_branch` | yes | user, 2026-12-15 |
| `agent.must_exist` | yes | user, 2026-12-15 |
| `agent.must_reference` | ["docs/PRODUCT.md","adr.md",".sdd/constitution.md",".sdd/SPEC.md",".sdd/PLAN.md",".sdd/TASKS.md"] | PRODUCT.md § Governance & Workflow |
| `agent.scope_expansion_requires_approval` | ["adding a dependency or library (including Gradle plugins and native libraries)","changing architecture or an ADR","changing data or schema (Room schema, index file format, verse identifier format)","changing CI, hooks, or secrets handling"] | PRODUCT.md § Governance & Workflow |
| `agent.tracked` | no (added to .gitignore during environment setup) | user, 2026-12-15 |
| `agents.enabled` | true | user, 2026-12-27 |
| `agents.tiers.cheap` | haiku | user, 2026-12-27 |
| `agents.tiers.medium` | sonnet | user, 2026-12-27 |
| `agents.tiers.strong` | opus | user, 2026-12-27 |
| `code_git.commit_trailer` | none | user, 2026-12-27 |
| `code_git.direct_commits_to_integration_branch` | no | user, 2026-12-15 |
| `code_git.pr_trailer` | none | user, 2026-12-27 |
| `code_git.unrelated_work_on_inflight_pr` | it gets its own branch and pull request | PRODUCT.md § Governance & Workflow |
| `commands.ci_test` | ./gradlew testDebugUnitTest jacocoCoverageVerification | user, 2026-12-15 |
| `commands.dependency_install` | ./gradlew dependencies | user, 2026-12-15 |
| `commands.format_check` | ./gradlew ktlintCheck | user, 2026-12-15 |
| `commands.lint` | ./gradlew detekt lint | user, 2026-12-15 |
| `commands.pre_commit` | ./gradlew ktlintCheck detekt lint testDebugUnitTest assembleDebug && gitleaks detect | user, 2026-12-15 |
| `commands.test` | ./gradlew testDebugUnitTest | user, 2026-12-15 |
| `commands.type_check` | ./gradlew assembleDebug | user, 2026-12-15 |
| `domain_sections` | [{"title":"Bible Text and Versions","rules":["Verses are identified as book-chapter-verse, independent of the version (adr-009).","Bible text comes only from the three bundled Reina Valera files; Reina Valera Gómez 2004 is the default version.","Reina Valera Gómez 2004 is free for non-profit use only: the app stays free and shows each version's license note.","Reina Valera 1960 is excluded until permission is granted.","Reina Valera 1858 holds the New Testament only; the app shows only the available books."]},{"title":"Search and Embeddings","rules":["Semantic search runs fully on the device with multilingual-e5-base (int8) through ONNX Runtime Mobile and needs no network (adr-005).","There is one index per version, and every index file carries a metadata header (model, dimension, preprocessing version) that the app checks.","The index build and the app use the same Kotlin tokenizer.","Exact-text search ignores accents, capitalization, and old spellings.","Search answers within 2 seconds on a 4 GB, 2021-era device."]},{"title":"AI Providers and Citations","rules":["One provider interface with one adapter per provider; the URL and model come from a preset table (adr-007).","Every citation is a verse-ID tag validated against the retrieved verses; an unverified citation is never rendered as a link (adr-008).","API keys are never logged or shown in chat, and a key entered by the user is stored encrypted.","HF_TOKEN is used for uploads only and never ships in the app.","AI answers follow the Análisis bíblico rules."]},{"title":"User Data and Privacy","rules":["Bookmarks, highlights, notes, chats, and sermons stay on the device, and no account is required.","The user can turn chat saving off and delete saved chats.","Only the question and the retrieved verse text are sent to the chosen provider."]},{"title":"Reference Datasets and Attribution","rules":["Confirm each dataset's license and edition before using it.","Show the required attributions in the app.","AI-translated topic and person names are labeled Traducido por IA and keep the English name."]},{"title":"Android Platform and Performance","rules":["The minimum supported Android version is 8.0 (API 26), and the user interface is in Spanish.","Model loading, index scans, and downloads never block the UI thread.","Release builds contain no secret except the capped default LLM key."]}] | user, 2026-12-21 |
| `governance.amendment_log_source` | .sdd/CHANGELOG.md | PRODUCT.md § Governance & Workflow |
| `governance.last_amended` | 2026-12-27 | user, 2026-12-27 |
| `governance.ratified` | 2026-12-15 | user, 2026-12-15 |
| `governance.version` | 3.0.0 | user, 2026-12-27 |
| `known_constraints` | ["The app must stay free: Reina Valera Gómez 2004 is licensed for non-profit use only (RSK-010)","Reina Valera 1960 is excluded until written permission is obtained","All user data stays on the device; there are no accounts and no backend server","HF_TOKEN is used only from the developer machine for uploads and never appears in an app build (RSK-008)","The default LLM API key inside the app can be extracted: it is provider-capped and rotated each release until a proxy exists (RSK-009)","The Phase 0 spikes (16 KB page support, tokenizer parity, 2-second search, Play size) must pass before Release 1 building continues","Topic and person datasets (OpenBible, Nave's, TIPNR) are used only after their license and verse numbering are verified (RSK-011, RSK-012)","The command-line verification command must pass, not only the Android Studio build (RSK-019)"] | user, 2026-12-15 |
| `long_running.progress_library` | own code | user, 2026-12-28 |
| `naming.mappings` | {"AI chat mode":"Charlar","search mode":"Buscar","sermon preparation":"Preparar Predicación","sermon delivery":"Modo Predicación","AI answer rules":"Análisis bíblico","verified citation label":"Verificada","AI outline label":"Sugerida por IA","AI translation label":"Traducido por IA"} | PRODUCT.md § Governance & Workflow |
| `project.excluded_components` | ["character life summaries and AI-generated lessons","passage comparison","AI sermon review","accounts and cloud sync","a proxy server that hides the API key","an English UI","Reina Valera 1960"] | PRODUCT.md § 1 |
| `project.integration_branch` | master | PRODUCT.md § Governance & Workflow |
| `project.kind` | native Android app | PRODUCT.md § adr-001 |
| `project.name` | Evangeliza | PRODUCT.md § Application: Evangeliza |
| `project.shared_source_dir` | core/src/main | user, 2026-12-15 |
| `project.shared_tests_dir` | core/src/test | user, 2026-12-15 |
| `project.source_dir` | app/src/main | user, 2026-12-15 |
| `project.tests_dir` | app/src/test | user, 2026-12-15 |
| `project_structure.config` | {"ktlint":".editorconfig","detekt":"config/detekt/detekt.yml","Android Lint":"lint.xml","dependency versions":"gradle/libs.versions.toml","secret scanning":".gitleaks.toml"} | PRODUCT.md § Governance & Workflow |
| `project_structure.tests` | {"unit tests":"src/test","instrumented tests":"src/androidTest","fixtures":"small hand-made excerpts under `src/test/resources`, never full Bible files or full vector files; short public-domain Reina Valera excerpts are allowed in fixtures and design pages"} | user, 2026-12-27 |
| `quality.ci_file` | .github/workflows/validators.yml | PRODUCT.md § Governance & Workflow |
| `quality.ci_gate_order` | ["gitleaks","ktlint","detekt","Android Lint","unit tests with the JaCoCo coverage check","debug APK build","python scripts/validate_sdd.py tracking","python scripts/validate_sdd.py design"] | user, 2026-12-27 |
| `quality.commit_hook` | a commit-msg hook kept in a committed `.githooks/` directory and enabled with `core.hooksPath` | PRODUCT.md § Governance & Workflow |
| `quality.secret_scanner` | gitleaks | PRODUCT.md § Governance & Workflow |
| `review.min_rounds` | 2 | user, 2026-12-27 |
| `runtime.dependency_manifest` | gradle/libs.versions.toml | PRODUCT.md § Development Environment Setup |
| `runtime.language` | Kotlin | PRODUCT.md § Development Environment Setup |
| `runtime.lockfile` | gradle.lockfile | user, 2026-12-15 |
| `runtime.package_manager` | Gradle | PRODUCT.md § Development Environment Setup |
| `runtime.version` | pinned in gradle/libs.versions.toml, built with JDK 17 | user, 2026-12-15 |
| `ui.has_interface` | true | user, 2026-12-27 |
| `ui.kinds` | ["mobile app"] | user, 2026-12-27 |
