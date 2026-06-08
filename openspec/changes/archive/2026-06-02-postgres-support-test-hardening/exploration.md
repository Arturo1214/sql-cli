# Exploration: postgres-support-test-hardening

## Status

Ready for proposal

## Executive Summary

The current code already fails clearly when pgJDBC is missing (`SQLException: No suitable driver found...`), so the missing-driver warning can be hardened with a negative smoke test only. The remaining real gap is end-to-end proof that `init --type postgresql` with omitted `--schemas` persists the discovered default schema (`public`) through the CLI path, not just the unit-level resolver.

## Artifacts

- `oracle-script-cli/src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java` — best place for the missing-driver negative smoke test and the omitted-schema CLI round-trip.
- `oracle-script-cli/src/test/java/com/example/oraclescript/SchemaDiscoveryServiceTest.java` — already covers resolver logic; no production change needed.
- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` — current `init` path already discovers schemas when PostgreSQL schemas are omitted.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SchemaDiscoveryService.java` — already defaults to `public` when available.

## Next Recommended

Add two test-hardening slices only:

1. A negative smoke test that launches the CLI without the PostgreSQL driver on the classpath and asserts the failure remains clear.
2. A process-level `init` smoke test that omits `--schemas` for PostgreSQL and verifies the saved config contains `schemas=public`.

## Risks

- The omitted-schema e2e test needs a test-only JDBC stub/launcher to avoid depending on a live PostgreSQL instance.
- If the test harness is brittle about subprocess classpaths, the missing-driver test can become noisy; keep it filtered and explicit.

## Skill Resolution

- Loaded `sdd-explore`.
- Persistence mode: both (Engram + OpenSpec filesystem artifact).
- No application code changes were made.
