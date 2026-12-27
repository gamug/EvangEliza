# Evangeliza

Evangeliza is a free Spanish Bible study app for Android. It has a reader for the bundled Reina Valera versions, offline semantic and exact-text search, an AI chat (Charlar) that cites only verified verses, and a planned sermon workspace. The product definition is in [`docs/PRODUCT.md`](./docs/PRODUCT.md).

## Status

The project is in initialization (FR-001). The app is a minimal Jetpack Compose skeleton. Product work starts with the Phase 0 spikes in [`.sdd/PLAN.md`](./.sdd/PLAN.md).

## Get started

You need Git 2.9 or later (Git Bash on Windows 11), a JDK 17 or later to start Gradle, the Android SDK with accepted licenses, and gitleaks 8.x. Then run, from the repository root:

```bash
sh scripts/init.sh
sh scripts/init.sh --verify
```

The first command checks the prerequisites, enables the Git hooks and resolves the locked dependencies. The second also runs the CI gates. See [`docs/ENVIRONMENT.md`](./docs/ENVIRONMENT.md) for the prerequisites, the hooks, CI and recovery.

## How work is done

The sources of truth are [`docs/PRODUCT.md`](./docs/PRODUCT.md), [`adr.md`](./adr.md), [`.sdd/constitution.md`](./.sdd/constitution.md), [`.sdd/SPEC.md`](./.sdd/SPEC.md), [`.sdd/PLAN.md`](./.sdd/PLAN.md), [`.sdd/TASKS.md`](./.sdd/TASKS.md) and [`.sdd/CHANGELOG.md`](./.sdd/CHANGELOG.md).

Work is traced as FR > WI > Task: every Work Item belongs to a functional requirement, and every task belongs to one Work Item.

Work follows the agent tiers of the constitution (3.0.0, `adr-022`): a Reader, a Manager, Designers, a Developer and a Reviewer on `haiku`, `sonnet` and `opus`, started by the main session (the Coordinator). Each Work Item has a planning pull request, and each pull request gets at least two commented review rounds. `python scripts/validate_sdd.py tracking` and `design` check the SDD files in CI.

Commits follow Conventional Commits with the traceability suffix, and the `commit-msg` hook checks it:

```text
type(scope): imperative summary [FR-002][WI-003][TASK-007]
```

Approval from the owner is needed before a new dependency, an architecture or ADR change, a data or schema change, or a change to CI, hooks or secrets.

## Repository layout

```text
.
├── app/                        # The Android app (Kotlin, Jetpack Compose)
├── config/detekt/              # detekt configuration
├── gradle/                     # Version catalog and wrapper
├── lint.xml                    # Android Lint configuration
├── .editorconfig               # ktlint rules
├── scripts/                    # init.sh (environment) and test-hooks.sh (hook self-test) and validate_sdd.py (SDD checks)
├── .githooks/                  # commit-msg, pre-commit and pre-push hooks
├── .github/workflows/validators.yml  # CI: quality gates and template checks
├── .github/dependabot.yml      # Dependency update proposals
├── docs/                       # PRODUCT.md and ENVIRONMENT.md
├── .sdd/                       # Constitution, specification, plan, tasks and changelog
├── adr.md                      # Architecture decision records
├── skills/sdd-init/            # SDD template v2.0.1 (config, constitution render, validators)
└── tests/                      # Tests of that tooling and the Markdown format check
```

## Writing Markdown

Write one paragraph or list item per line; do not hard-wrap at a column. Write ADR in uppercase in prose and headings. `tests/test_markdown_format.py` checks both in CI.

## License

See [`LICENSE`](./LICENSE). The `bible/` source files are not committed, and Reina Valera Gomez 2004 is free for non-profit use only.

Built from [SDD Template](https://github.com/gamug/sdd-template) by Gabriel Jaime Múnera González.
