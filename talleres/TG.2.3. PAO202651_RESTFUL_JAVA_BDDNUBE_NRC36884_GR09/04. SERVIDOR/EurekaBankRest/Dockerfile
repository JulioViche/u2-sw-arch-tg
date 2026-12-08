FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml ./
COPY src ./src
RUN mvn --batch-mode --no-transfer-progress -DskipTests package

FROM payara/server-full:6.2025.11-jdk21
COPY --chown=payara:payara --from=build /workspace/target/EurekaBankRest.war /opt/payara/deployments/EurekaBankRest.war
EXPOSE 8080
