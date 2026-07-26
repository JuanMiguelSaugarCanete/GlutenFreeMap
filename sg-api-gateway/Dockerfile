FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY sg-eureka-server/pom.xml sg-eureka-server/pom.xml
COPY sg-api-gateway/pom.xml sg-api-gateway/pom.xml
COPY sg-restaurant/pom.xml sg-restaurant/pom.xml
COPY sg-submission-processor/pom.xml sg-submission-processor/pom.xml
RUN mvn -pl sg-api-gateway dependency:go-offline -B
COPY sg-api-gateway/src sg-api-gateway/src
RUN mvn -pl sg-api-gateway package -DskipTests -B
FROM eclipse-temurin:21-jre
COPY --from=build /app/sg-api-gateway/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
