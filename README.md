# Library – Architecture Microservices

| Composant | Techno | Port | Rôle |
|---|---|---|---|
| config-server | Spring Cloud Config | 8888 | Configuration centralisée (`config-server/src/main/resources/configs`) |
| eureka-server | Spring Cloud Eureka | 8761 | Découverte de services |
| book-service | Spring Boot | 8081 | Catalogue et stock |
| loan-service | Spring Boot | 8082 | Emprunts ; appelle book-service (Feign) et publie des événements (RabbitMQ) |
| notification-service | **Node.js + MongoDB** | 8083 | Consomme les événements RabbitMQ, stocke les notifications |
| api-gateway | Spring Cloud Gateway | 8080 | Point d'entrée unique + Swagger centralisé |
| RabbitMQ | | 5672 / 15672 | Broker de messages |
| Keycloak | Keycloak 26 | 8180 | Authentification et rôles (realm `library`, JWT) |
| frontend | nginx | 3000 | Application cliente (en Docker) |

## Communication
**Synchrone (OpenFeign)** : loan-service -> book-service
1. vérifier le livre (`GET /books/{id}`) à l'emprunt
2. modifier le stock (`PUT /books/{id}/stock`) à l'emprunt et au retour
3. détails d'un emprunt (`GET /loans/{id}/details`)

**Asynchrone (RabbitMQ, exchange topic `library.events`)** : loan-service -> notification-service
1. `loan.created` : emprunt créé
2. `loan.returned` : livre rendu
3. `book.out-of-stock` : dernier exemplaire emprunté

## Lancement local
Prérequis : Java 17, Maven, Node.js 18+, Docker (pour RabbitMQ et MongoDB).

    docker run -d --name rabbitmq -p 5672:5672 -p 15672:15672 rabbitmq:3-management
    docker run -d --name mongo -p 27017:27017 mongo:7

Puis un terminal par service, dans cet ordre :

    1. cd config-server && mvn spring-boot:run
    2. cd eureka-server && mvn spring-boot:run
    3. cd book-service  && mvn spring-boot:run
    4. cd loan-service  && mvn spring-boot:run
    5. cd notification-service && npm install && npm start
    6. cd api-gateway   && mvn spring-boot:run

## Lancement Docker (tout dockerisé)
    docker compose up --build

## Adresses
- Frontend : `library-frontend/index.html`
- Swagger centralisé : http://localhost:8080/swagger-ui.html
- Eureka : http://localhost:8761
- RabbitMQ (login guest/guest en local) : http://localhost:15672
- Notifications via la gateway : http://localhost:8080/notifications

## Sécurité (Keycloak)
- Realm `library`, importé automatiquement depuis `keycloak/realm-library.json`.
- Rôles : **ADMIN** (ajouter / modifier / supprimer des livres) et **USER** (consulter, emprunter, rendre).
- Comptes de test : `admin` / `admin123` (ADMIN + USER), `sara` / `sara123` (USER).
- Console Keycloak : http://localhost:8180 (admin / admin).
- La gateway valide le token JWT (OAuth2 Resource Server) : 401 sans token, 403 si le rôle est insuffisant.
- Le frontend se connecte via la page de login Keycloak (code d'autorisation + PKCE).

### Lancer Keycloak seul (mode local)
    docker run -d --name keycloak -p 8180:8080 -e KC_BOOTSTRAP_ADMIN_USERNAME=admin -e KC_BOOTSTRAP_ADMIN_PASSWORD=admin -v "${PWD}/keycloak:/opt/keycloak/data/import" quay.io/keycloak/keycloak:26.0 start-dev --import-realm

### Frontend en mode local
Le frontend doit être servi en HTTP (pas en double-clic) : Live Server (port 5500) ou
    npx serve library-frontend -l 3000
