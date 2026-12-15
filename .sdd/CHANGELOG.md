# Changelog

## Usage

Record completed Work Items and their associated tasks here after verification. Include the relevant WI/task identifiers, a concise summary of the delivered change, and the verification result. Keep active work in `TASKS.md`; this file is the historical record of completed work.

## 2026-12-15

### WI-001 — Run the discovery skill and create PRODUCT.md (TASK-001 to TASK-004)

- Wrote and approved `docs/PRODUCT.md` (45 product requirements, 13 user stories, 15 use cases, 19 risks, phased roadmap, environment and governance) and accepted the ten discovery ADRs in `adr.md`.
- Verification: `validate_discovery.py docs/PRODUCT.md` passes without `--draft`. The ADR blocks in `adr.md` match section 5 apart from the status fields.

### WI-002 — Create config.yaml (TASK-005 to TASK-008)

- Built `config.yaml` with its 41 keys. Values stated in `docs/PRODUCT.md` cite their section; the others, including the six domain sections and the eight project constraints, were confirmed by the user on 2026-12-15 and are recorded in the `Configuration Decisions` table.
- Verification: `validate_config.py check` passes.

### WI-003 — Render constitution.md and synchronize SDD objects (TASK-009, TASK-010)

- Rendered `.sdd/constitution.md` version 1.0.0 from `config.yaml` and created `.sdd/SPEC.md`, `.sdd/PLAN.md`, `.sdd/TASKS.md` and this changelog from `docs/PRODUCT.md`. The product requirements are listed in the specification with their releases; product Work Items are added when each release starts.
- Verification: `validate_config.py render --verify` passes.


### Constitution amendment 1.1.0 — staged agent workflow (adr-011)

- Section: Coding-agent conduct. Change: every Work Item and task that changes code or configuration follows Read (Haiku), Design (Opus), Code (Sonnet), Verify (pre-commit gate), delegated to the subagents in `.claude/agents/`; a typo, comment, or one-line fix may skip Design. Rationale: one owner and one written output per stage, and the expensive model is not spent on bulk reading. Migration: none for existing work; later Work Items follow the workflow. Until WI-006 creates the Gradle project, Verify runs the repository checks (`validate_config.py check`, `render --verify`, and `python -m unittest discover -s tests`) because `./gradlew` does not exist yet.
- Added the bullets to the SDD constitution template (`skills/sdd-init/memory/constitution.md`) because the section is fixed text there, re-rendered `.sdd/constitution.md`, raised `governance.version` to 1.1.0, accepted `adr-011`, and added the three subagent files and the local `CLAUDE.md`, which is not tracked.
- `docs/PRODUCT.md` section 8 is unchanged and stays as approved; only its `Configuration Decisions` row for `governance.version` changed.
- Verification: `validate_config.py check` and `render --verify` pass; the repository tests pass.

### WI-004 — Create folders and non-programmatic dependencies (TASK-011, TASK-012)

- Created the `app/` and `index-builder/` source and test folders with `.gitkeep` files only, the `.githooks/` folder (hooks come in WI-006), `.env.example` with placeholder values, and the canonical configuration files `config/detekt/detekt.yml`, `lint.xml`, `gradle/libs.versions.toml`, and `.gitleaks.toml` without versions or custom rules (filled in WI-005 and WI-006). Extended `.gitignore` for Android, Gradle, Android Studio (`.idea/`), signing files, the local `bible/` source files, and every `.env.*` variant except `.env.example`, and `.gitattributes` for line endings.
- Verification: the TASK-012 path, ignore-rule and no-source-code checks pass; `validate_config.py check`, `render --verify`, and the repository tests pass. Gradle and gitleaks gates are not available until WI-005 and WI-006.
