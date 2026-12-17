# PROGRESS: session log

## 2026-12-16 17:49 — T1
- Result: done. `./mvnw verify` passes; with no modules yet, this proves only that the wrapper and root POM work.
- What changed: root `pom.xml` (aggregator, no modules yet), Maven wrapper (`only-script`, pinned SHA-256), `.gitattributes`, `.editorconfig`, `.env.example`, folder layout, `target/` added to `.gitignore` (all ARCHITECTURE §8.1 patterns checked). Owner-approved doc fixes: `DOMAIN.md` moved to `docs/`, ROADMAP Current Focus set to A1, compose files placed in the repo root (ARCHITECTURE §2, spec §7).
- Reused: nothing (first task)
- Versions (R2), latest stable on 2026-12-16:
  - T1: Maven 3.10.3, Maven Wrapper 3.3.4. Installed on the dev machine: JDK 25.0.5.1, Node 26.15.0 (LTS).
  - Candidates, compatibility not tested yet, confirmed by the task that adds each: Spring Boot 4.2.0, Lombok 1.18.48, MapStruct 1.6.3, lombok-mapstruct-binding 0.2.0, Spotless plugin 3.12.0, google-java-format 2.0.0, PMD plugin 3.28.0, JaCoCo 0.8.16, ArchUnit 1.5.1, springdoc 3.3.0, Testcontainers 2.0.5, frontend-maven-plugin 2.0.2.
- ⚠️ Owner: `java` on the PATH is JDK 11 and `JAVA_HOME` is unset. Set `JAVA_HOME` to `C:\Program Files\Java\jdk-25.0.5.1` so `./mvnw` works in your terminal from T2 onward.

## 2026-12-16 18:02 — T2
- Result: done. `./mvnw clean verify` passes (4 tests; Spotless, CPD and JaCoCo all run).
- What changed: `backend` module (Spring Boot 4.2.0, Java 25), `NcmApplication`, Actuator exposing only `health`, JSON logs in `prod`, annotation processors, Spotless, CPD and JaCoCo in `verify`.
- Reused: Lombok version and plugin defaults from Spring Boot's parent POM
- Versions confirmed working together: Spring Boot 4.2.0, Lombok 1.18.48 (managed by Boot), MapStruct 1.6.3, lombok-mapstruct-binding 0.2.0, Spotless plugin 3.12.0, google-java-format 2.0.0, PMD plugin 3.28.0 (PMD 7.17.0), JaCoCo 0.8.16.
- Proofs (R4; violations removed, none committed):
  - AC7 CPD: two classes sharing a duplicated method → `cpd-check` failed, "CPD 7.17.0 has found 1 duplication".
  - Spotless: badly formatted class → `spotless:check` failed, "The following files had format violations".
  - JaCoCo: untested `ProofService` → failed, "lines covered ratio is 0.00, but expected minimum is 0.80".
  - Annotation processors: MapStruct mapper between two Lombok classes compiled, and the generated code used the Lombok builder and getter.
  - Profiles: ran the jar. `dev` logs plain text, `prod` logs JSON; `/actuator/health` returns 200 and `/actuator/info` 404 in both.
- Note for T5: `ActuatorExposureTest` starts the full application, so it will need the shared Testcontainers database.
- ⚠️ Owner: nothing needed. The build prints JDK warnings caused by Lombok (`sun.misc.Unsafe`) and by the Byte Buddy test agent (dynamic loading). Both are harmless on Java 25 but may break on a future JDK.
