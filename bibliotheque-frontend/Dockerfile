# --- Étape 1 : build ---
FROM node:20-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm install

COPY . .
RUN npm run build

# --- Étape 2 : exécution ---
# Angular produit des fichiers statiques : pas besoin de Node pour
# les servir, un simple serveur web suffit.
FROM nginx:alpine
COPY --from=build /app/dist/bibliotheque-frontend /usr/share/nginx/html

# nginx écoute sur le port 80 à l'intérieur du conteneur ;
# c'est docker-compose.yml qui le republie sur le port 4200 de l'hôte.
EXPOSE 80
