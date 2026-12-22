# spring-boot-realworld-example-app

> **Nibfin experiments.** This repository is one of a series that tests how far [Nibfin](https://taco3064.github.io/gh-nibfin/) can go beyond everyday feature work. Each one starts from a Proposal with numbered rules. Nibfin splits it into Issues, its station writes and checks the work, and a workflow verifies the result after every merge.
>
> | Experiment | What Nibfin makes | Status |
> | --- | --- | --- |
> | [nibfin-intro-video](https://github.com/taco3064/nibfin-intro-video) | A narrated introduction film, as code | Done · [watch it](https://taco3064.github.io/nibfin-intro-video/) |
> | [nibfin-3d-character](https://github.com/taco3064/nibfin-3d-character) | A rigged 3D character, as code | In progress |
> | [react-tetris](https://github.com/taco3064/react-tetris) | An old React 15 game, upgraded to React 19 | Upgrade done · [play it](https://taco3064.github.io/react-tetris/?lan=en) |
> | [spring-boot-realworld-example-app](https://github.com/taco3064/spring-boot-realworld-example-app) | A Spring Boot 2.6 backend, upgraded to Spring Boot 4 | In progress |
>
> **Try Nibfin:** [Quick start](https://taco3064.github.io/gh-nibfin/quick-start/) · [How it works](https://taco3064.github.io/gh-nibfin/how-it-works/) · [Beyond software](https://taco3064.github.io/gh-nibfin/extended-uses/) · [Live results](https://taco3064.github.io/gh-nibfin/live/) · [GitHub Marketplace](https://github.com/marketplace/nibfin) · [Claude plugin](https://claude.ai/customize/plugins/id/9d673008-814c-47be-8563-b7cfa7d05827%40anthropic-plugin-directory?via=directory)

A blogging backend written for Spring Boot 2.6, being upgraded by Nibfin to Spring Boot 4 without its clients noticing.

**This is a fork, with thanks to [gothinkster](https://github.com/gothinkster) and the project's contributors.** The application and its design are the original authors' work, from [gothinkster/spring-boot-realworld-example-app](https://github.com/gothinkster/spring-boot-realworld-example-app), licensed under MIT. Please give that repository your star. The original documentation is kept in this fork: [ORIGINAL-README.md](ORIGINAL-README.md).

**Why this project.** Its last change was in 2022, and two major releases of Spring Boot have come out since. The upgrade touches the `javax` packages, the Spring Security configuration, GraphQL, the database access and the date library at once. On a backend, a mistake rarely shows on a screen: a wrong status code or a changed date format breaks someone else's front end in silence. Can Nibfin upgrade every dependency and move the code to the style the new versions recommend, while every client keeps working?

## How Nibfin builds this

| Step | In this repo |
| --- | --- |
| Proposal | What the API does and the upgrade rules, with numbered rules: what a client sees, how current the dependencies must be, and the order of an upgrade |
| Issues | [One request](https://github.com/taco3064/spring-boot-realworld-example-app/issues) becomes the Issues. `Blocked by` decides the order |
| Build | Nibfin's station writes the code for each Issue, checks the result against the rules and merges it |
| Verify | After each merge, the `Test` workflow builds the project and runs its tests, and the `E2E` workflow starts the packaged application and calls it over HTTP |

## Where it starts

| Part | Before the upgrade |
| --- | --- |
| Framework | Spring Boot 2.6, Spring Security with `WebSecurityConfigurerAdapter` |
| GraphQL | Netflix DGS 4 |
| Database access | MyBatis with XML mappers, Flyway, SQLite |
| Dates | Joda-Time |
| Build | Gradle 7.4, compiled for Java 11 |
| Tests | 68 unit and integration tests, none over real HTTP |

## Use it as a reference

| To see | Look at |
| --- | --- |
| How the checks and the verification after each merge are set up | [`.nibfin/settings.json`](.nibfin/settings.json) and [`.github/workflows/`](.github/workflows/) |
| How a project gives Nibfin a JDK | [`.nibfin/Containerfile`](.nibfin/Containerfile) |
| How the request is split and ordered | [Issues](https://github.com/taco3064/spring-boot-realworld-example-app/issues?q=is%3Aissue) |

## Scripts

The build needs Java 17 or later.

| Script | Does |
| --- | --- |
| `./gradlew bootRun` | Runs the application at http://localhost:8080 |
| `./gradlew build` | Checks the format, runs the tests and packages the application |
| `./gradlew apiTest` | Runs the HTTP tests against an application already running at `API_BASE_URL` (for example `http://localhost:8080`); `./gradlew build` does not run them |
| `./gradlew spotlessApply` | Formats the source |

## Build your own with Nibfin

Write a Proposal for what you want, and Nibfin plans the Issues, builds each one, verifies the result after every merge and opens a fix when a check fails. It runs on your own Claude subscription, and you can drive it from a chat through the [Nibfin MCP](https://taco3064.github.io/gh-nibfin/mcp/).

[Get started](https://taco3064.github.io/gh-nibfin/quick-start/) · [See what else it builds](https://taco3064.github.io/gh-nibfin/extended-uses/) · [Install from GitHub Marketplace](https://github.com/marketplace/nibfin)
