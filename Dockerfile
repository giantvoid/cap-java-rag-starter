# syntax=docker/dockerfile:1

FROM node:22.14.0-bookworm-slim AS node

FROM maven:3.9.16-eclipse-temurin-21 AS build
COPY --from=node /usr/local /usr/local
WORKDIR /workspace
COPY . .
RUN ./mvnw -B -DskipTests package

FROM eclipse-temurin:21-jre-noble
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /workspace/srv/target/cap-java-rag-starter-exec.jar /app/app.jar
EXPOSE 8080
HEALTHCHECK --interval=10s --timeout=5s --start-period=40s --retries=12 \
  CMD curl -fsS http://127.0.0.1:8080/index.html >/dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
