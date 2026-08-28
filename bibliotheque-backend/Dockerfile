# ---------- Étape 1 : construction de l'API ----------
FROM maven:3.8.7-eclipse-temurin-17 AS build
WORKDIR /app

# Copie du pom.xml pour profiter du cache des dépendances Maven
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copie du code source puis compilation
COPY src ./src
RUN mvn package -DskipTests -B

# ---------- Étape 2 : exécution de l'API ----------
FROM eclipse-temurin:17-jre
WORKDIR /app

COPY --from=build /app/target/bibliotheque-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8081

# Les identifiants de la base passent par des variables d'environnement
# (SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, SPRING_DATASOURCE_PASSWORD),
# définies dans docker-compose.yml et jamais en dur dans ce fichier.
ENTRYPOINT ["java", "-jar", "app.jar"]
