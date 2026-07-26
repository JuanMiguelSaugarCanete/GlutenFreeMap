FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY sg-eureka-server/pom.xml sg-eureka-server/pom.xml
COPY sg-api-gateway/pom.xml sg-api-gateway/pom.xml
COPY sg-restaurant/pom.xml sg-restaurant/pom.xml
COPY sg-submission-processor/pom.xml sg-submission-processor/pom.xml
RUN mvn -pl sg-submission-processor dependency:go-offline -B
COPY sg-submission-processor/src sg-submission-processor/src
RUN mvn -pl sg-submission-processor package -DskipTests -B
FROM eclipse-temurin:21-jre
COPY --from=build /app/sg-submission-processor/target/*.jar app.jar
ENTRYPOINT ["java", "-jar", "/app.jar"]
