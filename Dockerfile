# syntax=docker/dockerfile:1

# ---------- Build único, compartilhado pelas duas imagens ----------
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY portal-simulado/pom.xml portal-simulado/
COPY robo-triagem/pom.xml robo-triagem/
COPY portal-simulado/src portal-simulado/src
COPY robo-triagem/src robo-triagem/src
# O cache mount guarda as dependências entre builds sem aumentar a imagem
RUN --mount=type=cache,target=/root/.m2 mvn -B -q -T 2 package -DskipTests

# ---------- Portal simulado ----------
FROM eclipse-temurin:17-jre-alpine AS portal
RUN adduser -D -u 1000 app
USER app
WORKDIR /app
COPY --from=build /build/portal-simulado/target/portal-simulado.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar"]

# ---------- Robô ----------
# Debian: o Chromium e o chromedriver vêm do mesmo repositório, sempre em versões compatíveis
FROM debian:trixie-slim AS robo
RUN apt-get update \
    && apt-get install -y --no-install-recommends chromium chromium-driver fonts-liberation ca-certificates tzdata \
    && rm -rf /var/lib/apt/lists/* \
    && useradd --create-home --uid 1000 app \
    && mkdir -p /app/saida && chown -R app:app /app
ENV JAVA_HOME=/opt/java/openjdk
ENV PATH="${JAVA_HOME}/bin:${PATH}"
COPY --from=eclipse-temurin:17-jre $JAVA_HOME $JAVA_HOME
# LANG em UTF-8 mantém os acentos corretos no log do console
ENV LANG=C.UTF-8 \
    CHROME_BIN=/usr/bin/chromium \
    CHROMEDRIVER_BIN=/usr/bin/chromedriver \
    CHROME_ARGS=--no-sandbox,--disable-dev-shm-usage,--disable-gpu
USER app
WORKDIR /app
COPY --from=build /build/robo-triagem/target/robo-triagem.jar app.jar
ENTRYPOINT ["java", "-jar", "app.jar"]
