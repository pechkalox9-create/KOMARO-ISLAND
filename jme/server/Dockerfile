FROM gradle:9.8.2-jdk21 AS build
WORKDIR /workspace
COPY . .
RUN gradle --no-daemon installDist

FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /workspace/build/install/server/ ./
RUN mkdir -p /data
ENV PORT=8080
ENV KOMARO_DB=/data/komaro.db
EXPOSE 8080
VOLUME ["/data"]
CMD ["bin/server"]
