FROM eclipse-temurin:25.0.5.1_2-jdk-noble AS build
# The Maven wrapper needs unzip to unpack the pinned Maven distribution.
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /build
COPY .mvn .mvn
COPY mvnw .
COPY backend backend
# Tests run in CI, not here: they need Docker themselves.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -f backend/pom.xml package -DskipTests

FROM eclipse-temurin:25.0.5.1_2-jre-noble
RUN useradd --system --uid 10001 ncm
COPY --from=build /build/backend/target/ncm-backend-*.jar /app/ncm-backend.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/ncm-backend.jar"]
