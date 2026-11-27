# Image du backend Spring Boot.
# Le JAR est construit avant par Maven (mvn package / pipeline Jenkins) : target/backend.jar
FROM eclipse-temurin:21-jre

WORKDIR /app
COPY target/backend.jar app.jar

EXPOSE 8089
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
