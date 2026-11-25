FROM registry.access.redhat.com/ubi10/openjdk-25:1.24 AS build

# The image's default user (185) can write neither its home (Maven repository) nor /app
USER root
WORKDIR /app

# Single step: the benchmark always builds with --no-cache, and dependency:go-offline cannot resolve the
# os-detected classifier that Netty's native transport POMs reference
COPY pom.xml .
COPY src ./src
RUN mvn -B -q package -DskipTests

FROM registry.access.redhat.com/ubi10/openjdk-25-runtime:1.24

COPY --from=build /app/target/quarkus-app/lib/ /deployments/lib/
COPY --from=build /app/target/quarkus-app/*.jar /deployments/
COPY --from=build /app/target/quarkus-app/app/ /deployments/app/
COPY --from=build /app/target/quarkus-app/quarkus/ /deployments/quarkus/

ENV JAVA_APP_JAR="/deployments/quarkus-run.jar"

ENTRYPOINT [ "/opt/jboss/container/java/run/run-java.sh" ]
