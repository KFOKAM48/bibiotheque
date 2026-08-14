# syntax=docker/dockerfile:1

##############################################################################
# Etape 1 — compilation
#
# Le JDK est choisi ici, dans l'image, et non sur le poste de l'etudiant :
# c'est ce qui rend le build reproductible d'une machine a l'autre.
##############################################################################
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /build

# Les dependances changent moins souvent que le code source : on les resout
# dans une couche separee pour que Docker la garde en cache.
COPY pom.xml ./
RUN mvn -B dependency:go-offline

COPY src ./src
RUN mvn -B clean package -DskipTests

##############################################################################
# Etape 2 — execution
#
# On ne garde qu'un JRE et le jar : l'image finale ne contient ni Maven,
# ni les sources, ni le cache de dependances.
##############################################################################
FROM eclipse-temurin:21-jre-alpine AS runtime

WORKDIR /app

# curl sert au healthcheck declare dans docker-compose.yml.
RUN apk add --no-cache curl \
 && addgroup -S spring \
 && adduser -S spring -G spring

COPY --from=build /build/target/*.jar app.jar

USER spring

EXPOSE 8080

# Aucun identifiant n'est ecrit ici : l'URL de la base, l'utilisateur, le mot
# de passe et la cle JWT arrivent par variables d'environnement
# (SPRING_DATASOURCE_URL, SPRING_DATASOURCE_USERNAME, ...).
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
