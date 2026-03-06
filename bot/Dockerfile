FROM eclipse-temurin:25-jdk

WORKDIR /app
RUN mkdir -p logs && chown -R nobody:nogroup logs
USER nobody
COPY target/bot-0.0.1.jar ./app.jar

ENTRYPOINT ["java", "-jar", "app.jar"]
