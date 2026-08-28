# 📚 COURS COMPLET : Système de Gestion de Bibliothèque (Bibliothèque)
## Du ZÉRO TOTAL à une application professionnelle Dockerisée

---

# 🎯 TABLE DES MATIÈRES

1. [Prérequis et Installation](#1-prérequis)
2. [Architecture du Projet](#2-architecture)
3. [Création de la Structure du Projet](#3-structure)
4. [PARTIE 1 : Le Backend Spring Boot](#4-backend)
   - [4.1 Création sur Spring Initializr](#4.1-spring-initializr)
   - [4.2 Le fichier pom.xml](#4.2-pom-xml)
   - [4.3 Les Entités (Models)](#4.3-entites)
   - [4.4 Les Repositories (DAO)](#4.4-repositories)
   - [4.5 Les Services (Logique Métier)](#4.5-services)
   - [4.6 Les Contrôleurs (API REST)](#4.7-controleurs)
   - [4.7 La Sécurité JWT](#4.6-jwt)
   - [4.8 La Configuration](#4.8-configuration)
   - [4.9 Les Exceptions](#4.9-exceptions)
   - [4.10 Les Données de Test](#4.10-data-sql)
5. [PARTIE 2 : Le Frontend Angular](#5-frontend)
   - [5.1 Création du projet Angular](#5.1-angular)
   - [5.2 Les Models TypeScript](#5.2-models)
   - [5.3 Les Services Angular](#5.3-services)
   - [5.4 L'Authentification](#5.4-auth)
   - [5.5 Les Composants](#5.5-composants)
   - [5.6 Les Routes](#5.6-routes)
6. [PARTIE 3 : La Dockerisation](#6-docker)
   - [6.1 Dockerfile Backend](#6.1-dockerfile-backend)
   - [6.2 Dockerfile Frontend](#6.2-dockerfile-frontend)
   - [6.3 docker-compose.yml](#6.3-docker-compose)
7. [PARTIE 4 : Lancer le Projet](#7-lancer)
8. [Annexes et Références](#8-annexes)

---

# 1. 🛠️ PRÉREQUIS ET INSTALLATION

Avant de commencer, installe ces outils sur ton ordinateur :

### 1.1 Java (JDK 11)
Pourquoi ? Spring Boot a besoin de Java pour fonctionner.
- Télécharge depuis : https://adoptium.net/temurin/releases/?version=11
- Choisis ton OS (Windows/Mac/Linux) et installe le JDK 11
- Vérifie l'installation : ouvre un terminal et tape `java -version`
- Tu dois voir quelque chose comme : `openjdk version "11.0.x"`

### 1.2 Maven
Pourquoi ? Maven est un "gestionnaire de paquets" Java. Il télécharge toutes les dépendances (bibliothèques) dont ton projet a besoin.
- Télécharge depuis : https://maven.apache.org/download.cgi
- Installe-le et ajoute-le au PATH de ton système
- Vérifie : tape `mvn -version` dans un terminal

### 1.3 Node.js et npm
Pourquoi ? Angular (le frontend) a besoin de Node.js pour compiler le TypeScript en JavaScript.
- Télécharge depuis : https://nodejs.org/ (la version LTS)
- npm est installé automatiquement avec Node.js
- Vérifie : tape `node -v` et `npm -v`

### 1.4 Angular CLI
Pourquoi ? C'est l'outil en ligne de commande pour créer et gérer des projets Angular.
```bash
npm install -g @angular/cli@14
```
- On installe la version 14 spécifiquement car c'est celle utilisée par le projet
- Vérifie : tape `ng version`

### 1.5 Docker Desktop (optionnel mais recommandé)
Pourquoi ? Docker permet de faire tourner le projet (backend + frontend + base de données) dans des "conteneurs" isolés.
- Télécharge depuis : https://www.docker.com/products/docker-desktop
- Vérifie : tape `docker --version` et `docker-compose --version`

### 1.6 IDE (Éditeur de code)
- **IntelliJ IDEA** (recommandé pour Java) : https://www.jetbrains.com/idea/
- **VS Code** (recommandé pour Angular) : https://code.visualstudio.com/

### 1.7 Base de données
- **MySQL** (pour le développement local) : https://dev.mysql.com/downloads/mysql/
- **PostgreSQL** (pour la Dockerisation) : installé automatiquement via Docker

---

# 2. 🏗️ ARCHITECTURE DU PROJET

### 2.1 C'est quoi ce projet ?

C'est un **Système de Gestion de Bibliothèque** qui permet de :
- **Gérer les livres** : ajouter, modifier, supprimer, consulter
- **Gérer les utilisateurs** : admin et adhérents (utilisateurs normaux)
- **Emprunter des livres** : un adhérent peut emprunter un livre disponible
- **Rendre des livres** : un adhérent peut rendre un livre emprunté
- **Réserver des livres** : réserver un livre qui est indisponible
- **Authentification sécurisée** : JWT (JSON Web Token) pour protéger les routes

### 2.2 Le diagramme d'architecture

```
┌─────────────────────────────────────────────────────────┐
│                    UTILISATEUR                          │
│                  (Navigateur Web)                       │
└─────────────────────┬───────────────────────────────────┘
                      │ HTTP/HTTPS
                      ▼
┌─────────────────────────────────────────────────────────┐
│              FRONTEND (Angular)                         │
│              Port : 4200                                │
│                                                         │
│  ┌─────────┐  ┌──────────┐  ┌───────────────────────┐  │
│  │  Login   │  │  Books   │  │  Borrow/Return/Reserv │  │
│  │  Page    │  │  CRUD    │  │  Feature              │  │
│  └────┬────┘  └────┬─────┘  └───────────┬───────────┘  │
│       │             │                    │               │
│       └─────────────┼────────────────────┘               │
│                     ▼                                    │
│           ┌─────────────────┐                           │
│           │ Services HTTP   │                           │
│           │ (AuthInterceptor)│                           │
│           └────────┬────────┘                           │
└────────────────────┼────────────────────────────────────┘
                     │ HTTP + JWT Token
                     ▼
┌─────────────────────────────────────────────────────────┐
│              BACKEND (Spring Boot)                      │
│              Port : 8080                                │
│                                                         │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────┐  │
│  │ Controllers  │──│   Services   │──│ Repositories │  │
│  │ (REST API)   │  │ (Logique)    │  │ (Accès BDD)  │  │
│  └──────────────┘  └──────────────┘  └──────┬───────┘  │
│                                              │          │
│  ┌──────────────┐  ┌──────────────┐          │          │
│  │  Sécurité    │  │  Exceptions  │          │          │
│  │  JWT Filter  │  │  Handler     │          │          │
│  └──────────────┘  └──────────────┘          │          │
└──────────────────────────────────────────────┼──────────┘
                                               │ JDBC
                                               ▼
                                    ┌─────────────────────┐
                                    │   BASE DE DONNÉES   │
                                    │   MySQL / PostgreSQL│
                                    │   Port : 3306/5432  │
                                    └─────────────────────┘
```

### 2.3 Le principe du "Full Stack"

Le projet suit l'architecture **3-tiers** (3 couches) :
1. **Présentation (Frontend)** : Ce que l'utilisateur voit dans son navigateur
2. **Logique Métier (Backend)** : Le cerveau de l'application qui traite les données
3. **Données (Base de données)** : Où tout est stocké (livres, utilisateurs, emprunts...)

---

# 3. 📁 CRÉATION DE LA STRUCTURE DU PROJET

### 3.1 Créer le dossier racine

Ouvre un terminal et exécute :
```bash
mkdir bibliotheque
cd bibliotheque
```

C'est le dossier principal qui contiendra tout le projet.

### 3.2 Structure finale du projet

Voici à quoi ressemble la structure complète :
```
bibliotheque/
├── docker-compose.yml          ← Fichier pour lancer tout en Docker
├── .gitignore                  ← Dires à Git quels ignorer
│
├── bibliotheque-backend/       ← Le backend Spring Boot
│   ├── pom.xml                 ← Liste des dépendances Java
│   ├── Dockerfile              ← Comment Dockeriser le backend
│   ├── mvnw / mvnw.cmd         ← Maven Wrapper (Maven inclus)
│   └── src/main/
│       ├── java/com/ibizabroker/bibliotheque/
│       │   ├── BibliothequeApplication.java  ← Point d'entrée
│       │   ├── entity/           ← Les modèles de données
│       │   ├── dao/              ← Les accès à la base
│       │   ├── service/          ← La logique métier
│       │   ├── controller/       ← Les API REST
│       │   ├── configuration/    ← Sécurité, CORS, Swagger
│       │   ├── util/             ← Utilitaires (JWT)
│       │   └── exceptions/       ← Gestion des erreurs
│       └── resources/
│           ├── application.properties  ← Configuration BDD
│           └── data.sql               ← Données de test
│
└── bibliotheque-frontend/      ← Le frontend Angular
    ├── package.json            ← Liste des dépendances JS
    ├── angular.json            ← Configuration Angular
    ├── Dockerfile              ← Comment Dockeriser le frontend
    ├── nginx.conf              ← Configuration du serveur web
    └── src/app/
        ├── _model/             ← Les modèles TypeScript
        ├── _service/           ← Les services HTTP
        ├── _auth/              ← L'authentification
        ├── login/              ← Page de connexion
        ├── books-list/         ← Liste des livres
        ├── create-book/        ← Formulaire création livre
        ├── update-book/        ← Formulaire modification livre
        ├── book-details/       ← Détails d'un livre
        ├── borrow-book/        ← Emprunter un livre
        ├── return-book/        ← Rendre un livre
        ├── users-list/         ← Liste des utilisateurs
        ├── registration/       ← Inscription
        ├── user-details/       ← Détails d'un utilisateur
        ├── update-user/        ← Modifier un utilisateur
        ├── header/             ← Barre de navigation
        ├── home/               ← Page d'accueil
        ├── forbidden/          ← Page d'erreur 403
        ├── logout/             ← Déconnexion
        ├── app.module.ts       ← Module principal Angular
        ├── app-routing.module.ts  ← Définition des routes
        ├── app.component.ts    ← Composant racine
        └── app.component.html  ← Template racine
```

---

# 4. 🔧 PARTIE 1 : LE BACKEND SPRING BOOT

## 4.1 Création sur Spring Initializr

**Spring Initializr** est un outil web qui génère automatiquement la structure de base d'un projet Spring Boot.

### Étapes :

1. Va sur **https://start.spring.io**
2. Remplis les champs comme suit :

| Champ | Valeur | Explication |
|-------|--------|-------------|
| **Project** | Maven | Le gestionnaire de paquets Java qu'on utilise |
| **Language** | Java | Le langage de programmation |
| **Spring Boot** | 2.4.5 | La version (compatible avec notre code) |
| **Group** | com.ibizabroker | L'identifiant de l'organisation |
| **Artifact** | bibliotheque | Le nom du projet |
| **Name** | bibliotheque | Le nom affiché |
| **Description** | Library Management System | Description du projet |
| **Package name** | com.ibizabroker.bibliotheque | Le nom complet du package |
| **Packaging** | Jar | Le format de livraison |
| **Java** | 8 | La version de Java |

3. Ajoute les **dépendances** (clique "Add Dependencies" et cherche) :

| Dépendance | Pourquoi on l'utilise |
|-----------|----------------------|
| **Spring Web** | Pour créer des API REST (des endpoints HTTP comme GET, POST, PUT, DELETE) |
| **Spring Data JPA** | Pour communiquer avec la base de données facilement (CRUD automatique) |
| **Spring Security** | Pour sécuriser l'application avec authentification et autorisation |
| **Validation** | Pour valider les données entrantes (champs obligatoires, formats...) |
| **H2 Database** | Base de données en mémoire pour les tests rapides (pas besoin d'installer MySQL) |
| **MySQL Driver** | Pour se connecter à MySQL en développement local |
| **Lombok** | Pour écrire moins de code Java (génère automatiquement getters, setters, constructors...) |
| **Spring Boot DevTools** | Pour le hot reload (recompile automatiquement quand tu modifies du code) |

4. Clique **"GENERATE"** → un fichier ZIP est téléchargé
5. Décompresse le ZIP dans le dossier `bibliotheque/`
6. Renomme le dossier décompressé en `bibliotheque-backend`

### Ce qui a été généré automatiquement :

```
bibliotheque-backend/
├── pom.xml
├── mvnw
├── mvnw.cmd
├── .mvn/
└── src/main/
    ├── java/com/ibizabroker/bibliotheque/
    │   └── BibliothequeApplication.java  ← Le point d'entrée
    └── resources/
        └── application.properties         ← La configuration
```

### Explication du fichier `BibliothequeApplication.java` :

```java
package com.ibizabroker.bibliotheque;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class BibliothequeApplication {
    public static void main(String[] args) {
        SpringApplication.run(BibliothequeApplication.class, args);
    }
}
```

- `@SpringBootApplication` : C'est comme un interrupteur principal. Il dit à Spring de :
  - Scanner tous les fichiers du package `com.ibizabroker.bibliotheque`
  - Configurer automatiquement tout (base de données, sécurité, etc.)
  - Démarrer un serveur web intégré (Tomcat) sur le port 8080
- `main()` : C'est la méthode qui lance l'application. C'est le point de départ.

---

## 4.2 Le fichier pom.xml (explication détaillée)

Le fichier `pom.xml` est le "recipe book" de ton projet. Il dit à Maven :
- Quelles bibliothèques (dépendances) télécharger
- Comment compiler le projet
- Quel plugin utiliser pour créer le fichier JAR exécutable

### Les dépendances et leur rôle :

```xml
<!-- SPRING DATA JPA - Accès à la base de données -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-data-jpa</artifactId>
</dependency>
<!-- JPA = Java Persistence API. Fournit JpaRepository qui génère automatiquement
     les requêtes SQL (findAll, findById, save, delete, etc.) -->

<!-- SPRING SECURITY - Sécurité -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-security</artifactId>
</dependency>
<!-- Ajoute : authentification, autorisation, protection CSRF, etc. -->

<!-- SPRING WEB - API REST -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-web</artifactId>
</dependency>
<!-- Fournit : @RestController, @GetMapping, @PostMapping, etc. -->

<!-- SPRING VALIDATION -->
<dependency>
    <groupId>org.springframework.boot</groupId>
    <artifactId>spring-boot-starter-validation</artifactId>
</dependency>
<!-- Fournit : @NotNull, @Valid, @Size, etc. pour valider les données -->

<!-- SWAGGER - Documentation interactive de l'API -->
<dependency>
    <groupId>org.springdoc</groupId>
    <artifactId>springdoc-openapi-ui</artifactId>
    <version>1.6.15</version>
</dependency>
<!-- Génère une page web interactive sur /swagger-ui.html pour tester l'API -->

<!-- H2 - Base de données en mémoire (pour les tests) -->
<dependency>
    <groupId>com.h2database</groupId>
    <artifactId>h2</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- MYSQL - Conducteur pour MySQL -->
<dependency>
    <groupId>mysql</groupId>
    <artifactId>mysql-connector-java</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- POSTGRESQL - Conducteur pour PostgreSQL (utilisé en Docker) -->
<dependency>
    <groupId>org.postgresql</groupId>
    <artifactId>postgresql</artifactId>
    <scope>runtime</scope>
</dependency>

<!-- LOMBOK - Moins de code Java -->
<dependency>
    <groupId>org.projectlombok</groupId>
    <artifactId>lombok</artifactId>
    <version>1.18.30</version>
    <optional>true</optional>
</dependency>
<!-- @Data génère automatiquement : getters, setters, toString, equals, hashCode -->

<!-- JWT - JSON Web Token pour l'authentification -->
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-api</artifactId>
    <version>0.11.5</version>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-impl</artifactId>
    <version>0.11.5</version>
    <scope>runtime</scope>
</dependency>
<dependency>
    <groupId>io.jsonwebtoken</groupId>
    <artifactId>jjwt-jackson</artifactId>
    <version>0.11.5</version>
    <scope>runtime</scope>
</dependency>
<!-- JWT = jeton d'authentification. Le serveur envoie un token au client après login.
     Le client renvoie ce token à chaque requête pour prouver qu'il est connecté. -->
```

### Le plugin Spring Boot Maven :

```xml
<build>
    <plugins>
        <plugin>
            <groupId>org.springframework.boot</groupId>
            <artifactId>spring-boot-maven-plugin</artifactId>
        </plugin>
    </plugins>
</build>
<!-- Ce plugin permet de créer un fichier .jar exécutable avec :
     mvn clean package
     Le .jar contient TOUT (le code + toutes les dépendances) -->
```

---

## 4.3 Les Entités (Models)

Les entités sont les **objets qui représentent les données** de ta base de données. Chaque classe Java = une table SQL.

### 4.3.1 `Books.java` - Le livre

```java
package com.ibizabroker.bibliotheque.entity;

import lombok.Data;
import javax.persistence.*;

@Data          // Lombok : génère automatiquement getters, setters, toString, etc.
@Entity       // Dit à JPA : "cette classe est une table dans la base de données"
@Table(name = "Books")  // Le nom de la table dans la base = "Books"
public class Books {

    @Id   // Cette variable est la clé primaire (identifiant unique)
    @GeneratedValue(strategy = GenerationType.AUTO)  // L'ID est généré automatiquement
    Integer bookId;        // ID du livre (ex: 1, 2, 3...)

    String bookName;       // Titre du livre (ex: "Le Petit Prince")
    String bookAuthor;     // Auteur (ex: "Antoine de Saint-Exupéry")
    String bookGenre;      // Genre (ex: "Fiction")
    Integer noOfCopies;    // Nombre d'exemplaires disponibles

    // Méthode pour emprunter un livre (décrémente le compteur)
    public void borrowBook() {
        this.noOfCopies--;
    }

    // Méthode pour rendre un livre (incrémente le compteur)
    public void returnBook() {
        this.noOfCopies++;
    }
}
```

**Ce que JPA fait automatiquement :**
- Crée une table SQL `Books` avec les colonnes : `book_id`, `book_name`, `book_author`, `book_genre`, `no_of Copies`
- Gère les opérations CRUD sans écrire de SQL

### 4.3.2 `Users.java` - L'utilisateur

```java
package com.ibizabroker.bibliotheque.entity;

import lombok.Data;
import javax.persistence.*;
import java.util.Set;

@Data
@Entity
public class Users {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private Integer userId;       // ID unique
    private String username;      // Nom d'utilisateur (pour se connecter)
    private String name;          // Nom complet (pour l'affichage)
    private String password;      // Mot de passe (hashé en BCrypt)

    // RELATION MANY-TO-MANY : Un utilisateur peut avoir plusieurs rôles,
    // et un rôle peut appartenir à plusieurs utilisateurs.
    @ManyToMany(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinTable(name = "USER_ROLE",           // Table intermédiaire USER_ROLE
        joinColumns = {
            @JoinColumn(name = "USER_ID")     // Colonne vers Users
        },
        inverseJoinColumns = {
            @JoinColumn(name = "ROLE_ID")     // Colonne vers Role
        }
    )
    private Set<Role> role;  // Ensemble de rôles (Admin, User, etc.)
}
```

**Les annotations JPA expliquées :**
- `@Entity` = Cette classe = une table
- `@Id` = Clé primaire
- `@GeneratedValue` = L'ID est auto-incrémenté
- `@ManyToMany` = Relation plusieurs-à-plusieurs
- `FetchType.EAGER` = Quand on charge un User, on charge aussi ses rôles immédiatement
- `CascadeType.ALL` = Si on supprime un User, on supprime aussi ses rôles associés

### 4.3.3 `Role.java` - Le rôle

```java
package com.ibizabroker.bibliotheque.entity;

import lombok.Data;
import javax.persistence.*;

@Data
@Entity
public class Role {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer roleId;
    private String roleName;  // "Admin" ou "User"
}
```

### 4.3.4 `Borrow.java` - L'emprunt

```java
package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import lombok.Data;
import org.springframework.data.jpa.domain.support.AuditingEntityListener;

import javax.persistence.*;
import java.util.Date;

@Data
@Entity
@EntityListeners(AuditingEntityListener.class)  // Active la gestion des dates automatiques
@Table(name = "Borrow")
public class Borrow {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    Integer borrowId;

    Integer bookId;    // ID du livre emprunté
    Integer userId;    // ID de l'utilisateur qui a emprunté

    @Temporal(TemporalType.TIMESTAMP)  // Type = date + heure
    @JsonSerialize(using = JsonDataSerializer.class)  // Format: "dd-MM-yyyy"
    Date issueDate;     // Date d'emprunt

    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    Date returnDate;    // Date de retour (null si pas encore rendu)

    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    Date dueDate;       // Date limite de retour (emprunt + 7 jours)
}
```

### 4.3.5 `Reservation.java` - La réservation

```java
package com.ibizabroker.bibliotheque.entity;

import com.fasterxml.jackson.databind.annotation.JsonSerialize;
import lombok.Data;
import javax.persistence.*;
import java.util.Date;

/*
 * Règles de gestion :
 * - RG-01 : On ne peut réserver qu'un livre indisponible (0 copies)
 * - RG-02 : Un adhérent ne peut avoir qu'une seule réservation active par livre
 * - RG-03 : Un adhérent ne peut pas dépasser 3 réservations actives
 * - RG-04 : dateExpiration = dateReservation + 7 jours
 */
@Data
@Entity
@Table(name = "Reservation")
public class Reservation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Integer reservationId;

    @ManyToOne(fetch = FetchType.LAZY)  // Plusieurs réservations → un livre
    @JoinColumn(name = "book_id", nullable = false)
    private Books livre;     // Le livre réservé

    @ManyToOne(fetch = FetchType.LAZY)  // Plusieurs réservations → un adhérent
    @JoinColumn(name = "user_id", nullable = false)
    private Users adherent;  // L'adhérent qui réserve

    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    @Column(nullable = false)
    private Date dateReservation;   // Date de la réservation

    @Temporal(TemporalType.TIMESTAMP)
    @JsonSerialize(using = JsonDataSerializer.class)
    @Column(nullable = false)
    private Date dateExpiration;    // Date d'expiration (reservation + 7 jours)

    @Enumerated(EnumType.STRING)  // Stocke le nom du statut en texte ("EN_ATTENTE")
    @Column(nullable = false)
    private StatutReservation statut;  // EN_ATTENTE, DISPONIBLE, ANNULEE, EXPIREE, HONOREE
}
```

**Les annotations de relation :**
- `@ManyToOne` = Plusieurs réservations pointent vers UN livre
- `@JoinColumn` = Nom de la colonne de clé étrangère dans la table Reservation
- `FetchType.LAZY` = Ne charge le livre que quand on en a besoin (optimisation)

### 4.3.6 `StatutReservation.java` - Les statuts possibles

```java
package com.ibizabroker.bibliotheque.entity;

/*
 * EN_ATTENTE : Réservation créée, en attente que le livre soit disponible
 * DISPONIBLE : Le livre est devenu disponible, l'adhérent peut l'emprunter
 * ANNULEE : Réservation annulée (par l'adhérent ou l'admin)
 * EXPIREE : La date d'expiration est dépassée
 * HONOREE : L'adhérent a emprunté le livre
 */
public enum StatutReservation {
    EN_ATTENTE,
    DISPONIBLE,
    ANNULEE,
    EXPIREE,
    HONOREE
}
```

### 4.3.7 `ReservationInputDTO.java` - Ce que le client envoie

```java
package com.ibizabroker.bibliotheque.entity;

import lombok.Data;
import javax.validation.constraints.NotNull;

/*
 * DTO d'entrée : ce que le CLIENT envoie au SERVEUR.
 * Le client n'envoie QUE livreId et adherentId.
 * Tout le reste (dates, statut) est calculé PAR LE SERVEUR.
 */
@Data
public class ReservationInputDTO {

    @NotNull(message = "Le champ 'livreId' est obligatoire")
    private Integer livreId;       // ID du livre à réserver

    @NotNull(message = "Le champ 'adherentId' est obligatoire")
    private Integer adherentId;    // ID de l'adhérent qui réserve
}
```

### 4.3.8 `ReservationOutputDTO.java` - Ce que le serveur renvoie

```java
package com.ibizabroker.bibliotheque.entity;

import lombok.Data;
import java.util.Date;

/*
 * DTO de sortie : ce que le SERVEUR envoie au CLIENT.
 * L'entité Reservation ne sort JAMAIS directement.
 * Le client reçoit uniquement ce DTO.
 */
@Data
public class ReservationOutputDTO {

    private Integer reservationId;
    private Integer livreId;
    private String livreNom;        // Nom du livre (pas juste l'ID)
    private Integer adherentId;
    private String adherentNom;     // Nom de l'adhérent (pas juste l'ID)
    private Date dateReservation;
    private Date dateExpiration;
    private StatutReservation statut;
}
```

### 4.3.9 `JsonDataSerializer.java` - Formatage des dates

```java
package com.ibizabroker.bibliotheque.entity;

import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import org.springframework.stereotype.Component;
import com.fasterxml.jackson.core.JsonGenerator;
import com.fasterxml.jackson.databind.JsonSerializer;
import com.fasterxml.jackson.databind.SerializerProvider;

@Component
public class JsonDataSerializer extends JsonSerializer<Date> {

    @Override
    public void serialize(Date date, JsonGenerator gen, SerializerProvider serializers)
            throws IOException {
        SimpleDateFormat simpleDateFormat = new SimpleDateFormat("dd-MM-yyyy");
        gen.writeString(simpleDateFormat.format(date));
    }
}
// Convertit les dates en format "24-08-2026" au lieu du format brut Java
```

---

## 4.4 Les Repositories (DAO - Data Access Object)

Les repositories sont les **interfaces qui communiquent avec la base de données**. Spring Data JPA génère automatiquement le code SQL pour toi.

### 4.4.1 `BooksRepository.java`

```java
package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Books;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository  // Dit à Spring : "cette interface est un composant d'accès aux données"
public interface BooksRepository extends JpaRepository<Books, Integer> {
    // JpaRepository<Books, Integer> = Books est l'entité, Integer est le type de l'ID
    // Cela donne automatiquement :
    // - findAll() → SELECT * FROM Books
    // - findById(id) → SELECT * FROM Books WHERE book_id = ?
    // - save(book) → INSERT ou UPDATE
    // - delete(book) → DELETE
    // - count() → SELECT COUNT(*)
}
```

### 4.4.2 `UsersRepository.java`

```java
package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.Optional;

@Repository
public interface UsersRepository extends JpaRepository<Users, Integer> {
    // Méthode custom : Spring génère la requête automatiquement
    // SELECT * FROM users WHERE username = ?
    Optional<Users> findByUsername(String username);
}
```

**Comment Spring génère le SQL automatiquement :**
Tu écris `findByUsername(String username)` et Spring comprend que tu veux :
```sql
SELECT * FROM users WHERE username = ?
```

### 4.4.3 `BorrowRepository.java`

```java
package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Borrow;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface BorrowRepository extends JpaRepository<Borrow, Integer> {
    // SELECT * FROM borrow WHERE user_id = ?
    List<Borrow> findByUserId(Integer userId);

    // SELECT * FROM borrow WHERE book_id = ?
    List<Borrow> findByBookId(Integer bookId);
}
```

### 4.4.4 `ReservationRepository.java`

```java
package com.ibizabroker.bibliotheque.dao;

import com.ibizabroker.bibliotheque.entity.Reservation;
import com.ibizabroker.bibliotheque.entity.StatutReservation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;
import java.util.List;
import java.util.Optional;

@Repository
public interface ReservationRepository extends JpaRepository<Reservation, Integer> {

    // Réservations d'un adhérent donné
    List<Reservation> findByAdherentUserId(Integer userId);

    // Réservations d'un livre donné
    List<Reservation> findByLivreBookId(Integer bookId);

    // Réservations par statut
    List<Reservation> findByStatut(StatutReservation statut);

    // Réservations par statut ET par adhérent
    List<Reservation> findByStatutAndAdherentUserId(StatutReservation statut, Integer userId);

    // Vérifie si une réservation active existe (RG-02)
    // Pour un livre donné, un adhérent donné, avec un statut dans la liste
    Optional<Reservation> findByLivreBookIdAndAdherentUserIdAndStatutIn(
            Integer bookId,
            Integer userId,
            List<StatutReservation> statuts
    );

    // Compte les réservations actives d'un adhérent (RG-03)
    long countByAdherentUserIdAndStatutIn(
            Integer userId,
            List<StatutReservation> statuts
    );
}
```

---

## 4.5 Les Services (Logique Métier)

Les services contiennent **TOUTE la logique métier**. Le contrôleur leur délègue tout.

### 4.5.1 `JwtService.java` - Service d'authentification

```java
package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.JwtRequest;
import com.ibizabroker.bibliotheque.entity.JwtResponse;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import java.util.HashSet;
import java.util.Set;

@Service
public class JwtService implements UserDetailsService {

    @Autowired  // Spring injecte automatiquement cette instance
    private JwtUtil jwtUtil;

    @Autowired
    private UsersRepository userDao;

    @Autowired
    private AuthenticationManager authenticationManager;

    // Méthode principale : crée un token JWT après authentification
    public JwtResponse createJwtToken(JwtRequest jwtRequest) throws Exception {
        String username = jwtRequest.getUsername();
        String password = jwtRequest.getPassword();

        // 1. Vérifie que le username/password sont corrects
        authenticate(username, password);

        // 2. Charge les détails de l'utilisateur (rôle, etc.)
        UserDetails userDetails = loadUserByUsername(username);

        // 3. Génère le token JWT
        String newGeneratedToken = jwtUtil.generateToken(userDetails);

        // 4. Récupère l'objet User complet
        Users user = userDao.findByUsername(username).get();

        // 5. Retourne le user + le token
        return new JwtResponse(user, newGeneratedToken);
    }

    @Override
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        Users user = userDao.findByUsername(username).get();

        if (user != null) {
            return new org.springframework.security.core.userdetails.User(
                user.getUsername(),
                user.getPassword(),
                getAuthority(user)  // Les rôles : ROLE_Admin, ROLE_User
            );
        } else {
            throw new UsernameNotFoundException("User not found: " + username);
        }
    }

    // Convertit les rôles de la BDD en autorités Spring Security
    private Set getAuthority(Users user) {
        Set<SimpleGrantedAuthority> authorities = new HashSet<>();
        user.getRole().forEach(role -> {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getRoleName()));
        });
        return authorities;
    }

    // Vérifie les identifiants
    private void authenticate(String userName, String userPassword) throws Exception {
        try {
            authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(userName, userPassword)
            );
        } catch (BadCredentialsException e) {
            throw new Exception("INVALID_CREDENTIALS", e);
        }
    }
}
```

### 4.5.2 `ReservationService.java` - Service des réservations

```java
package com.ibizabroker.bibliotheque.service;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.ReservationRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.*;
import com.ibizabroker.bibliotheque.exceptions.ConflictException;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class ReservationService {

    @Autowired
    private ReservationRepository reservationRepository;
    @Autowired
    private BooksRepository booksRepository;
    @Autowired
    private UsersRepository usersRepository;

    // Statuts considérés comme "actifs"
    private static final List<StatutReservation> STATUTS_ACTIFS = Arrays.asList(
            StatutReservation.EN_ATTENTE,
            StatutReservation.DISPONIBLE
    );

    // Statuts "terminaux" (ne changent plus)
    private static final List<StatutReservation> STATUTS_TERMINAUX = Arrays.asList(
            StatutReservation.ANNULEE,
            StatutReservation.EXPIREE,
            StatutReservation.HONOREE
    );

    /**
     * CRÉER une réservation
     * 
     * Logique :
     * 1. Vérifie que le livre existe (→ 404 si non)
     * 2. Vérifie que l'adhérent existe (→ 404 si non)
     * 3. RG-01 : Vérifie que le livre est INDISPONIBLE (0 copies)
     * 4. RG-02 : Vérifie qu'aucune réservation active n'existe pour ce livre
     * 5. RG-03 : Vérifie que l'adhérent n'a pas 3 réservations actives
     * 6. Calcule la date d'expiration (RG-04 : +7 jours)
     * 7. Sauvegarde et retourne le DTO
     */
    public ReservationOutputDTO create(ReservationInputDTO inputDTO) {
        // 1. Vérifier que le livre existe
        Books livre = booksRepository.findById(inputDTO.getLivreId())
                .orElseThrow(() -> new NotFoundException(
                    "Livre avec l'id " + inputDTO.getLivreId() + " n'existe pas"));

        // 2. Vérifier que l'adhérent existe
        Users adherent = usersRepository.findById(inputDTO.getAdherentId())
                .orElseThrow(() -> new NotFoundException(
                    "Adhérent avec l'id " + inputDTO.getAdherentId() + " n'existe pas"));

        // 3. RG-01 : On ne peut réserver qu'un livre indisponible
        if (livre.getNoOfCopies() > 0) {
            throw new ConflictException(
                "Règle RG-01 : Le livre '" + livre.getBookName() +
                "' est encore disponible (" + livre.getNoOfCopies() + " exemplaire(s)).");
        }

        // 4. RG-02 : Une seule réservation active par livre
        Optional<Reservation> existingReservation = reservationRepository
                .findByLivreBookIdAndAdherentUserIdAndStatutIn(
                    inputDTO.getLivreId(), inputDTO.getAdherentId(), STATUTS_ACTIFS);
        if (existingReservation.isPresent()) {
            throw new ConflictException(
                "Règle RG-02 : Vous avez déjà une réservation active pour ce livre.");
        }

        // 5. RG-03 : Max 3 réservations actives
        long activeReservations = reservationRepository.countByAdherentUserIdAndStatutIn(
                inputDTO.getAdherentId(), STATUTS_ACTIFS);
        if (activeReservations >= 3) {
            throw new ConflictException(
                "Règle RG-03 : Vous avez déjà " + activeReservations +
                " réservation(s) active(s). Maximum : 3.");
        }

        // 6. Créer la réservation
        Reservation reservation = new Reservation();
        reservation.setLivre(livre);
        reservation.setAdherent(adherent);
        reservation.setStatut(StatutReservation.EN_ATTENTE);

        // 7. RG-04 : dateExpiration = dateReservation + 7 jours
        Date now = new Date();
        Calendar calendar = Calendar.getInstance();
        calendar.setTime(now);
        calendar.add(Calendar.DATE, 7);
        reservation.setDateReservation(now);
        reservation.setDateExpiration(calendar.getTime());

        // 8. Sauvegarder et convertir en DTO
        Reservation savedReservation = reservationRepository.save(reservation);
        return convertToOutputDTO(savedReservation);
    }

    // Liste les réservations avec filtres optionnels
    public List<ReservationOutputDTO> list(String statut, Integer adherentId) {
        List<Reservation> reservations;

        if (statut != null && adherentId != null) {
            StatutReservation statutEnum = StatutReservation.valueOf(statut);
            reservations = reservationRepository.findByStatutAndAdherentUserId(statutEnum, adherentId);
        } else if (statut != null) {
            StatutReservation statutEnum = StatutReservation.valueOf(statut);
            reservations = reservationRepository.findByStatut(statutEnum);
        } else if (adherentId != null) {
            reservations = reservationRepository.findByAdherentUserId(adherentId);
        } else {
            reservations = reservationRepository.findAll();
        }

        return reservations.stream()
                .map(this::convertToOutputDTO)
                .collect(Collectors.toList());
    }

    // Consulte une réservation par ID
    public ReservationOutputDTO getById(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                    "Réservation avec l'id " + id + " n'existe pas"));
        return convertToOutputDTO(reservation);
    }

    // Annule une réservation (RG-05, RG-06)
    public ReservationOutputDTO annuler(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                    "Réservation avec l'id " + id + " n'existe pas"));

        // RG-06 : Statut terminal ne change plus
        if (STATUTS_TERMINAUX.contains(reservation.getStatut())) {
            throw new ConflictException(
                "RG-06 : Le statut '" + reservation.getStatut() +
                "' est terminal et ne peut plus changer.");
        }

        // RG-05 : Annulation possible seulement si EN_ATTENTE ou DISPONIBLE
        if (!STATUTS_ACTIFS.contains(reservation.getStatut())) {
            throw new ConflictException(
                "RG-05 : Annulation impossible avec le statut " + reservation.getStatut());
        }

        reservation.setStatut(StatutReservation.ANNULEE);
        Reservation updatedReservation = reservationRepository.save(reservation);
        return convertToOutputDTO(updatedReservation);
    }

    // Supprime définitivement une réservation
    public void delete(Integer id) {
        Reservation reservation = reservationRepository.findById(id)
                .orElseThrow(() -> new NotFoundException(
                    "Réservation avec l'id " + id + " n'existe pas"));
        reservationRepository.delete(reservation);
    }

    // Convertit l'entité en DTO (l'entité ne sort jamais directement)
    private ReservationOutputDTO convertToOutputDTO(Reservation reservation) {
        ReservationOutputDTO dto = new ReservationOutputDTO();
        dto.setReservationId(reservation.getReservationId());
        dto.setDateReservation(reservation.getDateReservation());
        dto.setDateExpiration(reservation.getDateExpiration());
        dto.setStatut(reservation.getStatut());

        if (reservation.getLivre() != null) {
            dto.setLivreId(reservation.getLivre().getBookId());
            dto.setLivreNom(reservation.getLivre().getBookName());
        }
        if (reservation.getAdherent() != null) {
            dto.setAdherentId(reservation.getAdherent().getUserId());
            dto.setAdherentNom(reservation.getAdherent().getName());
        }
        return dto;
    }
}
```

---

## 4.6 Les Contrôleurs (API REST)

Les contrôleurs reçoivent les requêtes HTTP et les envoient aux services.

### 4.6.1 `JwtController.java` - Point d'entrée de l'authentification

```java
package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.JwtRequest;
import com.ibizabroker.bibliotheque.entity.JwtResponse;
import com.ibizabroker.bibliotheque.service.JwtService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController       // C'est un contrôleur REST (retourne du JSON)
@CrossOrigin          // Autorise les appels depuis le frontend (Angular)
public class JwtController {

    @Autowired
    private JwtService jwtService;

    // POST /authenticate
    // Corps de la requête : { "username": "admin", "password": "motdepasse" }
    // Réponse : { "user": {...}, "jwtToken": "eyJhbGciOi..." }
    @PostMapping("/authenticate")
    public JwtResponse createJwtToken(@RequestBody JwtRequest jwtRequest) throws Exception {
        return jwtService.createJwtToken(jwtRequest);
    }
}
```

### 4.6.2 `BooksController.java` - CRUD des livres

```java
package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@CrossOrigin("http://localhost:4200/")  // Autorise Angular (port 4200)
@RestController     // Tous les retours sont du JSON
@RequestMapping("/admin")  // Tous les endpoints commencent par /admin
public class BooksController {

    @Autowired
    private BooksRepository booksRepository;

    // GET /admin/books → Liste tous les livres
    @GetMapping("/books")
    public List<Books> getAllBooks() {
        return booksRepository.findAll();
    }

    // GET /admin/books/1 → Détails d'un livre (Admin seulement)
    @PreAuthorize("hasRole('Admin')")  // Seul un Admin peut accéder
    @GetMapping("/books/{id}")
    public ResponseEntity<Books> getBookById(@PathVariable Integer id) {
        Books book = booksRepository.findById(id)
            .orElseThrow(() -> new NotFoundException(
                "Book with id " + id + " does not exist."));
        return ResponseEntity.ok(book);
    }

    // POST /admin/books → Crée un livre (Admin seulement)
    @PreAuthorize("hasRole('Admin')")
    @PostMapping("/books")
    public Books createBook(@RequestBody Books book) {
        return booksRepository.save(book);
    }

    // PUT /admin/books/1 → Modifie un livre (Admin seulement)
    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/books/{id}")
    public ResponseEntity<Books> updateBook(
            @PathVariable Integer id, @RequestBody Books bookDetails) {
        Books book = booksRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("..."));
        book.setBookName(bookDetails.getBookName());
        book.setBookAuthor(bookDetails.getBookAuthor());
        book.setBookGenre(bookDetails.getBookGenre());
        book.setNoOfCopies(bookDetails.getNoOfCopies());
        Books updatedBook = booksRepository.save(book);
        return ResponseEntity.ok(updatedBook);
    }

    // DELETE /admin/books/1 → Supprime un livre (Admin seulement)
    @PreAuthorize("hasRole('Admin')")
    @DeleteMapping("/books/{id}")
    public ResponseEntity<Map<String, Boolean>> deleteBook(@PathVariable Integer id) {
        Books book = booksRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("..."));
        booksRepository.delete(book);
        Map<String, Boolean> response = new HashMap<>();
        response.put("deleted", Boolean.TRUE);
        return ResponseEntity.ok(response);
    }
}
```

### 4.6.3 `AdminController.java` - Gestion des utilisateurs

```java
package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Users;
import com.ibizabroker.bibliotheque.exceptions.NotFoundException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/admin")
public class AdminController {

    @Autowired
    private UsersRepository usersRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;  // Pour hasher les mots de passe

    // POST /admin/users → Crée un utilisateur
    @PostMapping("/users")
    public Users addUserByAdmin(@RequestBody Users user) {
        String password = user.getPassword();
        String encryptPassword = passwordEncoder.encode(password);  // Hash le mot de passe
        user.setPassword(encryptPassword);
        usersRepository.save(user);
        return user;
    }

    // GET /admin/users → Liste tous les utilisateurs (Admin seulement)
    @GetMapping("/users")
    @PreAuthorize("hasRole('Admin')")
    public List<Users> getAllUsers() {
        return usersRepository.findAll();
    }

    // GET /admin/users/1 → Détails d'un utilisateur (Admin seulement)
    @PreAuthorize("hasRole('Admin')")
    @GetMapping("/users/{id}")
    public ResponseEntity<Users> getUserById(@PathVariable Integer id) {
        Users user = usersRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("..."));
        return ResponseEntity.ok(user);
    }

    // PUT /admin/users/1 → Modifie un utilisateur (Admin seulement)
    @PreAuthorize("hasRole('Admin')")
    @PutMapping("/users/{id}")
    public ResponseEntity<Users> updateUser(
            @PathVariable Integer id, @RequestBody Users userDetails) {
        Users user = usersRepository.findById(id)
            .orElseThrow(() -> new NotFoundException("..."));
        user.setName(userDetails.getName());
        user.setRole(userDetails.getRole());
        user.setUsername(userDetails.getUsername());
        Users updatedUser = usersRepository.save(user);
        return ResponseEntity.ok(updatedUser);
    }
}
```

### 4.6.4 `BorrowController.java` - Emprunts et retours

```java
package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.dao.BooksRepository;
import com.ibizabroker.bibliotheque.dao.BorrowRepository;
import com.ibizabroker.bibliotheque.dao.UsersRepository;
import com.ibizabroker.bibliotheque.entity.Books;
import com.ibizabroker.bibliotheque.entity.Borrow;
import com.ibizabroker.bibliotheque.entity.Users;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

@Repository  // Note : c'est un bug dans le code original, devrait être @RestController
@RestController
@RequestMapping("/borrow")
public class BorrowController {

    @Autowired
    private BorrowRepository borrowRepository;
    @Autowired
    private UsersRepository usersRepository;
    @Autowired
    private BooksRepository booksRepository;

    // POST /borrow → Emprunter un livre
    @PostMapping
    public String borrowBook(@RequestBody Borrow borrow) {
        Users user = usersRepository.findById(borrow.getUserId()).get();
        Books book = booksRepository.findById(borrow.getBookId()).get();

        // Vérifier qu'il reste des exemplaires
        if (book.getNoOfCopies() < 1) {
            return "The book \"" + book.getBookName() + "\" is out of stock!";
        }

        // Décrémenter le nombre de copies
        book.borrowBook();
        booksRepository.save(book);

        // Calculer la date de retour (emprunt + 7 jours)
        Date currentDate = new Date();
        Date overdueDate = new Date();
        Calendar c = Calendar.getInstance();
        c.setTime(overdueDate);
        c.add(Calendar.DATE, 7);
        overdueDate = c.getTime();

        borrow.setIssueDate(currentDate);
        borrow.setDueDate(overdueDate);
        borrowRepository.save(borrow);

        return user.getName() + " has borrowed one copy of \"" + book.getBookName() + "\"!";
    }

    // GET /borrow → Liste tous les emprunts
    @GetMapping
    public List<Borrow> getAllBorrow() {
        return borrowRepository.findAll();
    }

    // PUT /borrow → Rendre un livre
    @PutMapping
    public Borrow returnBook(@RequestBody Borrow borrow) {
        Borrow borrowBook = borrowRepository.findById(borrow.getBorrowId()).get();
        Books book = booksRepository.findById(borrowBook.getBookId()).get();
        book.returnBook();  // Incrémenter le nombre de copies
        booksRepository.save(book);
        Date currentDate = new Date();
        borrowBook.setReturnDate(currentDate);
        return borrowRepository.save(borrowBook);
    }

    // GET /borrow/user/1 → Emprunts d'un utilisateur
    @GetMapping("user/{id}")
    public List<Borrow> booksBorrowedByUser(@PathVariable Integer id) {
        return borrowRepository.findByUserId(id);
    }

    // GET /borrow/book/1 → Historique d'emprunt d'un livre
    @GetMapping("book/{id}")
    public List<Borrow> bookBorrowHistory(@PathVariable Integer id) {
        return borrowRepository.findByBookId(id);
    }
}
```

### 4.6.5 `ReservationController.java` - API des réservations

```java
package com.ibizabroker.bibliotheque.controller;

import com.ibizabroker.bibliotheque.entity.ReservationInputDTO;
import com.ibizabroker.bibliotheque.entity.ReservationOutputDTO;
import com.ibizabroker.bibliotheque.service.ReservationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import javax.validation.Valid;
import java.util.List;

@CrossOrigin("http://localhost:4200/")
@RestController
@RequestMapping("/api/reservations")
@Tag(name = "Réservations", description = "API de gestion des réservations")
public class ReservationController {

    @Autowired
    private ReservationService reservationService;

    // POST /api/reservations → Créer une réservation (201 Created)
    @Operation(summary = "Créer une réservation")
    @PostMapping
    public ResponseEntity<ReservationOutputDTO> create(
            @Valid @RequestBody ReservationInputDTO inputDTO) {
        ReservationOutputDTO created = reservationService.create(inputDTO);
        return new ResponseEntity<>(created, HttpStatus.CREATED);
    }

    // GET /api/reservations → Lister (filtres optionnels)
    @Operation(summary = "Lister les réservations")
    @GetMapping
    public ResponseEntity<List<ReservationOutputDTO>> list(
            @RequestParam(required = false) String statut,
            @RequestParam(required = false) Integer adherentId) {
        List<ReservationOutputDTO> reservations = reservationService.list(statut, adherentId);
        return ResponseEntity.ok(reservations);
    }

    // GET /api/reservations/1 → Consulter une réservation
    @Operation(summary = "Consulter une réservation")
    @GetMapping("/{id}")
    public ResponseEntity<ReservationOutputDTO> getById(@PathVariable Integer id) {
        ReservationOutputDTO reservation = reservationService.getById(id);
        return ResponseEntity.ok(reservation);
    }

    // PATCH /api/reservations/1/annuler → Annuler (200 OK)
    @Operation(summary = "Annuler une réservation")
    @PatchMapping("/{id}/annuler")
    public ResponseEntity<ReservationOutputDTO> annuler(@PathVariable Integer id) {
        ReservationOutputDTO updated = reservationService.annuler(id);
        return ResponseEntity.ok(updated);
    }

    // DELETE /api/reservations/1 → Supprimer (204 No Content)
    @Operation(summary = "Supprimer une réservation")
    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@PathVariable Integer id) {
        reservationService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
```

---

## 4.7 La Sécurité JWT

### 4.7.1 `JwtUtil.java` - Utilitaire JWT

```java
package com.ibizabroker.bibliotheque.util;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.stereotype.Component;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Function;

@Component
public class JwtUtil {

    private static final String SECRET_KEY = "learn_programming_yourself";  // Clé secrète
    private static final int TOKEN_VALIDITY = 3600 * 5;  // 5 heures en secondes

    // Extrait le username du token
    public String getUsernameFromToken(String token) {
        return getClaimFromToken(token, Claims::getSubject);
    }

    // Extrait une information spécifique du token
    public <T> T getClaimFromToken(String token, Function<Claims, T> claimsResolver) {
        final Claims claims = getAllClaimsFromToken(token);
        return claimsResolver.apply(claims);
    }

    // Décode le token avec la clé secrète
    private Claims getAllClaimsFromToken(String token) {
        return Jwts.parser().setSigningKey(SECRET_KEY).parseClaimsJws(token).getBody();
    }

    // Vérifie si le token est valide (pas expiré + bon username)
    public Boolean validateToken(String token, UserDetails userDetails) {
        final String username = getUsernameFromToken(token);
        return (username.equals(userDetails.getUsername()) && !isTokenExpired(token));
    }

    // Vérifie si le token est expiré
    private Boolean isTokenExpired(String token) {
        final Date expiration = getExpirationDateFromToken(token);
        return expiration.before(new Date());
    }

    // Génère un nouveau token
    public String generateToken(UserDetails userDetails) {
        Map<String, Object> claims = new HashMap<>();
        return Jwts.builder()
                .setClaims(claims)
                .setSubject(userDetails.getUsername())       // Le username dans le token
                .setIssuedAt(new Date(System.currentTimeMillis()))  // Date de création
                .setExpiration(new Date(System.currentTimeMillis() + TOKEN_VALIDITY * 1000))
                .signWith(SignatureAlgorithm.HS512, SECRET_KEY)  // Signature sécurisée
                .compact();
    }
}
```

### 4.7.2 `JwtRequestFilter.java` - Filtre de sécurité

```java
package com.ibizabroker.bibliotheque.configuration;

import com.ibizabroker.bibliotheque.service.JwtService;
import com.ibizabroker.bibliotheque.util.JwtUtil;
import io.jsonwebtoken.ExpiredJwtException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import javax.servlet.*;
import javax.servlet.http.*;
import java.io.IOException;

/*
 * Ce filtre s'exécute À CHAQUE requête HTTP.
 * Il vérifie si la requête contient un token JWT valide.
 * Si oui → l'utilisateur est authentifié
 * Si non → la requête est rejetée (sauf les routes publiques)
 */
@Component
public class JwtRequestFilter extends OncePerRequestFilter {

    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private JwtService jwtService;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
            HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {

        // 1. Récupère le token du header "Authorization: Bearer eyJhbGciOi..."
        final String requestTokenHeader = request.getHeader("Authorization");
        String username = null;
        String jwtToken = null;

        if (requestTokenHeader != null && requestTokenHeader.startsWith("Bearer ")) {
            jwtToken = requestTokenHeader.substring(7);  // Enlève "Bearer "
            try {
                username = jwtUtil.getUsernameFromToken(jwtToken);
            } catch (IllegalArgumentException e) {
                System.out.println("Unable to get JWT Token");
            } catch (ExpiredJwtException e) {
                System.out.println("JWT Token has expired");
            }
        }

        // 2. Si on a un username et que l'utilisateur n'est pas encore authentifié
        if (username != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            UserDetails userDetails = jwtService.loadUserByUsername(username);

            // 3. Valide le token
            if (jwtUtil.validateToken(jwtToken, userDetails)) {
                // 4. Authentifie l'utilisateur dans le contexte Spring Security
                UsernamePasswordAuthenticationToken authToken =
                    new UsernamePasswordAuthenticationToken(
                        userDetails, null, userDetails.getAuthorities());
                authToken.setDetails(
                    new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(authToken);
            }
        }
        filterChain.doFilter(request, response);
    }
}
```

### 4.7.3 `JwtAuthenticationEntryPoint.java`

```java
package com.ibizabroker.bibliotheque.configuration;

import org.springframework.security.core.AuthenticationException;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.stereotype.Component;
import javax.servlet.http.*;
import java.io.IOException;

/*
 * Ce composant est appelé quand un utilisateur non authentifié
 * essaie d'accéder à une route protégée.
 * Il renvoie une erreur 401 Unauthorized.
 */
@Component
public class JwtAuthenticationEntryPoint implements AuthenticationEntryPoint {

    @Override
    public void commence(HttpServletRequest request,
            HttpServletResponse response,
            AuthenticationException authException) throws IOException {
        response.sendError(HttpServletResponse.SC_UNAUTHORIZED, "Unauthorized");
    }
}
```

### 4.7.4 `JwtRequest.java` et `JwtResponse.java` - Les DTOs d'authentification

```java
// JwtRequest.java - Ce que le client envoie
public class JwtRequest {
    private String username;
    private String password;
    // Getters et setters
}

// JwtResponse.java - Ce que le serveur renvoie
public class JwtResponse {
    private Users user;       // L'objet utilisateur complet
    private String jwtToken;  // Le token JWT
    // Constructeur et getters/setters
}
```

---

## 4.8 La Configuration

### 4.8.1 `WebSecurityConfiguration.java` - Sécurité Spring

```java
package com.ibizabroker.bibliotheque.configuration;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.builders.AuthenticationManagerBuilder;
import org.springframework.security.config.annotation.method.configuration.EnableGlobalMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configuration.WebSecurityConfigurerAdapter;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration              // C'est une classe de configuration Spring
@EnableWebSecurity          // Active la sécurité web
@EnableGlobalMethodSecurity(prePostEnabled = true)  // Active @PreAuthorize
public class WebSecurityConfiguration extends WebSecurityConfigurerAdapter {

    @Autowired
    private JwtAuthenticationEntryPoint jwtAuthenticationEntryPoint;
    @Autowired
    private JwtRequestFilter jwtRequestFilter;
    @Autowired
    private UserDetailsService jwtService;

    @Bean
    @Override
    public AuthenticationManager authenticationManagerBean() throws Exception {
        return super.authenticationManagerBean();
    }

    @Override
    protected void configure(HttpSecurity httpSecurity) throws Exception {
        httpSecurity.cors();
        httpSecurity.csrf().disable()    // Désactive CSRF (inutile avec JWT)
            .authorizeRequests()
                // Routes publiques (pas besoin de token)
                .antMatchers("/authenticate", "/borrow/**", "/admin/books/",
                    "/api/reservations/**").permitAll()
                // Routes Swagger
                .antMatchers("/swagger-ui/**", "/swagger-ui.html",
                    "/swagger-resources/**", "/v2/api-docs",
                    "/v3/api-docs/**", "/webjars/**").permitAll()
                .antMatchers(HttpHeaders.ALLOW).permitAll()
                // TOUT LE RESTE nécessite une authentification
                .anyRequest().authenticated()
            .and()
                .exceptionHandling()
                    .authenticationEntryPoint(jwtAuthenticationEntryPoint)
            .and()
                .sessionManagement()
                    .sessionCreationPolicy(SessionCreationPolicy.STATELESS);
        // Stateless = pas de session côté serveur (tout est dans le JWT)

        // Ajoute le filtre JWT avant le filtre par défaut
        httpSecurity.addFilterBefore(jwtRequestFilter,
            UsernamePasswordAuthenticationFilter.class);
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();  // Hashage des mots de passe
    }

    @Autowired
    public void configureGlobal(AuthenticationManagerBuilder auth) throws Exception {
        auth.userDetailsService(jwtService).passwordEncoder(passwordEncoder());
    }
}
```

### 4.8.2 `CorsConfiguration.java`

```java
package com.ibizabroker.bibliotheque.configuration;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.CorsRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/*
 * CORS = Cross-Origin Resource Sharing
 * Le frontend (port 4200) fait des requêtes vers le backend (port 8080).
 * Sans cette configuration, le navigateur bloquerait ces requêtes.
 */
@Configuration
public class CorsConfiguration {

    @Bean
    public WebMvcConfigurer corsConfigurer() {
        return new WebMvcConfigurer() {
            @Override
            public void addCorsMappings(CorsRegistry registry) {
                registry.addMapping("/**")           // Toutes les routes
                    .allowedMethods("GET", "POST", "PUT", "DELETE")
                    .allowedHeaders("*")              // Tous les headers
                    .allowedOriginPatterns("*")      // Toutes les origines
                    .allowCredentials(true);
            }
        };
    }
}
```

### 4.8.3 `SwaggerConfiguration.java`

```java
package com.ibizabroker.bibliotheque.configuration;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.*;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/*
 * Swagger = documentation interactive de l'API.
 * Accès : http://localhost:8080/swagger-ui.html
 */
@Configuration
public class SwaggerConfiguration {

    @Bean
    public OpenAPI customOpenAPI() {
        return new OpenAPI()
            .info(new Info()
                .title("API Bibliothèque - Module Réservation")
                .version("1.0.0")
                .description("API REST pour la gestion des réservations de livres")
                .contact(new Contact()
                    .name("KFOKAM48 Batch 2")
                    .email("contact@ibizabroker.com"))
                .license(new License()
                    .name("Apache 2.0")
                    .url("https://www.apache.org/licenses/LICENSE-2.0")));
    }
}
```

### 4.8.4 `application.properties` - Configuration de la base de données

```properties
# Port du serveur
server.port=8080

# Connexion à MySQL (développement local)
spring.datasource.url=jdbc:mysql://localhost:3306/bibliotheque
spring.datasource.username=root
spring.datasource.password=mysql

# JPA/Hibernate
spring.jpa.show-sql = true                          # Affiche les requêtes SQL dans la console
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL5InnoDBDialect
spring.jpa.hibernate.ddl-auto=update                # Met à jour la BDD automatiquement
hibernate.format_sql=true                           # Formate le SQL pour la lisibilité

# Chargement automatique de data.sql
spring.datasource.initialization-mode=always

# Swagger
springdoc.swagger-ui.path=/swagger-ui.html
springdoc.api-docs.path=/v3/api-docs
```

---

## 4.9 Les Exceptions

### 4.9.1 `NotFoundException.java`

```java
package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Quand cette exception est lancée, Spring renvoie automatiquement un 404
@ResponseStatus(value = HttpStatus.NOT_FOUND)
public class NotFoundException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public NotFoundException(String message) {
        super(message);
    }
}
```

### 4.9.2 `ConflictException.java`

```java
package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.ResponseStatus;

// Quand une règle de gestion est violée → 409 Conflict
@ResponseStatus(value = HttpStatus.CONFLICT)
public class ConflictException extends RuntimeException {
    private static final long serialVersionUID = 1L;
    public ConflictException(String message) {
        super(message);
    }
}
```

### 4.9.3 `GlobalExceptionHandler.java`

```java
package com.ibizabroker.bibliotheque.exceptions;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.HashMap;
import java.util.Map;

/*
 * Ce gestionnaire intercepte TOUTES les exceptions lancées par les contrôleurs
 * et les convertit en réponses HTTP structurées.
 */
@RestControllerAdvice  // S'applique à tous les contrôleurs
public class GlobalExceptionHandler {

    // Erreur de validation (400 Bad Request)
    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<Map<String, String>> handleValidationErrors(
            MethodArgumentNotValidException ex) {
        Map<String, String> errors = new HashMap<>();
        ex.getBindingResult().getAllErrors().forEach(error -> {
            String fieldName = ((FieldError) error).getField();
            String errorMessage = error.getDefaultMessage();
            errors.put(fieldName, errorMessage);
        });
        return new ResponseEntity<>(errors, HttpStatus.BAD_REQUEST);
    }

    // Règle de gestion violée (409 Conflict)
    @ExceptionHandler(ConflictException.class)
    public ResponseEntity<Map<String, String>> handleConflictException(ConflictException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("erreur", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.CONFLICT);
    }

    // Ressource non trouvée (404 Not Found)
    @ExceptionHandler(NotFoundException.class)
    public ResponseEntity<Map<String, String>> handleNotFoundException(NotFoundException ex) {
        Map<String, String> error = new HashMap<>();
        error.put("erreur", ex.getMessage());
        return new ResponseEntity<>(error, HttpStatus.NOT_FOUND);
    }
}
```

---

## 4.10 Les Données de Test (data.sql)

```sql
-- ============================================================
-- DONNÉES DE TEST — Module Réservation
-- Ce fichier est chargé automatiquement par Spring Boot au démarrage.
-- ============================================================

-- UTILISATEURS
-- Les mots de passe sont hashés en BCrypt
INSERT INTO users (user_id, username, name, password) VALUES
(1, 'admin', 'Administrateur', '$2a$10$zqppbF0tofCi0d2A8lOa6.gU...'),
(2, 'a1',    'Adhérent Principal', '$2a$10$4PZRIey7P6kF7RiIvuWNKe...'),
(3, 'a2',    'Adhérent Quota', '$2a$10$nK8P2RybvPODgcu0tNyjq...'),
(4, 'a3',    'Adhérent Emprunteur', '$2a$10$5kWenaLaIDXPFoviSnpk3...');

-- RÔLES
INSERT INTO role (role_id, role_name) VALUES
(1, 'Admin'),
(2, 'User');

-- ASSOCIATION UTILISATEURS ↔ RÔLES
INSERT INTO user_role (user_id, role_id) VALUES
(1, 1),  -- admin → Admin
(2, 2),  -- a1 → User
(3, 2),  -- a2 → User
(4, 2);  -- a3 → User

-- LIVRES
-- L1 : disponible (3 exemplaires)
-- L2-L5 : empruntés (0 exemplaires)
INSERT INTO books (book_id, book_name, book_author, book_genre, no_of_copies) VALUES
(1, 'Livre Disponible 1', 'Auteur L1', 'Fiction', 3),
(2, 'Livre Emprunté 2',   'Auteur L2', 'Science', 0),
(3, 'Livre Emprunté 3',   'Auteur L3', 'Histoire', 0),
(4, 'Livre Emprunté 4',   'Auteur L4', 'Philosophie', 0),
(5, 'Livre Emprunté 5',   'Auteur L5', 'Roman', 0);

-- EMPRUNTS
INSERT INTO borrow (borrow_id, user_id, book_id, issue_date, due_date, return_date) VALUES
(1, 4, 2, NOW(), NOW() + INTERVAL '7 days', NULL),
(2, 4, 3, NOW(), NOW() + INTERVAL '7 days', NULL),
(3, 4, 4, NOW(), NOW() + INTERVAL '7 days', NULL),
(4, 4, 5, NOW(), NOW() + INTERVAL '7 days', NULL);

-- RÉSERVATIONS
INSERT INTO reservation (reservation_id, user_id, book_id, date_reservation, date_expiration, statut) VALUES
(1, 3, 2, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
(2, 3, 3, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
(3, 3, 4, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE'),
(4, 2, 5, NOW(), NOW() + INTERVAL '7 days', 'EN_ATTENTE');
```

---

# 5. 🎨 PARTIE 2 : LE FRONTEND ANGULAR

## 5.1 Création du projet Angular

### Étapes :

```bash
# 1. Navigue vers le dossier parent
cd bibliotheque/

# 2. Crée le projet Angular
ng new bibliotheque-frontend --routing --style=css

# Réponds aux questions :
# - Would you like to add Angular routing? → YES
# - Which stylesheet format would you like? → CSS
```

### Installation de Bootstrap

Bootstrap est une bibliothèque CSS qui rend l'interface jolie.

```bash
cd bibliotheque-frontend
npm install bootstrap@5.1.3
npm install jquery@3.6.0
```

### Configuration de Bootstrap dans `angular.json`

Dans le fichier `angular.json`, ajoute jQuery dans les scripts :

```json
"scripts": [
    "node_modules/jquery/dist/jquery.min.js"
]
```

Et dans `src/styles.css` :
```css
@import "~bootstrap/dist/css/bootstrap.min.css";
```

### Création des composants Angular

```bash
# Crée tous les composants du projet
ng generate component books-list
ng generate component create-book
ng generate component update-book
ng generate component book-details
ng generate component borrow-book
ng generate component return-book
ng generate component users-list
ng generate component registration
ng generate component user-details
ng generate component update-user
ng generate component login
ng generate component logout
ng generate component header
ng generate component home
ng generate component forbidden
```

### Création des services

```bash
ng generate service _service/books
ng generate service _service/users
ng generate service _service/borrow
ng generate service _service/user-auth
```

### Création des modèles

```bash
mkdir src/app/_model
```

---

## 5.2 Les Models TypeScript

### `src/app/_model/books.ts`

```typescript
export class Books {
    bookId: number;         // ID du livre
    bookName: string;       // Titre
    bookAuthor: string;     // Auteur
    bookGenre: string;      // Genre
    noOfCopies: number;     // Copies disponibles
}
```

### `src/app/_model/users.ts`

```typescript
export class Users {
    userId: number;         // ID utilisateur
    username: string;       // Nom d'utilisateur
    name: string;           // Nom complet
    password: string;       // Mot de passe
    role: any;              // Tableau de rôles [{roleName: "Admin"}]
}
```

### `src/app/_model/borrow.ts`

```typescript
export class Borrow {
    borrowId: number;       // ID de l'emprunt
    bookId: number;         // ID du livre emprunté
    userId: number;         // ID de l'utilisateur
    issueDate: Date;        // Date d'emprunt
    returnDate: Date;       // Date de retour
    dueDate: Date;          // Date limite
}
```

---

## 5.3 Les Services Angular

### `src/app/_service/user-auth.service.ts` - Gestion de l'authentification

```typescript
import { Injectable } from '@angular/core';

@Injectable({ providedIn: 'root' })
export class UserAuthService {

    constructor() { }

    // Sauvegarde le token JWT dans le navigateur
    public setToken(jwtToken: string) {
        localStorage.setItem('jwtToken', jwtToken);
    }

    // Récupère le token
    public getToken(): string {
        return localStorage.getItem('jwtToken')!;
    }

    // Sauvegarde les rôles
    public setRoles(roles: []) {
        localStorage.setItem('roles', JSON.stringify(roles));
    }

    // Récupère les rôles
    public getRoles(): [] {
        return JSON.parse(localStorage.getItem('roles')!);
    }

    // Sauvegarde l'ID utilisateur
    public setUserId(userId: number) {
        localStorage.setItem('userId', JSON.stringify(userId));
    }

    // Récupère l'ID utilisateur
    public getUserId() {
        return JSON.parse(localStorage.getItem('userId')!);
    }

    // Sauvegarde le nom
    public setName(name: number) {
        localStorage.setItem('name', JSON.stringify(name));
    }

    // Récupère le nom
    public getName() {
        return JSON.parse(localStorage.getItem('name')!);
    }

    // Vérifie si l'utilisateur est connecté
    public isLoggedIn() {
        return this.getRoles() && this.getToken();
    }

    // Déconnexion
    public clear() {
        localStorage.clear();
    }
}
```

### `src/app/_service/users.service.ts` - Service des utilisateurs

```typescript
import { HttpClient, HttpHeaders } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Observable } from 'rxjs';
import { Users } from '../_model/users';
import { UserAuthService } from './user-auth.service';

@Injectable({ providedIn: 'root' })
export class UsersService {

    private baseURL = "http://localhost:8080/admin/users";
    requestHeader = new HttpHeaders({ 'No-Auth': 'True' });

    constructor(
        private httpClient: HttpClient,
        private userAuthService: UserAuthService
    ) { }

    // Connexion : envoie username/password au backend
    public login(loginData: NgForm) {
        return this.httpClient.post("http://localhost:8080/authenticate", loginData, {
            headers: this.requestHeader,  // Header spécial pour dire à l'Interceptor de ne PAS ajouter de token
        });
    }

    // Vérifie si le rôle de l'utilisateur correspond aux rôles autorisés
    public roleMatch(allowedRoles: any): boolean {
        let isMatch = false;
        const userRoles: any = this.userAuthService.getRoles();
        if (userRoles != null && userRoles) {
            for (let i = 0; i < userRoles.length; i++) {
                for (let j = 0; j < allowedRoles.length; j++) {
                    if (userRoles[i].roleName === allowedRoles[j]) {
                        isMatch = true;
                        return isMatch;
                    } else {
                        return isMatch;
                    }
                }
            }
        }
        return false;
    }

    getUsersList(): Observable<Users[]> {
        return this.httpClient.get<Users[]>(`${this.baseURL}`);
    }

    createUser(user: Users): Observable<Object> {
        return this.httpClient.post(`${this.baseURL}`, user);
    }

    getUserById(userId: number): Observable<Users> {
        return this.httpClient.get<Users>(`${this.baseURL}/${userId}`);
    }

    updateUser(userId: number, user: Users): Observable<Object> {
        return this.httpClient.put(`${this.baseURL}/${userId}`, user);
    }
}
```

### `src/app/_service/books.service.ts`

```typescript
import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Books } from '../_model/books';

@Injectable({ providedIn: 'root' })
export class BooksService {

    private baseURL = "http://localhost:8080/admin/books";

    constructor(private httpClient: HttpClient) { }

    getBooksList(): Observable<Books[]> {
        return this.httpClient.get<Books[]>(`${this.baseURL}`);
    }

    createBook(book: Books): Observable<Object> {
        return this.httpClient.post(`${this.baseURL}`, book);
    }

    getBookById(bookId: number): Observable<Books> {
        return this.httpClient.get<Books>(`${this.baseURL}/${bookId}`);
    }

    updateBook(bookId: number, book: Books): Observable<Object> {
        return this.httpClient.put(`${this.baseURL}/${bookId}`, book);
    }

    deleteBook(bookId: number): Observable<Object> {
        return this.httpClient.delete(`${this.baseURL}/${bookId}`);
    }
}
```

### `src/app/_service/borrow.service.ts`

```typescript
import { HttpClient } from '@angular/common/http';
import { Injectable } from '@angular/core';
import { Observable } from 'rxjs';
import { Borrow } from '../_model/borrow';

@Injectable({ providedIn: 'root' })
export class BorrowService {

    private baseURL = "http://localhost:8080/borrow";

    constructor(private httpClient: HttpClient) { }

    getBorrowList(): Observable<Borrow[]> {
        return this.httpClient.get<Borrow[]>(`${this.baseURL}`);
    }

    borrowBook(borrow: Borrow): Observable<Object> {
        return this.httpClient.post(`${this.baseURL}`, borrow);
    }

    returnBook(borrow: Borrow): Observable<Object> {
        return this.httpClient.put(`${this.baseURL}`, borrow);
    }

    getBooksBorrowedByUser(userId: number): Observable<Borrow[]> {
        return this.httpClient.get<Borrow[]>(`${this.baseURL}/user/${userId}`);
    }

    getBookBorrowHistory(bookId: number): Observable<Borrow[]> {
        return this.httpClient.get<Borrow[]>(`${this.baseURL}/book/${bookId}`);
    }
}
```

---

## 5.4 L'Authentification

### `src/app/_auth/auth.interceptor.ts` - Interceptor HTTP

```typescript
import { HttpErrorResponse, HttpEvent, HttpHandler, HttpInterceptor, HttpRequest } from '@angular/common/http';
import { Router } from '@angular/router';
import { catchError } from 'rxjs/operators';
import { Observable, throwError } from 'rxjs';
import { UserAuthService } from '../_service/user-auth.service';
import { Injectable } from '@angular/core';

/*
 * L'Interceptor intercepte TOUTES les requêtes HTTP sortantes.
 * Il ajoute automatiquement le token JWT dans le header Authorization.
 * Il gère aussi les erreurs 401 (→ redirige vers /login)
 * et 403 (→ redirige vers /forbidden).
 */
@Injectable()
export class AuthInterceptor implements HttpInterceptor {
    constructor(
        private userAuthService: UserAuthService,
        private router: Router
    ) {}

    intercept(req: HttpRequest<any>, next: HttpHandler): Observable<HttpEvent<any>> {
        // Si la requête a le header 'No-Auth', on ne touche à rien
        if (req.headers.get('No-Auth') === 'True') {
            return next.handle(req.clone());
        }

        const token = this.userAuthService.getToken();
        req = this.addToken(req, token);

        return next.handle(req).pipe(
            catchError((err: HttpErrorResponse) => {
                if (err.status === 401) {
                    this.router.navigate(['/login']);
                } else if (err.status === 403) {
                    this.router.navigate(['/forbidden']);
                }
                return throwError("Something is wrong");
            })
        );
    }

    // Ajoute le header Authorization: Bearer <token>
    private addToken(request: HttpRequest<any>, token: string) {
        return request.clone({
            setHeaders: {
                Authorization: `Bearer ${token}`
            }
        });
    }
}
```

### `src/app/_auth/auth.guard.ts` - Garde de route

```typescript
import { Injectable } from '@angular/core';
import { ActivatedRouteSnapshot, CanActivate, Router, RouterStateSnapshot } from '@angular/router';
import { Observable } from 'rxjs';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

/*
 * L'AuthGuard protège les routes.
 * Avant d'accéder à une route protégée, il vérifie :
 * 1. L'utilisateur est-il connecté ? (a un token ?)
 * 2. A-t-il le bon rôle ? (Admin pour les routes admin, User pour les routes user)
 */
@Injectable({ providedIn: 'root' })
export class AuthGuard implements CanActivate {

    constructor(
        private userAuthService: UserAuthService,
        private router: Router,
        private userService: UsersService
    ) {}

    canActivate(route: ActivatedRouteSnapshot, state: RouterStateSnapshot):
            Observable<boolean | UrlTree> | Promise<boolean | UrlTree> | boolean | UrlTree {

        // 1. Vérifie si l'utilisateur est connecté
        if (this.userAuthService.getToken() !== null) {
            const role = route.data["roles"] as Array<string>;

            if (role) {
                // 2. Vérifie si le rôle correspond
                const match = this.userService.roleMatch(role);
                if (match) {
                    return true;  // Accès autorisé
                } else {
                    this.router.navigate(['/forbidden']);  // Mauvais rôle
                    return false;
                }
            }
        }

        this.router.navigate(['/login']);  // Non connecté → page de login
        return false;
    }
}
```

### `src/app/_service/user-auth.service.ts` (déjà vu ci-dessus)

---

## 5.5 Les Composants

### 5.5.1 `app.module.ts` - Module principal

```typescript
import { NgModule } from '@angular/core';
import { BrowserModule } from '@angular/platform-browser';
import { HttpClientModule, HTTP_INTERCEPTORS } from '@angular/common/http';
import { AppRoutingModule } from './app-routing.module';
import { AppComponent } from './app.component';
import { BooksListComponent } from './books-list/books-list.component';
import { CreateBookComponent } from './create-book/create-book.component';
import { FormsModule } from '@angular/forms';
import { UpdateBookComponent } from './update-book/update-book.component';
import { BookDetailsComponent } from './book-details/book-details.component';
import { RegistrationComponent } from './registration/registration.component';
import { UsersListComponent } from './users-list/users-list.component';
import { UserDetailsComponent } from './user-details/user-details.component';
import { UpdateUserComponent } from './update-user/update-user.component';
import { LoginComponent } from './login/login.component';
import { LogoutComponent } from './logout/logout.component';
import { HeaderComponent } from './header/header.component';
import { HomeComponent } from './home/home.component';
import { BooksService } from './_service/books.service';
import { UsersService } from './_service/users.service';
import { RouterModule } from '@angular/router';
import { AuthGuard } from './_auth/auth.guard';
import { AuthInterceptor } from './_auth/auth.interceptor';
import { ForbiddenComponent } from './forbidden/forbidden.component';
import { BorrowBookComponent } from './borrow-book/borrow-book.component';
import { ReturnBookComponent } from './return-book/return-book.component';

@NgModule({
  declarations: [
    // Tous les composants déclarés ici
    AppComponent,
    BooksListComponent, CreateBookComponent, UpdateBookComponent,
    BookDetailsComponent, RegistrationComponent, UsersListComponent,
    UserDetailsComponent, UpdateUserComponent, LoginComponent,
    LogoutComponent, HeaderComponent, HomeComponent, ForbiddenComponent,
    BorrowBookComponent, ReturnBookComponent,
  ],
  imports: [
    BrowserModule,           // Module de base pour un navigateur
    AppRoutingModule,        // Le système de routes
    HttpClientModule,        // Pour faire des requêtes HTTP (API calls)
    FormsModule,             // Pour les formulaires [(ngModel)]
    RouterModule             // Pour les routes
  ],
  providers: [
    AuthGuard,
    {
      provide: HTTP_INTERCEPTORS,  // Enregistre l'Interceptor
      useClass: AuthInterceptor,
      multi: true                  // Permet d'avoir plusieurs intercepteurs
    },
    UsersService, BooksService
  ],
  bootstrap: [AppComponent]  // Le composant racine à lancer
})
export class AppModule { }
```

### 5.5.2 `app-routing.module.ts` - Définition des routes

```typescript
import { NgModule } from '@angular/core';
import { RouterModule, Routes } from '@angular/router';
// ... imports des composants ...
import { AuthGuard } from './_auth/auth.guard';

const routes: Routes = [
  // Route par défaut → page d'accueil
  { path: '', component: HomeComponent },

  // Login (pas de protection)
  { path: 'login', component: LoginComponent },
  { path: 'forbidden', component: ForbiddenComponent },

  // Routes Admin (protégées par AuthGuard + rôle Admin)
  { path: 'books', component: BooksListComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'create-book', component: CreateBookComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'update-book/:bookId', component: UpdateBookComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'book-details/:bookId', component: BookDetailsComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'users', component: UsersListComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'register-user', component: RegistrationComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'user-details/:userId', component: UserDetailsComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },
  { path: 'update-user/:userId', component: UpdateUserComponent,
    canActivate:[AuthGuard], data:{roles:['Admin']} },

  // Routes User (protégées par AuthGuard + rôle User)
  { path: 'borrow-book', component: BorrowBookComponent,
    canActivate:[AuthGuard], data:{roles:['User']} },
  { path: 'return-book', component: ReturnBookComponent,
    canActivate:[AuthGuard], data:{roles:['User']} },
];

@NgModule({
  imports: [RouterModule.forRoot(routes)],
  exports: [RouterModule]
})
export class AppRoutingModule { }
```

### 5.5.3 `app.component.html` - Template racine

```html
<app-header></app-header>  <!-- La barre de navigation -->
<div class="container" style="margin-top: 20px;">
  <router-outlet></router-outlet>  <!-- Ici Angular affiche le composant actif -->
</div>
```

### 5.5.4 `header.component.html` - La barre de navigation

```html
<header>
  <nav class="navbar navbar-expand-lg navbar-dark bg-dark">
    <div class="container-fluid">
      <a class="navbar-brand" href="#">Library Management System</a>
      <button class="navbar-toggler" type="button" data-bs-toggle="collapse"
              data-bs-target="#navbarSupportedContent">
        <span class="navbar-toggler-icon"></span>
      </button>
      <div class="collapse navbar-collapse" id="navbarSupportedContent">
        <ul class="navbar-nav me-auto mb-2 mb-lg-0">

          <!-- Liens Admin (visibles seulement pour les Admin) -->
          <li class="nav-item">
            <a routerLink="/books" routerLinkActive="active" class="nav-link"
               *ngIf="userService.roleMatch(['Admin'])">Book List</a>
          </li>
          <li class="nav-item">
            <a routerLink="/create-book" routerLinkActive="active" class="nav-link"
               *ngIf="userService.roleMatch(['Admin'])">Add Book</a>
          </li>
          <li class="nav-item">
            <a routerLink="/users" routerLinkActive="active" class="nav-link"
               *ngIf="userService.roleMatch(['Admin'])">User List</a>
          </li>
          <li class="nav-item">
            <a routerLink="/register-user" routerLinkActive="active" class="nav-link"
               *ngIf="userService.roleMatch(['Admin'])">Register User</a>
          </li>

          <!-- Liens User (visibles seulement pour les Users) -->
          <li class="nav-item">
            <a routerLink="/borrow-book" routerLinkActive="active" class="nav-link"
               *ngIf="userService.roleMatch(['User'])">Borrow Books</a>
          </li>
          <li class="nav-item">
            <a routerLink="/return-book" routerLinkActive="active" class="nav-link"
               *ngIf="userService.roleMatch(['User'])">Return Books</a>
          </li>

          <!-- Nom de l'utilisateur -->
          <li class="nav-item right-text" *ngIf="isLoggedIn()">
            <div class="nav-link disabled text-right">
              <strong>Hey {{name}}</strong>
            </div>
          </li>
        </ul>

        <!-- Boutons Login/Logout -->
        <button *ngIf="!isLoggedIn()" type="button" class="btn btn-success"
                routerLink="/login">Login</button>
        <button *ngIf="isLoggedIn()" type="button" class="btn btn-danger"
                (click)="logout()">Logout</button>
      </div>
    </div>
  </nav>
</header>
```

### 5.5.5 `login.component.html` - Page de connexion

```html
<div class="container col-md-6 offset-mid-3">
  <form autocomplete="off" #loginForm="ngForm" (ngSubmit)="login(loginForm)">
    <div class="mb-3">
      <label class="form-label" style="margin-top: 100px;">Username</label>
      <input type="text" name="username" ngModel class="form-control"
             id="loginUsername" placeholder="Enter your username">
      <div id="emailHelp" class="form-text">Username provided by the library admin.</div>
    </div>
    <div class="mb-3">
      <label class="form-label">Password</label>
      <input type="password" name="password" ngModel class="form-control"
             id="loginPassword" placeholder="Enter your password">
    </div>
    <input type="submit" value="Login" class="btn btn-primary"/>
  </form>
</div>
```

### 5.5.6 `login.component.ts` - Logique de connexion

```typescript
import { Component } from '@angular/core';
import { NgForm } from '@angular/forms';
import { Router } from '@angular/router';
import { UserAuthService } from '../_service/user-auth.service';
import { UsersService } from '../_service/users.service';

@Component({
  selector: 'app-login',
  templateUrl: './login.component.html',
  styleUrls: ['./login.component.css']
})
export class LoginComponent {

  constructor(
    private userService: UsersService,
    private userAuthService: UserAuthService,
    private router: Router
  ) { }

  login(loginForm: NgForm) {
    this.userService.login(loginForm.value).subscribe(
      (response: any) => {
        // Sauvegarde les infos dans localStorage
        this.userAuthService.setRoles(response.user.role);
        this.userAuthService.setToken(response.jwtToken);
        this.userAuthService.setUserId(response.user.userId);
        this.userAuthService.setName(response.user.name);

        // Redirige selon le rôle
        const role = response.user.role[0].roleName;
        if (role === 'Admin') {
          this.router.navigate(['/books']);
        } else {
          this.router.navigate(['/borrow-book']);
        }
      },
      (error) => {
        console.log(error);
      }
    );
  }
}
```

### 5.5.7 `books-list.component.html` - Liste des livres

```html
<h2>Book List</h2>
<table class="table table-success table-striped">
    <thead>
        <tr>
            <th> Book ID </th>
            <th> Name </th>
            <th> Author </th>
            <th> Genre </th>
            <th> Copies </th>
            <th> Actions </th>
        </tr>
    </thead>
    <tbody>
        <tr *ngFor="let book of books">  <!-- Boucle sur chaque livre -->
            <td> {{ book.bookId }} </td>
            <td> {{ book.bookName }} </td>
            <td> {{ book.bookAuthor }} </td>
            <td> {{ book.bookGenre }} </td>
            <td> {{ book.noOfCopies }} </td>
            <td>
                <button (click)="bookDetails(book.bookId)" class="btn btn-success"> View </button>
                <button (click)="updateBook(book.bookId)" class="btn btn-info"
                        style="margin-left: 10px"> Edit </button>
                <button (click)="deleteBook(book.bookId)" class="btn btn-danger"
                        style="margin-left: 10px"> Delete </button>
            </td>
        </tr>
    </tbody>
</table>
```

### 5.5.8 `create-book.component.html` - Formulaire de création

```html
<div class="container col-md-6 offset-mid-3">
    <h3 class="text-center"> Add Book </h3>
    <form (ngSubmit)="onSubmit()" autocomplete="off">

        <div class="form-group">
            <label> Book Name </label>
            <input type="text" class="form-control" id="bookName"
                   [(ngModel)]="book.bookName" name="bookName">
        </div>

        <div class="form-group">
            <label> Author </label>
            <input type="text" class="form-control" id="bookAuthor"
                   [(ngModel)]="book.bookAuthor" name="bookAuthor">
        </div>

        <div class="form-group">
            <label> Genre </label>
            <input type="text" class="form-control" id="bookGenre"
                   [(ngModel)]="book.bookGenre" name="bookGenre">
        </div>

        <div class="form-group">
            <label> Number of Copies </label>
            <input type="text" class="form-control" id="noOfCopies"
                   [(ngModel)]="book.noOfCopies" name="noOfCopies">
        </div>

        <button class="btn btn-success" type="submit"> Submit </button>
    </form>
</div>
```

**Explication de `[(ngModel)]` :**
C'est le "two-way data binding" d'Angular. Quand l'utilisateur tape dans le champ, la variable `book.bookName` est mise à jour automatiquement, et inversement.

---

## 5.6 Les Routes (récapitulatif)

| URL | Composant | Protection | Rôle requis |
|-----|-----------|------------|-------------|
| `/` | HomeComponent | Aucune | - |
| `/login` | LoginComponent | Aucune | - |
| `/forbidden` | ForbiddenComponent | Aucune | - |
| `/books` | BooksListComponent | AuthGuard | Admin |
| `/create-book` | CreateBookComponent | AuthGuard | Admin |
| `/update-book/:bookId` | UpdateBookComponent | AuthGuard | Admin |
| `/book-details/:bookId` | BookDetailsComponent | AuthGuard | Admin |
| `/users` | UsersListComponent | AuthGuard | Admin |
| `/register-user` | RegistrationComponent | AuthGuard | Admin |
| `/user-details/:userId` | UserDetailsComponent | AuthGuard | Admin |
| `/update-user/:userId` | UpdateUserComponent | AuthGuard | Admin |
| `/borrow-book` | BorrowBookComponent | AuthGuard | User |
| `/return-book` | ReturnBookComponent | AuthGuard | User |

---

# 6. 🐳 PARTIE 3 : LA DOCKERISATION

## 6.1 C'est quoi Docker ?

Docker est un outil qui permet de "conteneuriser" une application. Au lieu de dire "installe Java, Node.js, MySQL, etc.", tu dis :
- "Voici un conteneur avec Java + ton backend"
- "Voici un conteneur avec Node.js + ton frontend"
- "Voici un conteneur avec PostgreSQL"

**Avantages :**
- Ça fonctionne pareil sur n'importe quel ordinateur
- Pas besoin d'installer les dépendances manuellement
- Chaque service est isolé

## 6.2 Dockerfile Backend

**Fichier : `bibliotheque-backend/Dockerfile`**

```dockerfile
# ============ ÉTAGE 1 : l'usine (on compile le projet) ============
# Image Maven avec un JDK 11.
FROM maven:3.8-eclipse-temurin-11 AS build
WORKDIR /app

# On copie d'abord la liste des ingrédients (pom.xml) seule,
# pour que Maven puisse télécharger les dépendances une seule fois.
COPY pom.xml .
RUN mvn dependency:go-offline

# Puis le code source, et on fabrique le .jar (sans lancer les tests).
COPY src ./src
RUN mvn clean package -DskipTests

# ============ ÉTAGE 2 : le carton léger (on exécute le .jar) ============
# Image Java 11 minimale
FROM eclipse-temurin:11-jre
WORKDIR /app

# On prend le .jar fabriqué à l'étage 1
COPY --from=build /app/target/bibliotheque-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
```

**Explication :**
- **Étage 1 (build)** : Compile le projet Java en un fichier `.jar`
- **Étage 2 (runtime)** : Prend juste le `.jar` et le lance avec Java 11
- **Multi-stage build** : L'image finale est légère car elle ne contient pas Maven

## 6.3 Dockerfile Frontend

**Fichier : `bibliotheque-frontend/Dockerfile`**

```dockerfile
# ============ ÉTAGE 1 : l'usine (on compile le site) ============
FROM node:20 AS build
WORKDIR /app

# On installe les dépendances du site
COPY package.json ./
RUN npm install

# Angular 14 est incompatible avec les derniers @types/node
RUN npm install --no-save @types/node@16

# On copie le reste du code, puis on fabrique le site
COPY . .
RUN npm run build

# ============ ÉTAGE 2 : le petit serveur web (nginx) ============
FROM nginx:alpine

# On prend les fichiers fabriqués à l'étage 1
COPY --from=build /app/dist/bibliotheque-frontend /usr/share/nginx/html

# Notre configuration nginx
COPY nginx.conf /etc/nginx/conf.d/default.conf

EXPOSE 80
```

**Explication :**
- **Étage 1** : Compile le site Angular en fichiers HTML/CSS/JS statiques
- **Étage 2** : Utilise nginx (un serveur web léger) pour servir ces fichiers

## 6.4 Fichier nginx.conf

**Fichier : `bibliotheque-frontend/nginx.conf`**

```nginx
server {
    listen 80;                    # Écoute sur le port 80
    server_name localhost;
    root /usr/share/nginx/html;   # Dossier contenant les fichiers compilés
    index index.html;

    location / {
        # Pour les routes Angular (SPA), redirige vers index.html
        try_files $uri $uri/ /index.html;
    }
}
```

**Pourquoi `try_files` ?**
Angular utilise le "client-side routing". Quand tu vas sur `/books`, le navigateur demande `/books` au serveur, mais ce fichier n'existe pas. nginx redirige vers `index.html` qui contient Angular, et Angular gère la route côté client.

## 6.5 docker-compose.yml

**Fichier : `docker-compose.yml`** (à la racine du projet)

```yaml
services:
  # ============ BASE DE DONNÉES ============
  db:
    image: postgres:15           # Image officielle PostgreSQL 15
    environment:
      POSTGRES_DB: bibliotheque
      POSTGRES_USER: root
      POSTGRES_PASSWORD: ${POSTGRES_PASSWORD:-mysql}
    ports:
      - "5433:5432"              # Port 5433 sur ta machine → 5432 dans le conteneur
    volumes:
      - db-data:/var/lib/postgresql/data  # Persiste les données
    healthcheck:                 # Vérifie que la BDD est prête
      test: ["CMD-SHELL", "pg_isready -U $$POSTGRES_USER -d $$POSTGRES_DB"]
      interval: 5s
      timeout: 5s
      retries: 20
      start_period: 10s

  # ============ BACKEND ============
  backend:
    build: ./bibliotheque-backend     # Construit l'image depuis le Dockerfile
    environment:
      # Surcharge les paramètres de application.properties
      SPRING_DATASOURCE_URL: jdbc:postgresql://db:5432/bibliotheque
      SPRING_DATASOURCE_USERNAME: root
      SPRING_DATASOURCE_PASSWORD: ${POSTGRES_PASSWORD:-mysql}
      SPRING_JPA_PROPERTIES_HIBERNATE_DIALECT: org.hibernate.dialect.PostgreSQLDialect
    ports:
      - "8080:8080"             # Port 8080 sur ta machine → 8080 dans le conteneur
    depends_on:
      db:
        condition: service_healthy  # Attend que la BDD soit prête

  # ============ FRONTEND ============
  frontend:
    build: ./bibliotheque-frontend
    ports:
      - "4200:80"               # Port 4200 sur ta machine → nginx:80 dans le conteneur
    depends_on:
      - backend                 # Attend que le backend soit lancé

# ============ VOLUMES PERSISTANTS ============
volumes:
  db-data:
```

**Comment ça marche :**
1. `docker-compose up` lance les 3 services en même temps
2. D'abord PostgreSQL démarre (healthcheck = "est-ce que la BDD est prête ?")
3. Ensuite le backend démarre (attend que la BDD soit prête)
4. Enfin le frontend démarre (attend que le backend soit lancé)
5. Les variables `SPRING_DATASOURCE_*` surchargent `application.properties` sans y toucher

---

# 7. 🚀 PARTIE 4 : LANCER LE PROJET

## 7.1 Mode développement (sans Docker)

### Étape 1 : Lancer la base de données
```bash
# Soit MySQL local, soit :
docker run -d --name bibliotheque-db -e POSTGRES_DB=bibliotheque -e POSTGRES_USER=root -e POSTGRES_PASSWORD=mysql -p 5432:5432 postgres:15
```

### Étape 2 : Lancer le backend
```bash
cd bibliotheque-backend
./mvnw spring-boot:run
# Le backend tourne sur http://localhost:8080
```

### Étape 3 : Lancer le frontend
```bash
cd bibliotheque-frontend
ng serve
# Le frontend tourne sur http://localhost:4200
```

## 7.2 Mode Docker (tout en un)

```bash
# À la racine du projet (là où est docker-compose.yml)
docker-compose up --build
```

**Résultat :**
- Frontend : http://localhost:4200
- Backend : http://localhost:8080
- Swagger : http://localhost:8080/swagger-ui.html
- Base de données : postgresql://localhost:5433/bibliotheque

## 7.3 Données de test

Les comptes pré-créés dans `data.sql` :

| Username | Password | Rôle | Description |
|----------|----------|------|-------------|
| admin | (le mot de passe hashé) | Admin | Gère les livres et utilisateurs |
| a1 | (le mot de passe hashé) | User | Adhérent Principal |
| a2 | (le mot de passe hashé) | User | Adhérent Quota (3 réservations) |
| a3 | (le mot de passe hashé) | User | Adhérent Emprunteur (a emprunté L2-L5) |

## 7.4 Tester l'application

1. Va sur http://localhost:4200
2. Clique sur "Login"
3. Connecte-toi avec `admin` / le mot de passe
4. Tu vois la liste des livres (admin view)
5. Déconnecte-toi et connecte-toi avec un utilisateur `a1`
6. Tu vois la page "Borrow Books" (user view)

---

# 8. 📋 ANNEXES

## 8.1 Les endpoints de l'API

| Méthode | URL | Description | Authentification |
|---------|-----|-------------|-----------------|
| POST | `/authenticate` | Connexion | Non |
| GET | `/admin/books` | Liste des livres | Non (permitAll) |
| GET | `/admin/books/{id}` | Détails d'un livre | Oui (Admin) |
| POST | `/admin/books` | Créer un livre | Oui (Admin) |
| PUT | `/admin/books/{id}` | Modifier un livre | Oui (Admin) |
| DELETE | `/admin/books/{id}` | Supprimer un livre | Oui (Admin) |
| POST | `/admin/users` | Créer un utilisateur | Non (permitAll) |
| GET | `/admin/users` | Liste des utilisateurs | Oui (Admin) |
| GET | `/admin/users/{id}` | Détails d'un utilisateur | Oui (Admin) |
| PUT | `/admin/users/{id}` | Modifier un utilisateur | Oui (Admin) |
| POST | `/borrow` | Emprunter un livre | Non (permitAll) |
| GET | `/borrow` | Liste des emprunts | Non (permitAll) |
| PUT | `/borrow` | Rendre un livre | Non (permitAll) |
| GET | `/borrow/user/{id}` | Emprunts d'un utilisateur | Non (permitAll) |
| GET | `/borrow/book/{id}` | Historique d'un livre | Non (permitAll) |
| POST | `/api/reservations` | Créer une réservation | Non (permitAll) |
| GET | `/api/reservations` | Lister les réservations | Non (permitAll) |
| GET | `/api/reservations/{id}` | Consulter une réservation | Non (permitAll) |
| PATCH | `/api/reservations/{id}/annuler` | Annuler | Non (permitAll) |
| DELETE | `/api/reservations/{id}` | Supprimer | Non (permitAll) |

## 8.2 Les Règles de Gestion (Réservations)

| Règle | Description | Code HTTP en cas de violation |
|-------|-------------|------------------------------|
| RG-01 | On ne peut réserver qu'un livre indisponible (0 copies) | 409 Conflict |
| RG-02 | Un adhérent ne peut avoir qu'une seule réservation active par livre | 409 Conflict |
| RG-03 | Un adhérent ne peut pas dépasser 3 réservations actives | 409 Conflict |
| RG-04 | dateExpiration = dateReservation + 7 jours | - |
| RG-05 | Annulation possible seulement si statut = EN_ATTENTE ou DISPONIBLE | 409 Conflict |
| RG-06 | Statuts terminaux (ANNULEE, EXPIREE, HONOREE) ne changent plus | 409 Conflict |

## 8.3 Les flux d'utilisation

### Flux de connexion (Login)
```
Utilisateur → saisit username/password → Angular envoie POST /authenticate
→ Backend vérifie les credentials → Génère un JWT → Renvoie {user, jwtToken}
→ Angular sauvegarde le token dans localStorage
→ Angular redirige selon le rôle (Admin → /books, User → /borrow-book)
```

### Flux d'emprunt
```
Utilisateur User → clique "Borrow" sur un livre
→ Angular envoie POST /borrow avec {userId, bookId}
→ Backend vérifie que le livre est disponible
→ Backend décrémente noOfCopies
→ Backend crée l'emprunt avec date d'échéance (+7 jours)
→ Backend renvoie un message de succès
```

### Flux de réservation
```
Utilisateur → clique "Réserver" sur un livre indisponible
→ Angular envoie POST /api/reservations avec {livreId, adherentId}
→ Backend vérifie RG-01 (livre indisponible)
→ Backend vérifie RG-02 (pas de réservation en cours pour ce livre)
→ Backend vérifie RG-03 (pas plus de 3 réservations actives)
→ Backend calcule dateExpiration = maintenant + 7 jours (RG-04)
→ Backend sauvegarde avec statut EN_ATTENTE
→ Backend renvoie le DTO de sortie (201 Created)
```

---

## 🎓 Résumé des technologies utilisées

| Technologie | Version | Pourquoi |
|------------|---------|----------|
| Java | 11 | Langage backend |
| Spring Boot | 2.4.5 | Framework backend |
| Spring Data JPA | - | Accès base de données |
| Spring Security | - | Sécurité + JWT |
| Lombok | 1.18.30 | Moins de code Java |
| MySQL | 5.x | BDD développement |
| PostgreSQL | 15 | BDD production (Docker) |
| Angular | 14 | Frontend |
| TypeScript | 4.7 | Langage frontend |
| Bootstrap | 5.1.3 | CSS design |
| Docker | - | Conteneurisation |
| Nginx | - | Serveur web frontend |
| Swagger/OpenAPI | 1.6.15 | Documentation API |

---

**Félicitations ! Tu as maintenant un guide complet pour recréer ce projet de A à Z. 🎉**
