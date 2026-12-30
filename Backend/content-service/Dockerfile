# Etape 1 : compiler le projet et generer le .jar (Gradle est dans l'image, rien a installer)
FROM gradle:9-jdk17 AS build
WORKDIR /build
COPY build.gradle settings.gradle ./
COPY src ./src
# cache partage : les dependances Gradle ne sont telechargees qu'une fois
RUN --mount=type=cache,target=/home/gradle/.gradle,sharing=locked gradle bootJar --no-daemon

# Etape 2 : image finale legere, avec Java 17 et le .jar seulement
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/build/libs/*.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar"]
