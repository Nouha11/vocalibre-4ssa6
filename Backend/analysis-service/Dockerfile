# Etape 1 : telecharger le moteur de reconnaissance vocale (sherpa-onnx) et ses modeles FR et EN.
# Cette etape reste dans le cache de Docker : modifier le code Java ne relance pas le telechargement.
FROM maven:3.9-eclipse-temurin-17 AS telechargement
WORKDIR /t
ARG TARGETARCH=amd64
ARG DEPOT=https://github.com/k2-fsa/sherpa-onnx/releases/download
# bibliotheque native : PC classique (amd64) ou Mac recent (arm64)
RUN ARCH=$([ "$TARGETARCH" = "arm64" ] && echo aarch64 || echo x64) \
 && curl -fsSL --retry 5 --retry-all-errors -o lib.jar "$DEPOT/v2.0.4/sherpa-onnx-native-lib-linux-$ARCH-2.0.4.jar"
# modeles de langue (57 Mo chacun)
RUN curl -fsSL --retry 5 --retry-all-errors -o fr.tar.bz2 "$DEPOT/asr-models/sherpa-onnx-streaming-zipformer-fr-kroko-2025-08-06.tar.bz2"
RUN curl -fsSL --retry 5 --retry-all-errors -o en.tar.bz2 "$DEPOT/asr-models/sherpa-onnx-streaming-zipformer-en-kroko-2025-08-06.tar.bz2"

# Etape 2 : decompresser (alpine : 4 Mo, sait lire les .tar.bz2)
FROM alpine:3.22 AS moteur
WORKDIR /moteur
COPY --from=telechargement /t /t
RUN mkdir -p lib modeles/fr modeles/en \
 && unzip -q -j /t/lib.jar "*.so" -d lib \
 && tar xjf /t/fr.tar.bz2 -C modeles/fr --strip-components=1 \
 && tar xjf /t/en.tar.bz2 -C modeles/en --strip-components=1 \
 && rm -r modeles/*/test_wavs

# Etape 3 : compiler le projet et generer le .jar (Maven est dans l'image, rien a installer)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
COPY libs ./libs
COPY src ./src
# cache partage : les dependances Maven ne sont telechargees qu'une fois
RUN --mount=type=cache,target=/root/.m2,sharing=locked mvn -B -ntp -DskipTests package

# Etape 4 : image finale, avec Java 17, le moteur vocal et le .jar
FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=moteur /moteur /opt/moteur-vocal
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8083
ENTRYPOINT ["java", "-Dsherpa_onnx.native.path=/opt/moteur-vocal/lib", "-jar", "app.jar"]
