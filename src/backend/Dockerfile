# Imagem do backend (Spring Boot).
# Data última atualização: 10/12/2026
#
# Build em duas etapas: a primeira compila o .jar com o JDK e o Maven;
# a segunda só roda o .jar com o JRE, deixando a imagem final menor.

FROM eclipse-temurin:25-jdk AS build
WORKDIR /app

# Copia primeiro só o que define as dependências, para que o download
# delas fique em cache e só se repita quando o pom.xml mudar.
COPY mvnw pom.xml ./
COPY .mvn .mvn
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B

# Agora o código-fonte, que muda com frequência.
COPY src src
# -DskipTests: os testes precisam do PostgreSQL, que não existe durante o build.
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:25-jre
WORKDIR /app

# curl é usado pelo healthcheck do docker-compose (GET /actuator/health).
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/*

RUN useradd --system --no-create-home spring
USER spring

COPY --from=build /app/target/backend-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]