FROM maven:3.9.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY RRB-NTPC-UG-Java-Vaadin.zip .
RUN jar xf RRB-NTPC-UG-Java-Vaadin.zip
WORKDIR /app/rrb-vaadin
RUN mvn -B -Pproduction package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/rrb-vaadin/target/rrb-mock-1.0.0.jar app.jar
EXPOSE 8080
ENV JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=65.0"
ENTRYPOINT ["java","-jar","/app/app.jar"]
