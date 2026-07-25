FROM eclipse-temurin:17-jdk AS build
WORKDIR /workspace
COPY . .
RUN ./gradlew --no-daemon :server:installDist

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /workspace/server/build/install/server/ /app/
ENV PORT=8080
EXPOSE 8080
ENTRYPOINT ["/app/bin/server"]
