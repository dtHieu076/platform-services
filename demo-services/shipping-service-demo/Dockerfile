# ---------- Stage 1: build ----------
FROM maven:3.9-eclipse-temurin-21 AS builder
WORKDIR /build

ARG SERVICE_DIR
RUN test -n "$SERVICE_DIR" || (echo "SERVICE_DIR is required" && exit 1)

COPY infra/maven-settings.xml /root/.m2/settings.xml
COPY ${SERVICE_DIR}/pom.xml .
COPY ${SERVICE_DIR}/src ./src

RUN mvn -B clean package -DskipTests

# ---------- Stage 2: runtime ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S app && adduser -S app -G app
COPY --from=builder /build/target/*.jar app.jar
RUN chown -R app:app /app
USER app

ENTRYPOINT ["java","-XX:+UseContainerSupport","-jar","/app/app.jar"]