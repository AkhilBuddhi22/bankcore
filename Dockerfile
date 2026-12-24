FROM eclipse-temurin:25-jdk AS build

WORKDIR /app

COPY .mvn .mvn
COPY mvnw pom.xml ./

RUN sed -i 's/\r$//' mvnw && chmod +x mvnw

RUN ./mvnw -B -ntp dependency:go-offline

COPY src src

RUN ./mvnw -B -ntp clean package -DskipTests

FROM eclipse-temurin:25-jre

WORKDIR /app

RUN groupadd --system bankcore && \
    useradd --system --gid bankcore bankcore

COPY --from=build --chown=bankcore:bankcore /app/target/bankcore-0.0.1-SNAPSHOT.jar app.jar

USER bankcore

ENV SPRING_PROFILES_ACTIVE=cloud
ENV JAVA_TOOL_OPTIONS="-Xms64m -Xmx256m -XX:+UseSerialGC -XX:ActiveProcessorCount=2"

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]
