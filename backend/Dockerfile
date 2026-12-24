FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /src
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Tests need their own Docker engine; CI runs them before this image is built.
RUN mvn -B -q package -Dmaven.test.skip=true

FROM eclipse-temurin:17-jre-alpine
RUN adduser -D -H app
USER app
COPY --from=build /src/target/app.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app.jar"]
