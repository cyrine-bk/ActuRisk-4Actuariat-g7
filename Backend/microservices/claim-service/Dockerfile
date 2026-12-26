# Image Docker du claim-service (atelier "Micro Service avec Docker")
# Prerequis : generer le jar avec   mvn clean install -DskipTests
FROM eclipse-temurin:17
EXPOSE 8083
EXPOSE 8093
ADD target/claim-service-0.0.1-SNAPSHOT.jar claim-service.jar
ENTRYPOINT ["java", "-jar", "claim-service.jar"]
