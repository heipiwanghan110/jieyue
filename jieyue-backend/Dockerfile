FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
COPY target/order-commission-system-0.1.0-SNAPSHOT.jar app.jar
RUN mkdir -p /data/uploads
ENV JAVA_OPTS=""
EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
