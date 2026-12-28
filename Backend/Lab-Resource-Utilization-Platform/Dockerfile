FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /app
# Google Cloud's documented Maven Central mirror avoids transient shared Central rate limits.
COPY pom.xml maven-render-settings.xml ./
COPY src src
RUN mvn -B -ntp -C -s maven-render-settings.xml -DskipTests package

FROM eclipse-temurin:17-jre-jammy
WORKDIR /app
RUN useradd --system --uid 10001 labgrid
COPY --from=build /app/target/*.jar app.jar
USER 10001
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["java","-XX:MaxRAMPercentage=60","-XX:InitialRAMPercentage=15","-XX:ActiveProcessorCount=2","-XX:+ExitOnOutOfMemoryError","-jar","/app/app.jar"]
