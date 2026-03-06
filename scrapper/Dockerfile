FROM eclipse-temurin:25-jdk

WORKDIR /app
USER nobody
COPY target/scrapper-0.0.1.jar ./app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
