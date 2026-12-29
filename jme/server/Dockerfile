FROM eclipse-temurin:21-jre
WORKDIR /app
COPY build/install/server/ ./
ENV PORT=8080
ENV KOMARO_DB=/data/komaro.db
EXPOSE 8080
VOLUME ["/data"]
CMD ["bin/server"]
