# Build stage: produce the fat jar (see build.gradle.kts `shadowJar`).
FROM eclipse-temurin:25-jdk AS build
WORKDIR /build
COPY . .
RUN ./gradlew --no-daemon shadowJar

# Runtime: run the fat jar on a slim JRE.
FROM eclipse-temurin:25-jre
WORKDIR /app
COPY --from=build /build/build/libs/valheim-valheim.jar /app/valheim-valheim.jar

# The valheim token is injected as a secret at run time, never baked into the image.
ENTRYPOINT ["java", "-jar", "/app/valheim-valheim.jar"]
