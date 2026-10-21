# ============ ÉTAGE 1 : l'usine (on compile le site) ============
FROM node:20 AS build
WORKDIR /app
 
# On installe les dépendances du site.
# ⚠️ npm install et PAS npm ci : le projet n'a pas de package-lock.json
# (npm ci exigerait ce fichier et échouerait).
COPY package.json ./
RUN npm install

# Angular 14 (TypeScript 4.7) est incompatible avec les derniers @types/node :
# on épingle une version de l'époque, SANS toucher package.json (--no-save).
RUN npm install --no-save @types/node@16
 
# On copie le reste du code, puis on fabrique le site dans dist/
COPY . .
RUN npm run build
 
# ============ ÉTAGE 2 : le petit serveur web (nginx) ============
FROM nginx:alpine
 
# On prend les fichiers fabriqués à l'étage 1 et on les pose dans le dossier que nginx sert.
COPY --from=build /app/dist/bibliotheque-frontend /usr/share/nginx/html
 
# Notre configuration nginx (fichier suivant).
COPY nginx.conf /etc/nginx/conf.d/default.conf
 
EXPOSE 80