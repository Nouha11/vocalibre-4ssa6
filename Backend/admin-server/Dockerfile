# Etape 1 : compiler le projet et generer le .jar (Maven est dans l'image, rien a installer)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY src ./src
# cache partage : les dependances Maven ne sont telechargees qu'une fois
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -DskipTests package

# Etape 2 : image finale legere, avec Java 17 et le .jar seulement
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8088
ENTRYPOINT ["java", "-jar", "app.jar"]
