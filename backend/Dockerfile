FROM docker.io/library/eclipse-temurin:21-jre-noble
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY backend/build/*-runner.jar /app/cloud-clipboard.jar
ENV JAVA_OPTS="-Xmx128m"
VOLUME /data
EXPOSE 8080
CMD ["sh", "-c", "exec java $JAVA_OPTS -jar /app/cloud-clipboard.jar"]
