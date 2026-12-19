FROM eclipse-temurin:17-jre
WORKDIR /app
COPY target/client-service.jar app.jar
ENTRYPOINT ["java", "-Xmx256m", "-jar", "/app/app.jar"]
