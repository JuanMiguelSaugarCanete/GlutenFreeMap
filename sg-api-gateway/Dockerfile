FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY sg-api-gateway/pom.xml sg-api-gateway/pom.xml
RUN mvn -pl sg-api-gateway dependency:go-offline -B
COPY sg-api-gateway/src sg-api-gateway/src
RUN mvn -pl sg-api-gateway package -DskipTests -B
FROM eclipse-temurin:21-jre
COPY --from=build /app/sg-api-gateway/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
