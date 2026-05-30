# Backend multi-stage Dockerfile
# Build with Maven, run on Temurin JRE 8

FROM maven:3.8.8-eclipse-temurin-8 AS build
WORKDIR /workspace

# copy maven wrapper and pom first to leverage build cache
COPY pom.xml ./
COPY mvnw mvnw.cmd ./
COPY .mvn .mvn

# copy source
COPY src ./src

# run package (skip tests for faster build)
RUN mvn -B -DskipTests package

# Runtime image
FROM eclipse-temurin:8-jre
WORKDIR /app

# copy jar from build stage
COPY --from=build /workspace/target/*.jar ./app.jar

# Default to H2 for local dev, but can be overridden in docker-compose for Postgres
ENV SPRING_PROFILES_ACTIVE=prod
ENV SPRING_DATASOURCE_URL=jdbc:h2:mem:recipefinder;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE
ENV SPRING_DATASOURCE_USERNAME=sa
ENV SPRING_DATASOURCE_PASSWORD=
ENV SPRING_DATASOURCE_DRIVER=org.h2.Driver
ENV SPRING_JPA_DATABASE_PLATFORM=org.hibernate.dialect.H2Dialect

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
