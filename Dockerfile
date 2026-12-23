# syntax=docker/dockerfile:1

# ---- Build Stage ----
FROM gradle:9.9.1-jdk21-alpine AS build

# Install Python and PyYAML, and ensure `python` resolves to python3
RUN apk add --no-cache python3 py3-yaml \
    && ln -sf /usr/bin/python3 /usr/local/bin/python

WORKDIR /app

# Copy only build files first for layer caching
COPY build.gradle.kts settings.gradle.kts gradlew ./
COPY gradle gradle

# Make gradlew executable
RUN chmod +x ./gradlew

# Download dependencies into a BuildKit cache mount
RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon --build-cache dependencies || true

# Copy the generator script directory and source code
COPY scripts scripts
COPY src src

# Copy staged localization YAML as late as possible
COPY .k8s-i18n/de_DE.yml /localization/de_DE.yml

ARG APP_VERSION=0.0.0-dev
ARG GIT_SHA=unknown
ENV LOCALIZATION_YAML_PATH=/localization/de_DE.yml

RUN --mount=type=cache,target=/root/.gradle \
    ./gradlew --no-daemon --build-cache shadowJar \
    -PappVersion="${APP_VERSION}" \
    -PgitSha="${GIT_SHA}" \
    -PlocalizationYamlPath="${LOCALIZATION_YAML_PATH}"

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/build/libs/*.jar faibot.jar
ENTRYPOINT ["java", "-jar", "faibot.jar"]