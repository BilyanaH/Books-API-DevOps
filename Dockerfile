FROM eclipse-temurin:25-jdk AS build
WORKDIR /app
COPY .mvn .mvn
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw -B dependency:go-offline
COPY src src
RUN ./mvnw -B clean package -DskipTests


FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN apk upgrade --no-cache && adduser -S -u 10001 appuser
COPY --from=build /app/target/*.jar app.jar
COPY covers covers
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]