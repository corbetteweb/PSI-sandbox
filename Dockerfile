FROM eclipse-temurin:25-jdk AS build
WORKDIR /workspace

# The wrapper downloads and unpacks its pinned Maven distribution itself.
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl unzip \
    && rm -rf /var/lib/apt/lists/*

# Resolve Maven before copying sources so the pinned distribution lands in its
# own layer and is not re-downloaded on every source change. chmod guards
# against build contexts that do not carry the executable bit.
COPY .mvn .mvn
COPY mvnw .
RUN chmod +x mvnw && ./mvnw --version

COPY pom.xml .
COPY src src
RUN ./mvnw --batch-mode -DskipTests package

FROM eclipse-temurin:25-jre
RUN useradd --system --no-create-home --shell /usr/sbin/nologin appuser
WORKDIR /app
COPY --from=build /workspace/target/*.jar app.jar
RUN chown appuser:appuser app.jar
USER appuser
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
