FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /work
COPY pom.xml .
COPY src src
RUN mvn -B -ntp clean verify
FROM eclipse-temurin:21-jre
COPY --from=build /work/target/pilot-1.0.0.jar /pilot.jar
USER 10001
ENTRYPOINT ["java","-jar","/pilot.jar"]
