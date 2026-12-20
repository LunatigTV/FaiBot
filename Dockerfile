# ---- Build Stage ----
FROM gradle:9.9.1-jdk21-alpine AS build

# Install Python and PyYAML (and symlink python3 -> python if your Gradle Exec calls "python")
RUN apk add --no-cache python3 py3-yaml \
    && ln -sf /usr/bin/python3 /usr/local/bin/python

WORKDIR /app

# Copy only build files first for caching
COPY build.gradle.kts settings.gradle.kts gradlew ./
COPY gradle gradle

# Make gradlew executable
RUN chmod +x ./gradlew

# Download dependencies only
RUN ./gradlew --no-daemon dependencies || true

# Copy the generator script directory
COPY scripts scripts

# Copy source code
COPY src src

# Copy only the localization YAML needed at build time (no full k8s repo / no secrets)
COPY .k8s-i18n/de_DE.yml /localization/de_DE.yml

ARG APP_VERSION=0.0.0-dev
ARG GIT_SHA=unknown
ENV LOCALIZATION_YAML_PATH=/localization/de_DE.yml

RUN ./gradlew --no-daemon shadowJar \
    -PappVersion="${APP_VERSION}" \
    -PgitSha="${GIT_SHA}"

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /app/build/libs/*.jar faibot.jar
ENTRYPOINT ["java", "-jar", "faibot.jar"]
