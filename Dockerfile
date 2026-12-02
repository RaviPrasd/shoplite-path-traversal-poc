FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml .
RUN mvn -q -B dependency:go-offline
COPY src ./src
RUN mvn -q -B package -DskipTests

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/shoplite-demo.jar app.jar
COPY data ./data
RUN useradd -r -u 10001 shoplite && chown -R shoplite /app
USER shoplite
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
