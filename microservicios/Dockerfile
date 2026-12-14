# Una sola imagen de compilación compartida; SERVICIO indica qué módulo se empaqueta.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
COPY . .
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:25-jre
ARG SERVICIO
WORKDIR /app
COPY --from=build /app/${SERVICIO}/target/app.jar app.jar
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=60", "-jar", "app.jar"]
