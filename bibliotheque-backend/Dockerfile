# Image déjà présente sur la machine, épinglée par digest :
# aucun appel réseau vers Docker Hub au build.
# Le jar est construit sur l'hôte (./mvnw package) et copié ici.
FROM maven@sha256:973648c5916264880f9111fe33be6bb88469d87e300dda025aed3491b6d08ef9
WORKDIR /app
COPY target/bibliotheque-0.0.1-SNAPSHOT.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
