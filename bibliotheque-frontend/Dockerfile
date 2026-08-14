# syntax=docker/dockerfile:1

##############################################################################
# Etape 1 — compilation Angular
##############################################################################
FROM node:24-alpine AS build

WORKDIR /build

# npm ci installe exactement ce que decrit package-lock.json : c'est ce qui
# garantit que le build de demain donnera le meme resultat que celui d'hier.
COPY package.json package-lock.json ./
RUN npm ci

COPY . .
RUN npm run build -- --configuration production

##############################################################################
# Etape 2 — service des fichiers statiques
#
# Une application Angular compilee est un tas de fichiers statiques : aucune
# raison d'embarquer Node en production.
##############################################################################
FROM nginx:stable-alpine AS runtime

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/bibliotheque-frontend/browser /usr/share/nginx/html

EXPOSE 80

# 127.0.0.1 et non localhost : dans le conteneur, localhost resout d'abord en
# ::1, or nginx n'ecoute qu'en IPv4 — le healthcheck echouerait sur un
# "connection refused" trompeur.
HEALTHCHECK --interval=10s --timeout=3s --retries=5 \
  CMD wget -q --spider http://127.0.0.1/ || exit 1
