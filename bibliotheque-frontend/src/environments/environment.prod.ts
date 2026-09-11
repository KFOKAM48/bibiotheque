// Environnement de production (image Docker servie par nginx).
//
// L'URL est *relative* : le code s'execute dans le navigateur, ou "localhost"
// designe la machine de l'utilisateur et non le reseau Docker. On envoie donc
// les appels sur la meme origine que la page, et nginx les relaie vers le
// service `backend` (voir bibliotheque-frontend/nginx.conf).
export const environment = {
  production: true,
  apiUrl: '/api'
};
