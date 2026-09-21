# ---------------------------------------------------------------------------
# Bibliothèque — frontend Angular 14 (interface, port 80 -> 4200 sur l'hôte)
#
# Le projet est en Angular 14, dont la version de Node officiellement
# supportée est 16. On construit donc avec node:16 (npm 8) pour rester dans
# le support officiel au lieu de tenter un build avec Node 22.
# ---------------------------------------------------------------------------

# ---- Étape 1 : compilation -----------------------------------------------
FROM node:16-alpine AS build
WORKDIR /app
COPY package*.json ./
# Pas de package-lock.json dans le dépôt : npm ci échouerait, on utilise npm install.
RUN npm install
COPY . .
RUN npm run build -- --configuration production

# ---- Étape 2 : serveur statique ------------------------------------------
FROM nginx:1.25-alpine
# Config nginx personnalisée : fallback SPA (évite le 404 au rafraîchissement
# d'une route comme /books) et cache des assets versionnés.
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/bibliotheque-frontend /usr/share/nginx/html
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
