# MUTAMAR APP

Plateforme de gestion de conférences académiques (soumission d'articles, peer review, paiement).

## Stack technique

| Couche           | Technologie                              |
|------------------|------------------------------------------|
| Backend          | Java 21 / Spring Boot 3.4 (Maven)        |
| Architecture     | Monolithe modulaire (DDD)                |
| Frontend         | React 18 / Vite 5                        |
| Internationalisation | react-i18next (fr / en / ar)         |
| Base de données  | PostgreSQL 16                            |
| Conteneurisation | Docker / Docker Compose                  |

## Lancer le projet en local

### Prérequis

- [Docker](https://www.docker.com/) et Docker Compose installés (Docker Desktop ou Docker Engine + plugin Compose).

### Démarrage

```bash
docker-compose up --build
```

Le premier démarrage télécharge les images et compile le projet — prévoir quelques minutes.

Une fois lancé :

| Service    | URL                        |
|------------|----------------------------|
| Frontend   | http://localhost            |
| Backend    | http://localhost:8080       |
| PostgreSQL | localhost:5432              |

### Arrêt

```bash
docker-compose down
```

Pour supprimer également le volume de données PostgreSQL :

```bash
docker-compose down -v
```

## Structure du projet

```
MUTAMAR_APP/
├── backend/
│   ├── src/main/java/com/mutamar/
│   │   ├── MutamarApplication.java
│   │   ├── identity/          # Utilisateurs et rôles
│   │   ├── conference/        # Organisations, conférences, tracks
│   │   ├── submission/        # Soumission des articles
│   │   ├── review/            # Peer review
│   │   └── payment/           # Paiement
│   ├── src/main/resources/
│   │   └── application.properties
│   ├── Dockerfile
│   └── pom.xml
├── frontend/
│   ├── src/
│   │   ├── components/
│   │   ├── pages/
│   │   │   └── HomePage.jsx
│   │   ├── i18n/
│   │   │   ├── index.js
│   │   │   └── locales/       # fr.json / en.json / ar.json
│   │   ├── App.jsx
│   │   └── main.jsx
│   ├── Dockerfile
│   ├── nginx.conf
│   ├── index.html
│   └── package.json
├── docker-compose.yml
├── .gitignore
└── README.md
```
