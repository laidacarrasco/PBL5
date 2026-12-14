# Imagen de la API de centro. Se construye desde la raíz del repositorio
# (contexto ".") porque necesita la carpeta compartida contracts/.

# --- Etapa 1: compilar ---
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /workspace
COPY contracts ./contracts
COPY services/center-api/pom.xml ./services/center-api/pom.xml
RUN mvn -q -f services/center-api/pom.xml dependency:go-offline
COPY services/center-api/src ./services/center-api/src
RUN mvn -q -f services/center-api/pom.xml package -DskipTests

# --- Etapa 2: ejecutar (solo el JRE y el jar) ---
FROM eclipse-temurin:17-jre
WORKDIR /app
RUN useradd --system --uid 1001 hemonet
COPY --from=build /workspace/services/center-api/target/center-api-*.jar app.jar
USER hemonet
EXPOSE 8081 8082
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
