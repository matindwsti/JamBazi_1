FROM eclipse-temurin:21-jre-alpine

RUN addgroup -S jambazi && adduser -S jambazi -G jambazi
WORKDIR /app

COPY jambazi-relay-server.jar /app/jambazi-relay-server.jar
RUN chown -R jambazi:jambazi /app

USER jambazi

ENV RELAY_HOST=0.0.0.0 \
    RELAY_PORT=7443 \
    RELAY_MAX_ROOMS=256

EXPOSE 7443

ENTRYPOINT ["java", "-Xmx256m", "-jar", "/app/jambazi-relay-server.jar"]
