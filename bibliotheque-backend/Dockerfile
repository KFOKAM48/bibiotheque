# ============ ÉTAGE 1 : l'usine (on compile le projet) ============
# Image Maven avec un JDK 11.
# Pourquoi 11 ? Le projet (Spring Boot 2.4.5 + Lombok) ne compile pas sur JDK 17+,
# et on ne veut pas toucher au pom.xml. JDK 11 = compatible, sans modifier le code.
FROM maven:3.8-eclipse-temurin-11 AS build
WORKDIR /app
 
# On copie d'abord la liste des ingrédients (pom.xml) seule,
# pour que Maven puisse télécharger les dépendances une seule fois.
COPY pom.xml .
RUN mvn dependency:go-offline
 
# Puis le code source, et on fabrique le .jar (sans lancer les tests).
COPY src ./src
RUN mvn clean package -DskipTests
 
# ============ ÉTAGE 2 : le carton léger (on exécute le .jar) ============
# Image Java 11 minimale : juste de quoi FAIRE TOURNER un programme, pas de le compiler.
FROM eclipse-temurin:11-jre
WORKDIR /app
 
# On prend le .jar fabriqué à l'étage 1 (c'est tout ce qu'on garde).
COPY --from=build /app/target/bibliotheque-0.0.1-SNAPSHOT.jar app.jar
 
# On annonce que le mini-ordinateur écoute sur la porte 8080.
EXPOSE 8080
 
# La commande de démarrage : « lance le programme app.jar »
ENTRYPOINT ["java", "-jar", "app.jar"]