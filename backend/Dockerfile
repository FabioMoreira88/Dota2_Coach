# Imagem de produção da API (Spring Boot, Java 21).
# Construa na pasta backend:  docker build -t dota2coach-api .
FROM eclipse-temurin:21-jdk AS build
WORKDIR /src
# Baixa as dependências antes de copiar o código, para o cache do Docker reaproveitar essa etapa.
COPY .mvn .mvn
COPY mvnw pom.xml ./
COPY core/pom.xml core/
COPY gsi/pom.xml gsi/
COPY collector/pom.xml collector/
COPY analysis/pom.xml analysis/
COPY coach-ai/pom.xml coach-ai/
COPY api/pom.xml api/
COPY recorder-app/pom.xml recorder-app/
RUN chmod +x mvnw && ./mvnw -B -q -pl api -am dependency:go-offline -DexcludeReactor=true || true
COPY . .
RUN ./mvnw -B -q -pl api -am package -DskipTests \
    && cp api/target/api-*-SNAPSHOT.jar /app.jar

FROM eclipse-temurin:21-jre
RUN groupadd --system app && useradd --system --gid app --home /app app \
    && mkdir -p /data/gsi && chown app:app /data/gsi
WORKDIR /app
COPY --from=build /app.jar app.jar
USER app
# Gravações das partidas enviadas pelo app de gravação (volume no docker compose).
ENV DOTA2COACH_JOBS_GSIDIR=/data/gsi \
    JAVA_TOOL_OPTIONS="-XX:MaxRAMPercentage=70"
VOLUME /data/gsi
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
