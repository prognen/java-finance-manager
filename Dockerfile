FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /build
COPY .mvn/ .mvn/
COPY --chmod=755 mvnw ./
COPY pom.xml ./
COPY config/ config/
COPY src/ src/
RUN --mount=type=cache,target=/root/.m2 ./mvnw -B -ntp package

FROM eclipse-temurin:21-jre-alpine AS runtime
WORKDIR /app
RUN addgroup -S finance && adduser -S -G finance finance \
    && mkdir data && chown finance:finance data
COPY --from=build /build/target/finance-manager.jar ./
USER finance
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "finance-manager.jar"]
