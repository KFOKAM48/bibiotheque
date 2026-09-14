# Guide de soumission — module Réservation (et exercices suivants)

Guide pratique, réutilisable, pour soumettre un exercice KFOKAM48 sous
forme de Pull Request quand on n'a que l'accès en lecture sur le dépôt
du cours.

## Étape 0 — Prérequis (à faire une seule fois)

1. Avoir un compte GitHub personnel.
2. Vérifier vos permissions sur le dépôt du cours :
   - Si vous ne pouvez pas pousser directement dessus, vous devez passer
     par un **fork** (une copie du dépôt sous votre propre compte).
3. Créer le fork une seule fois (bouton **Fork** en haut à droite de la
   page GitHub du dépôt du cours, ou via l'API `POST
   /repos/<org>/<repo>/forks`). Une fois créé, il reste disponible pour
   tous les exercices suivants — pas besoin de le recréer.

## Étape 1 — Vérifier l'état du dépôt local

```
git status
git branch --show-current
git log --oneline -5
```

Confirmer que vous êtes bien sur (ou partez de) la bonne branche de base.
**Important :** si l'exercice dépend d'un travail précédent qui n'a
jamais été poussé sur `main` (ex. une infra ajoutée en séance précédente
mais pas encore mergée), il faut brancher sur cette branche-là, pas sur
`main` — et le dire explicitement dans la description de la PR plus tard.

## Étape 2 — Créer la branche de l'exercice

Convention de nommage attendue : `feature/<nom-exercice>-<prenom>-<nom>`.

```
git checkout -b feature/<nom-exercice>-<prenom>-<nom>
```

## Étape 3 — Développer, tester, committer

1. Implémenter selon le sujet (architecture, DTO, validation, gestion des
   erreurs — cf. la section « Ce qui est exigé » du sujet).
2. Tester manuellement chaque endpoint via Swagger (`Try it out` →
   `Execute`), en couvrant chaque code retour documenté.
3. Committer avec un message clair, en français, décrivant le « quoi »
   en une ligne :
   ```
   git add <fichiers concernés>
   git commit -m "feat: <résumé court>"
   ```
   Ne commiter que les fichiers propres à l'exercice — pas de fichiers
   IDE (`.idea/`), pas de fichiers de scratch.

## Étape 4 — Pousser vers VOTRE fork (pas vers le dépôt du cours)

```
git remote add myfork https://github.com/<votre-compte>/<repo>.git
git push myfork <branche-de-base-si-necessaire> feature/<nom-exercice>-<prenom>-<nom>
```

GitHub demandera vos identifiants : utilisez un **token d'accès
personnel** (Settings → Developer settings → Personal access tokens),
pas votre mot de passe de compte (GitHub ne l'accepte plus en HTTPS
depuis 2021).

## Étape 5 — Ouvrir la Pull Request

Sur GitHub, dans **votre fork**, `Compare & pull request` (bouton qui
apparaît juste après le push), ou directement :
```
https://github.com/<votre-compte>/<repo>/compare/<branche-de-base>...feature/<nom-exercice>-<prenom>-<nom>
```

**Titre :** court, format `feat: <résumé>`.

**Description — contenu exigé par le sujet, à vérifier avant de publier :**
- [ ] Un tableau ou une liste des endpoints créés, avec leurs codes retour
- [ ] Une phrase par règle de gestion, indiquant **où** elle est
      implémentée (fichier + méthode)
- [ ] Les limites assumées / hors périmètre, si vous en avez décidé
      certaines délibérément
- [ ] La capture Swagger des endpoints (voir étape 6)

## Étape 6 — Ajouter les captures Swagger dans la description

1. Ouvrez la PR dans un onglet dédié (pas un onglet que vous utilisez
   en même temps pour autre chose — un rechargement de page pendant une
   upload en cours efface le brouillon).
2. Cliquez sur **Edit** (icône crayon) en haut de la description.
3. Glissez-déposez vos captures **une par une**, en attendant que chaque
   `![...]` ou `<img ...>` apparaisse avant de déposer la suivante.
4. **Save**.

## Étape 7 — Vous assigner et demander une relecture

1. Dans le panneau latéral droit de la PR : **Assignees** → vous-même.
2. **Reviewers** → cherchez le nom d'utilisateur GitHub de votre pair.
   - Si vous êtes sur votre propre fork, GitHub exige que ce pair soit
     **collaborateur du dépôt** avant de pouvoir être relecteur :
     Settings du repo → Collaborators → Add people → saisir son
     identifiant → il doit **accepter l'invitation** (notification
     GitHub ou email) avant que la demande de relecture aboutisse.
   - Une fois l'invitation acceptée, retournez sur la PR et ajoutez-le
     comme reviewer.

## Étape 8 — Vérification finale avant de considérer la soumission terminée

- [ ] La PR est **ouverte**, cible la bonne branche de base
- [ ] Le titre et la description sont complets (règles de gestion,
      limites, captures)
- [ ] Tous les tests manuels documentés sont passés
- [ ] Vous êtes assigné
- [ ] Un relecteur a accepté l'invitation et a été ajouté comme reviewer
      (ou au minimum invité, si vous soumettez avant qu'il ait répondu)
- [ ] Le lien de la PR est transmis (email, plateforme du cours, etc.)
      si c'est ainsi que la soumission est comptabilisée

## Points de vigilance (déjà rencontrés)

- Un dépôt de cours partagé donne souvent un accès **lecture seule** —
  ne pas essayer de pousser directement dessus, passer par le fork.
- Les identifiants GitHub (token) ne doivent jamais être tapés en clair
  dans un outil d'IA ou collés dans un chat public — utilisez toujours
  votre propre terminal ou le flux d'authentification officiel de
  GitHub.
- Éditer la description de la PR dans un onglet séparé de celui utilisé
  pour autre chose, pour éviter de perdre un brouillon en cours d'upload
  d'image.
