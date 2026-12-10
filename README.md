# FaiBot

FaiBot is a Java Discord bot for community management and integrations. It includes Discord slash commands, Twitch and YouTube notifications, server statistics, message logging, and a Hall of Fame feature.

## Requirements

- Java 21
- MariaDB
- Python 3 with PyYAML (only needed while building localization classes)
- Discord bot token and API credentials

## Configuration

Copy `.env.example` to `.env` and provide the required values:

```dotenv
TOKEN="Discord bot token"
CONFIG_PATH="/path/to/config"
LOCALIZATION_PATH="/path/to/localization"
CLIENT_ID="Twitch client ID"
CLIENT_SECRET="Twitch client secret"
YOUTUBE_KEY="YouTube API key"
DB_URL="jdbc:mysql://host:3306/database"
DB_USER="database user"
DB_PASSWORD="database password"
```

`CONFIG_PATH` must contain `config.yml` (or `config.local.yml`). `LOCALIZATION_PATH` must contain the locale YAML files, such as `de_DE.yml`.

The Gradle build also expects `k8s-deployments/apps/faibot/i18n/de_DE.yml` beside the repository directory. This file is used to generate localization classes.

## Run locally

On Windows:

```powershell
.\gradlew.bat shadowJar
java -jar build\libs\FaiBot.jar
```

On Linux or macOS:

```sh
./gradlew shadowJar
java -jar build/libs/FaiBot.jar
```

The application exposes a health check at `http://localhost:8090/health`.

## Docker

The Docker build copies a `k8s-deployments` directory and builds the runnable JAR:

```sh
docker build -t faibot .
docker run --env-file .env -p 8090:8090 faibot
```
