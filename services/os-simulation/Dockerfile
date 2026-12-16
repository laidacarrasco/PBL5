# Simulación de SO conectada a la web. Contexto: services/os-simulation
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q package -DskipTests

FROM eclipse-temurin:25-jre
WORKDIR /app
RUN useradd --system --uid 1001 hemonet
COPY --from=build /workspace/target/os-simulation.jar app.jar
USER hemonet
EXPOSE 8090
ENTRYPOINT ["java", "-Dstdout.encoding=UTF-8", "-jar", "/app/app.jar"]
