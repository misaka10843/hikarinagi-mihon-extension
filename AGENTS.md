# Suwayomi / Mihon extensions

- All extensions live under `extensions/` and retain their own package names, source IDs, settings keys and version numbers.
- Hikarinagi and lizilizi are modules of the root Gradle project. Komga is a separate Gradle project under `extensions/komga/`; use its own wrapper and read its AGENTS.md and CONTRIBUTING.md before changing it.
- Preserve compatibility with both Mihon and Suwayomi. For Komga, retain the serialization compile dependency constraint and run `verifyKomga` after changing DTOs, dependencies or shrinker rules.
- Validate the affected extension's build and relevant tests. Distinguish automated checks from live source, login and reading verification.
- Never commit credentials, captures, downloaded manga, official APKs, keystores or generated build outputs. Read extension-specific instructions before editing an extension.
- Only push or publish when the user requests it.
