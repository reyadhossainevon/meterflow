FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace
COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN chmod +x mvnw && ./mvnw dependency:go-offline -B
COPY src/ src/
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S meterflow && adduser -S meterflow -G meterflow
COPY --from=build /workspace/target/*.jar app.jar
USER meterflow
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
