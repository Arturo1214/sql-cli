## Exploration: cli-oracle

### Current State

`testoracle` is primarily a JHipster 8.7.0 Spring Boot monolith using Gradle, Java 17, Oracle SQL, JPA/Hibernate, Liquibase, JWT, Undertow, and JUnit/Testcontainers. Separately, the repository contains `oracle-script-cli`, a standalone Maven Java 8 module that builds an executable shaded JAR for terminal-only Oracle work.

The CLI already supports connection initialization, named profiles, direct legacy execution, SQL execution from inline text or `@file.sql`, safe mode for write/DDL statements, CSV export, table discovery, column search, samples, table detail, indexes, constraints, FK navigation, counts, execution plans, and local history. The README explicitly frames it as a console tool for Oracle work, especially QA exploration.

The change name `cli-oracle` is therefore best interpreted as continuing or hardening the existing `oracle-script-cli` module, not creating a new CLI from scratch. The main open ambiguity is whether the next change should focus on reliability, usability, testing, security, packaging, or integration with the root JHipster project.

### Affected Areas

- `oracle-script-cli/src/main/java/com/example/oraclescript/OracleScriptCli.java` — command parsing, command registry, safe mode, SQL builders, history, usage output, and most user-facing CLI behavior live in one large class.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlScriptRunner.java` — JDBC execution, transaction handling, statement splitting, console table formatting, and CSV export behavior.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConfigStore.java` — persisted profile/config handling; currently stores credentials as plain text in user home.
- `oracle-script-cli/src/main/java/com/example/oraclescript/ConnectionConfig.java` — simple immutable connection holder.
- `oracle-script-cli/src/main/java/com/example/oraclescript/SqlExecutionResult.java` — minimal wrapper for console output.
- `oracle-script-cli/pom.xml` — Java 8 Maven shaded JAR packaging and Oracle JDBC dependency.
- `oracle-script-cli/README.md` — user contract for commands, usage examples, safe mode, profile behavior, CSV export, and known plaintext password warning.
- `openspec/config.yaml` — SDD context currently describes the root JHipster app, so future SDD phases should explicitly note that this change targets a nested Java 8 Maven CLI module with different tooling.

### Approaches

1. **Stabilize the existing CLI** — Treat `cli-oracle` as a quality pass over the current module: add tests around parsing, safe mode, statement splitting, SQL builders, CSV escaping, and config/profile behavior; document target behavior before touching implementation.

   - Pros: Protects an already useful tool, reduces regression risk, fits the current codebase state, and gives future improvements a safety net.
   - Cons: Less visible new functionality; may require introducing a Maven test dependency and test structure not currently present in the nested module.
   - Effort: Medium

2. **Expand QA-oriented Oracle exploration** — Add more terminal workflows such as schema/object listing, views, synonyms, packages/procedures, grants, column stats, row count estimates, or explain-plan ergonomics.

   - Pros: Directly increases value for QA users with terminal-only access.
   - Cons: Existing command surface is already broad; without tests and sharper scope this risks growing the large `OracleScriptCli` class further.
   - Effort: Medium

3. **Improve packaging and project integration** — Add root-level scripts/docs for building/running the nested CLI, clarify Java 8 vs root Java 17 expectations, and possibly expose Maven commands through documentation or package scripts.

   - Pros: Makes the tool easier to find and use inside a repo whose root README still describes only the JHipster app.
   - Cons: Does not improve CLI behavior directly; may blur separation between the root app and the standalone CLI if overdone.
   - Effort: Low

4. **Credential/security hardening** — Replace or supplement plaintext profile storage with safer credential handling, environment-variable overrides, prompt-based password input, or explicit config hygiene.
   - Pros: Addresses the most visible security caveat in the README.
   - Cons: Needs user decision on acceptable UX and environment constraints; secure storage differs by OS and may conflict with the goal of a simple terminal-only Java 8 tool.
   - Effort: Medium to High

### Recommendation

Start with **Stabilize the existing CLI** as the primary scope for `cli-oracle`, with a small packaging/documentation boundary if needed. The module is already functional and broad; the best next SDD proposal should prevent regressions before adding more commands. A useful first proposal would define `cli-oracle` as: "make the existing Oracle Script CLI safer, testable, and easier to operate from the repository," while explicitly excluding root JHipster application changes.

Suggested scope boundaries:

- Include behavior specs for command parsing, config/profile resolution, safe mode, statement splitting, CSV export, and read-only metadata commands.
- Include Maven test setup for `oracle-script-cli` if proposal/spec confirms strict TDD applies to this nested module.
- Include README/root discoverability updates only if they clarify how to build/run the existing CLI.
- Exclude changing the root Spring Boot/JHipster app unless the user explicitly wants integration.
- Exclude new Oracle write/DDL automation unless guarded by `--force` and covered by specs.
- Exclude credential-store replacement until the user chooses an acceptable security/UX tradeoff.

Open questions for the user before proposal:

- Should `cli-oracle` mean stabilizing/testing the existing CLI, adding new Oracle exploration commands, improving packaging/docs, or hardening credentials?
- Is Java 8 still mandatory for the CLI, even though the root application is Java 17?
- Should tests avoid real Oracle connections and focus on pure parsing/SQL-generation behavior, or should integration tests use Oracle XE/Testcontainers?
- Should plaintext saved passwords remain acceptable for controlled QA environments, or should the next change prioritize credential handling?

### Risks

- The root project and nested CLI use different build/runtime assumptions: root Gradle/Java 17 vs CLI Maven/Java 8.
- `OracleScriptCli.java` centralizes parsing, SQL generation, command dispatch, and output, so adding features without tests will increase coupling.
- Current config stores passwords in plaintext; changing that has UX and compatibility tradeoffs.
- Statement splitting is intentionally simple and may not handle PL/SQL blocks or complex Oracle scripts.
- Metadata queries target `USER_*` views, which limits visibility to the connected schema unless the scope changes.
- No tests exist under `oracle-script-cli/src/test`, so strict TDD would require establishing test scaffolding first.

### Ready for Proposal

Yes, if the proposal scopes `cli-oracle` as a bounded improvement to the existing `oracle-script-cli` module. The orchestrator should ask the user to confirm the primary focus, with stabilization/testing as the recommended default.
