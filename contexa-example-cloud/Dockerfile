FROM eclipse-temurin:21-jre

RUN groupadd --system appuser \
    && useradd --system --gid appuser --no-create-home appuser

WORKDIR /app

# Build the boot JAR first from the repository root:
#   ./gradlew :contexa-example-cloud:bootJar
COPY --chown=appuser:appuser build/libs/contexa-example-cloud-*.jar /app/app.jar

USER appuser

EXPOSE 8080

HEALTHCHECK --interval=15s --timeout=5s --start-period=60s --retries=5 \
    CMD curl -sf http://127.0.0.1:8080/api/health || exit 1

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
