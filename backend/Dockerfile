# syntax=docker/dockerfile:1

# ---- Build ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN --mount=type=cache,target=/root/.m2 mvn -B -q dependency:go-offline
COPY src ./src
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -DskipTests package

# ---- Runtime ----
FROM eclipse-temurin:21-jre-jammy
# Python static analysers (Ruff, Bandit) run as separate processes on temporary copies of
# submitted code. They analyse code; they never execute it.
RUN apt-get update \
    && apt-get install -y --no-install-recommends python3 python3-venv wget \
    && python3 -m venv /opt/analysers \
    && /opt/analysers/bin/pip install --no-cache-dir ruff==0.14.* bandit==1.8.* \
    && apt-get purge -y --auto-remove \
    && rm -rf /var/lib/apt/lists/*
ENV PATH="/opt/analysers/bin:${PATH}"

RUN useradd --system --uid 10001 --home /app codepilot
WORKDIR /app
COPY --from=build /app/target/codepilot-backend-*.jar app.jar
USER codepilot
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]
