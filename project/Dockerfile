FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /app
COPY backend/pom.xml backend/pom.xml
RUN mvn -f backend/pom.xml dependency:go-offline -B
COPY backend backend
COPY index.html api.js logo.svg ./
COPY assets assets
RUN mvn -f backend/pom.xml package -DskipTests -B
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/backend/target/food-rescue-1.0.0.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=70","-jar","app.jar"]
