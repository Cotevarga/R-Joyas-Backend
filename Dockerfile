FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
COPY docs ./docs
COPY Fotos ./Fotos
RUN mvn -B package

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/r-joyas-backend-1.0.0.jar ./app.jar
COPY --from=build /app/docs ./docs
COPY --from=build /app/Fotos ./Fotos
ENV APP_DOCS_DIR=/app/docs \
    APP_FOTOS_DIR=/app/Fotos \
    SPRING_DATASOURCE_URL="jdbc:h2:file:/app/data/rjoyas;MODE=MySQL;DATABASE_TO_LOWER=TRUE"
VOLUME ["/app/data"]
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
