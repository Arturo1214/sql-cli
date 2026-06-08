# Tasks: PostgreSQL Test Hardening

## Review Workload Forecast

| Field                   | Value       |
| ----------------------- | ----------- |
| Estimated changed lines | 120-220     |
| 400-line budget risk    | Low         |
| Chained PRs recommended | No          |
| Suggested split         | Single PR   |
| Delivery strategy       | ask-on-risk |
| Chain strategy          | pending     |

Decision needed before apply: No
Chained PRs recommended: No
Chain strategy: pending
400-line budget risk: Low

### Suggested Work Units

| Unit | Goal                                                          | Likely PR | Notes                                                |
| ---- | ------------------------------------------------------------- | --------- | ---------------------------------------------------- |
| 1    | Add PostgreSQL smoke hardening tests and minimal test support | PR 1      | Single slice; targeted and full Maven tests included |

## Phase 1: RED Smoke Tests

- [x] 1.1 Add failing `missingPostgreSqlDriverFailsClearly` in `oracle-script-cli/src/test/java/com/example/oraclescript/OracleScriptCliSmokeTest.java`; assert exit `2`, `No suitable driver`, and no password leak.
- [x] 1.2 Add failing `initWithoutPostgreSqlSchemasPersistsPublic` in `OracleScriptCliSmokeTest.java`; run `init --type postgresql` without `--schemas` and assert saved `type=POSTGRESQL`, `schemas=public`.
- [x] 1.3 Run `mvn -Dtest=OracleScriptCliSmokeTest test` from `oracle-script-cli` and confirm both new tests fail for the expected reasons.

## Phase 2: GREEN Test Harness

- [x] 2.1 Extend `OracleScriptCliSmokeTest.java` with `runCli(List<String> jvmArgs, String classpath, String... args)` and a PostgreSQL-driver-filtered classpath helper.
- [x] 2.2 Create `oracle-script-cli/src/test/java/com/example/oraclescript/StubPostgresDriver.java` accepting only the test URL and returning `ProxyJdbc` schemas including `public`.
- [x] 2.3 Use child-JVM registration via JVM args or classpath setup in `OracleScriptCliSmokeTest.java` so the omitted-schema test is deterministic without a live PostgreSQL server.
- [x] 2.4 Modify `oracle-script-cli/src/test/java/com/example/oraclescript/ProxyJdbc.java` only if the stub driver needs extra `Connection` or `Statement` proxy behavior.
- [x] 2.5 Modify `oracle-script-cli/src/main/java/com/example/oraclescript/JdbcConnectionFactory.java` only if a tiny system-property driver-loading seam is required.

## Phase 3: REFACTOR and Verification

- [x] 3.1 Refactor smoke-test helpers in `OracleScriptCliSmokeTest.java` for readable classpath filtering and child-JVM argument assembly.
- [x] 3.2 Run `mvn -Dtest=OracleScriptCliSmokeTest test` from `oracle-script-cli` and verify both spec scenarios pass.
- [x] 3.3 Run `mvn test` from `oracle-script-cli` to prove no regression across existing Java 8 tests.
