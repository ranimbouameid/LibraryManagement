# Library – Architecture Microservices (Spring Boot)

Gateway (8080) → book-service (8081) + loan-service (8082, appelle book-service via OpenFeign).

## Lancement local (sans Docker, base H2 en mémoire)
Dans 3 terminaux :
    cd book-service && mvn spring-boot:run
    cd loan-service && mvn spring-boot:run
    cd api-gateway  && mvn spring-boot:run

## Lancement avec Docker (PostgreSQL, une base par service)
    docker compose up --build

## Swagger UI
- http://localhost:8081/swagger-ui.html (book-service)
- http://localhost:8082/swagger-ui.html (loan-service)

## Scénario de test (via la gateway)
    curl -X POST localhost:8080/books -H "Content-Type: application/json" -d '{"title":"Clean Code","author":"R. Martin","stock":2}'
    curl -X POST localhost:8080/loans -H "Content-Type: application/json" -d '{"bookId":1,"borrowerName":"Sara"}'
    curl localhost:8080/books/1          # stock = 1
    curl -X PUT localhost:8080/loans/1/return
    curl localhost:8080/books/1          # stock = 2
    # Erreurs : livre inexistant -> 404 ; stock 0 -> 409
    curl -X POST localhost:8080/loans -H "Content-Type: application/json" -d '{"bookId":99,"borrowerName":"Sara"}'

## Tests
    cd book-service && mvn test
    cd loan-service && mvn test
