# OrdlyBot

OrdlyBot is a Telegram bot for practicing Swedish vocabulary from Google Sheets.

It imports spreadsheet rows into SQLite, keeps a RAM cache for fast practice selection, and lets Telegram users practice words by category and mode.

## What It Does

- Imports words from Google Sheets through a service account.
- Stores words, users, and practice stats in SQLite.
- Runs as a Telegram long polling bot.
- Supports category-based practice.
- Supports `NEWEST` and `REVIEW` practice modes.
- Periodically syncs the spreadsheet on a cron schedule.

## Tech Stack

- Kotlin
- Spring Boot
- Java 17
- SQLite
- Telegram Bots Java library
- Google Sheets API
- Gradle

## Local Commands

Run tests:

```bash
./gradlew test
```

Build the runnable jar:

```bash
./gradlew clean bootJar
```

Run a local smoke check with mock words:

```bash
./gradlew bootRun --args='--spring.profiles.active=dev'
```

The dev profile disables Telegram polling and uses mock words by default.

Practice strategy tests also use the real spreadsheet snapshot in `src/test/resources/words.csv`.

## Docs

- EC2 deploy: [deploy/ec2/README.md](deploy/ec2/README.md)
- SQLite queries: [data/README.md](data/README.md)
