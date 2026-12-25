# nfex-spring

> **Nibfin experiments.** This repository is one of a series that tests how far [Nibfin](https://nibfin.com/) can go beyond everyday feature work. Each one starts from a Proposal with numbered rules. Nibfin splits it into Issues, its station writes and checks the work, and after every merge Nibfin starts a workflow that verifies the result.
>
> | Experiment | What Nibfin makes | Status |
> | --- | --- | --- |
> | [nfex-intro](https://github.com/taco3064/nfex-intro) | A narrated introduction film, as code | Done · [watch it](https://taco3064.github.io/nfex-intro/) |
> | [nfex-tetris](https://github.com/taco3064/nfex-tetris) | An old React 15 game, upgraded to React 19 | Upgrade done · [play it](https://taco3064.github.io/nfex-tetris/?lan=en) |
> | [nfex-spring](https://github.com/taco3064/nfex-spring) | A Spring Boot 2.6 backend, upgraded to Spring Boot 4 | Upgrade done |
> | [nfex-ctfd](https://github.com/taco3064/nfex-ctfd) | A Python platform on Flask 2 and SQLAlchemy 1.4, upgraded to Flask 3 and SQLAlchemy 2 | Upgrade done |
>
> **Try Nibfin:** [Quick start](https://nibfin.com/quick-start/) · [How it works](https://nibfin.com/how-it-works/) · [Beyond software](https://nibfin.com/extended-uses/) · [Live results](https://nibfin.com/live/) · [GitHub Marketplace](https://github.com/marketplace/nibfin) · [Claude plugin](https://claude.ai/customize/plugins/id/9d673008-814c-47be-8563-b7cfa7d05827%40anthropic-plugin-directory?via=directory)

A blogging backend written for Spring Boot 2.6, upgraded by Nibfin to Spring Boot 4 without changing what its clients see.

**This is a fork, with thanks to [Aisensiy](https://github.com/Aisensiy), its author, to [gothinkster](https://github.com/gothinkster) and to the project's contributors.** The application and its design are the original authors' work, from [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app), licensed under [MIT](LICENSE). Please give that repository your star. The original documentation is kept in this fork: [ORIGINAL-README.md](ORIGINAL-README.md).

**Why this project.** Its last change was in 2022, and two major releases of Spring Boot came out after it. The upgrade touches the `javax` packages, the Spring Security configuration, GraphQL, the database access and the date library at once. On a backend, a mistake rarely shows on a screen: a wrong status code or a changed date format breaks someone else's front end in silence. Can Nibfin upgrade every dependency and move the code to the style the new versions recommend, while every client keeps working?

## How Nibfin built this

| Step | In this repo |
| --- | --- |
| Proposal | What the API does and the upgrade rules, with numbered rules: what a client sees, how current the dependencies must be, and the order of an upgrade |
| Issues | [One request](https://github.com/taco3064/nfex-spring/issues/1) became 14 Issues: tests first, then the upgrades and the rewrites, then the clean-up. `Blocked by` decides the order |
| Build | Nibfin's station wrote the code for each Issue, checked the result against the rules and merged it |
| Verify | After each merge, Nibfin starts the `Test` workflow, which builds the project and runs its tests, and the `E2E` workflow, which starts the packaged application and calls it over HTTP |

## What changed

| Part | Before | After |
| --- | --- | --- |
| Framework | Spring Boot 2.6, `javax` packages | Spring Boot 4.2, `jakarta` packages and modular starters |
| Security | `WebSecurityConfigurerAdapter` | `SecurityFilterChain` with the lambda style |
| GraphQL | Netflix DGS 4 | Netflix DGS 12 |
| Database access | MyBatis starter 2, SQLite | MyBatis starter 4, SQLite; a database file from the old version still opens |
| JSON | Jackson 2 | Jackson 3 |
| Dates | Joda-Time | `java.time` |
| Tokens | JJWT 0.11 | JJWT 0.13 with its new builder and parser; tokens from the old version still work |
| Build | Gradle 7.4, compiled for Java 11 | Gradle 9.9, compiled for Java 17 |
| HTTP tests | None | A separate `apiTest` suite, written against the old version before anything was upgraded |

## What this experiment shows

- **A backend can cross two major versions from one request.** Going from Spring Boot 2.6 to 4.2 took 14 Issues and less than ten hours.
- **New versions mean new style.** The rules ask for the style the new version recommends, so Joda-Time, the old security configuration and the Jackson 2 code were replaced instead of being kept because they still worked.
- **Clients are the measure.** Nibfin first wrote tests for the old version's answers over HTTP, its tokens and its database file, so every later step was compared with what a client really gets.
- **Hidden checks agree.** We kept 40 checks of the old version, including a database it had written, out of Nibfin's sight and ran them on the upgraded one. All 40 pass.
- **The limits are honest.** A person stepped in once for a stopped Issue: the Gradle upgrade left temporary files in its workspace, and Nibfin did not get past that on its own. The work was also paused once to rename this repository.

## Use it as a reference

| To see | Look at |
| --- | --- |
| How the checks and the verification after each merge are set up | [`.nibfin/settings.json`](.nibfin/settings.json) and [`.github/workflows/`](.github/workflows/) |
| How a project gives Nibfin a JDK | [`.nibfin/Containerfile`](.nibfin/Containerfile) |
| How an old API is protected before an upgrade | [`src/apiTest/`](src/apiTest/) and [`src/test/java/io/spring/compat/`](src/test/java/io/spring/compat/) |
| How the new Spring Security style looks | [`WebSecurityConfig.java`](src/main/java/io/spring/api/security/WebSecurityConfig.java) |
| How the request was split and ordered | [Issues](https://github.com/taco3064/nfex-spring/issues?q=is%3Aissue) |

## Scripts

The build needs Java 17 or later.

| Script | Does |
| --- | --- |
| `./gradlew bootRun` | Runs the application at http://localhost:8080 |
| `./gradlew build` | Checks the format, runs the tests and packages the application |
| `./gradlew apiTest` | Runs the HTTP tests against an application already running at `API_BASE_URL` (for example `http://localhost:8080`); `./gradlew build` does not run them |
| `./gradlew spotlessApply` | Formats the source |

## Build your own with Nibfin

Write a Proposal for what you want, and Nibfin plans the Issues, builds each one, verifies the result after every merge and opens a fix when a check fails. It runs on your own Claude subscription, and you can drive it from a chat through the [Nibfin MCP](https://nibfin.com/mcp/).

[Get started](https://nibfin.com/quick-start/) · [See what else it builds](https://nibfin.com/extended-uses/) · [Install from GitHub Marketplace](https://github.com/marketplace/nibfin)
