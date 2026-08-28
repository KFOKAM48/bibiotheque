FROM node:16-alpine AS build
WORKDIR /app

# Les manifestes d'abord : cette couche n'est réinstallée que si les
# dépendances changent, pas à chaque modification d'un composant.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
# Le code appelle http://localhost:8080 : ce code s'exécute dans le NAVIGATEUR,
# pas dans le conteneur. "localhost" y désigne la machine de l'utilisateur, où
# le backend est bien publié sur 8080. Rien à réécrire ici.
RUN npm run build

# On ne sert pas l'application avec "ng serve" : c'est un serveur de
# développement. En image finale, nginx sert les fichiers statiques compilés.
FROM nginx:alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/bibliotheque-frontend /usr/share/nginx/html
EXPOSE 4200
CMD ["nginx", "-g", "daemon off;"]
