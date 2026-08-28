# nginx déjà présent sur la machine, épinglé par digest :
# aucun appel réseau vers Docker Hub au build.
# Le dist Angular est construit sur l'hôte (npm run build) et copié ici.
FROM nginx@sha256:5616878291a2eed594aee8db4dade5878cf7edcb475e59193904b198d9b830de
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY dist/bibliotheque-frontend /usr/share/nginx/html
EXPOSE 80
