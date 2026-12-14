# Etapa 1: compilar con Maven y Java 25
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
RUN mvn -B -q package -DskipTests

# Etapa 2: solo lo necesario para ejecutar
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /app/target/proyectoTSPW-*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
