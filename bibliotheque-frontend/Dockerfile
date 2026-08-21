# ---------- Étape 1 : construction de l'interface ----------
FROM node:20-alpine AS build
WORKDIR /app

# Copie des dépendances pour profiter du cache npm
COPY package.json package-lock.json ./
RUN npm ci

# Copie du code source puis compilation (version production)
COPY . .
RUN npm run build

# ---------- Étape 2 : exécution (serveur web statique) ----------
FROM nginx:alpine
COPY --from=build /app/dist/bibliotheque-frontend /usr/share/nginx/html
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 4200

CMD ["nginx", "-g", "daemon off;"]
