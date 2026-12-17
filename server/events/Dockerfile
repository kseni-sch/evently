FROM gradle:9.9.2-jdk25 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon :app:bootJar :events:bootJar :collector:bootJar

FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
COPY --from=build /workspace/events/build/libs/events.jar app.jar
USER 65534:65534
EXPOSE 9090
ENTRYPOINT ["java", "-jar", "app.jar"]
