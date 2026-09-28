FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY api-service/pom.xml api-service/pom.xml
COPY analytics-worker/pom.xml analytics-worker/pom.xml
RUN mvn -q -pl analytics-worker -am dependency:go-offline
COPY analytics-worker/src analytics-worker/src
RUN mvn -q -pl analytics-worker -am package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
COPY --from=build /workspace/analytics-worker/target/analytics-worker-1.0.0.jar app.jar
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]
