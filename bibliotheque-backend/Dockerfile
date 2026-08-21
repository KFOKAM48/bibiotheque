# --- Étape 1 : build ---
# On compile avec un JDK 11 (compatible avec la version de Lombok
# embarquée par Spring Boot 2.4.5 dans le pom.xml, qu'on n'a pas le
# droit de modifier). Sur un JDK 17+, le build casse avec
# NoSuchFieldError (voir RAPPORT.md, partie 1.3).
FROM maven:3.8.6-eclipse-temurin-11 AS build
WORKDIR /app

# On copie le pom.xml seul d'abord : Docker met cette couche en cache
# et ne retélécharge pas toutes les dépendances Maven à chaque
# modification du code source.
COPY pom.xml .
RUN mvn dependency:go-offline -q

COPY src ./src
RUN mvn clean package -DskipTests -q

# --- Étape 2 : exécution ---
# Image finale légère, sans Maven ni le code source, juste le jar.
FROM eclipse-temurin:11-jre-jammy
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
