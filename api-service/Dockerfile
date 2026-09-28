FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
COPY api-service/pom.xml api-service/pom.xml
COPY analytics-worker/pom.xml analytics-worker/pom.xml
COPY analytics-worker/src analytics-worker/src
RUN mvn -q -pl api-service -am dependency:go-offline
COPY api-service/src api-service/src
RUN mvn -q -pl api-service -am package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
COPY --from=build /workspace/api-service/target/api-service-1.0.0.jar app.jar
ENTRYPOINT ["java","-XX:MaxRAMPercentage=75","-jar","/app/app.jar"]
