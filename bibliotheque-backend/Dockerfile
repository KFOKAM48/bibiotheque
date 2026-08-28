# ---------------------------------------------------------------------------
# Bibliothèque — backend Spring Boot (API REST, port 8080)
#
# Stratégie : le projet ciblait Java 1.8 (pom.xml) avec Spring Boot 2.4.5 et
# Lombok 1.18.16, qui ne compile PAS sur un JDK 17+. On a modernisé : Lombok
# est monté à 1.18.30 (compatible JDK 17/21), donc l'image se construit avec
# un JDK 17 — la version minimale demandée en séance. L'application.properties
# n'est pas modifié : la connexion à la base (PostgreSQL) est surchargée par
# variables d'environnement au niveau du docker-compose.yml.
# ---------------------------------------------------------------------------

# ---- Étape 1 : compilation -----------------------------------------------
FROM maven:3.8.6-eclipse-temurin-17 AS build
WORKDIR /app
COPY . .
# -DskipTests : le test @SpringBootTest a besoin d'une base PostgreSQL au
# lancement, ce qui n'existe pas encore pendant la construction de l'image.
RUN mvn -q -DskipTests clean package

# ---- Étape 2 : exécution --------------------------------------------------
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /app/target/bibliotheque-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
