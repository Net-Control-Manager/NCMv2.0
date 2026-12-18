FROM eclipse-temurin:25.0.5.1_2-jdk-noble@sha256:0538ad255ad3893e3598b0b46f0314ae258481d483428c28f0ec3743602ac210 AS build
# The Maven wrapper needs unzip to unpack the pinned Maven distribution.
RUN apt-get update && apt-get install -y --no-install-recommends unzip && rm -rf /var/lib/apt/lists/*
WORKDIR /build
COPY .mvn .mvn
COPY mvnw .
COPY backend backend
# Tests run in CI, not here: they need Docker themselves.
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp -f backend/pom.xml package -DskipTests

FROM eclipse-temurin:25.0.5.1_2-jre-noble@sha256:4d4dcd22a86e89648ddee73ca484ae307df38d26c33a7475fe0b0458d2da2c0e
RUN useradd --system --uid 10001 ncm
COPY --from=build /build/backend/target/ncm-backend-*.jar /app/ncm-backend.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/ncm-backend.jar"]
