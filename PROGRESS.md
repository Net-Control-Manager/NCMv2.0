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

## 2026-12-16 18:13 — T3
- Result: done. `./mvnw clean verify` passes (14 tests, 10 of them architecture rules).
- What changed: `ArchitectureTest`, `backend/lombok.config`, ArchUnit 1.5.1 (`archunit-junit6`, because Spring Boot 4.2.0 ships JUnit 6).
- Reused: ArchUnit's built-in field-injection rule
- Proofs (R4; violations removed, none committed). Each ArchUnit violation failed `./mvnw verify` naming the rule:
  - AC2: controller using a repository → `AC2_controllersDoNotDependOnRepositories`
  - AC3: `@Autowired` field → `AC3_noFieldInjection`; `@Data` → compile error "Use of @Data is flagged according to lombok configuration"
  - `@Autowired` setter → `noAutowiredMethods`
  - Controller using another feature's service → `controllersDependOnlyOnOwnServicesAndDtos`
  - Service using another feature's repository → `repositoriesStayInsideTheirFeature`
  - Service using another feature's entity → `entitiesStayInsideTheirFeature` (stand-in `@Entity`; JPA arrives in T5)
  - Two features depending on each other → `featuresAreFreeOfCycles`
  - `common` using a feature → `commonDependsOnNoFeature`
  - `*Response` outside `dto`, and a `*Request` that isn't a record → `requestsAndResponsesAreRecordsInDtoPackages`
  - `@SuperBuilder` → `noLombokSuperBuilder`
  - Every other setting in `lombok.config` fails the compile when its annotation is used. `@CustomLog` fails because it isn't configured, before its ban is reached.
  - A correct feature using all five allowed Lombok annotations passes every rule.
- Known gap: Lombok's `@Tolerate` is not blocked. It is a marker that generates no code.
- Not automated, check in review: "package-private where possible" (§4.4) and where allowed Lombok annotations are used, such as `@Setter` on entities only (§4.7).
- ⚠️ Owner: one addition to the approved plan, the `noLombokSuperBuilder` rule, because Lombok ignores its own setting for it.
