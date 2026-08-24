# Spring Boot 2.7.18 embarque Lombok 1.18.30, qui sait lire l'AST du JDK 17.
# (Boot 2.4.5 imposait Lombok 1.18.20, bloqué au JDK 16.)

FROM eclipse-temurin:17-jdk-jammy AS build
WORKDIR /app
COPY . .
RUN chmod +x mvnw && ./mvnw -B clean package -DskipTests

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
