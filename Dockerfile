FROM node:24-bookworm-slim AS frontend
WORKDIR /src/frontend
COPY unigig-frontend/package*.json ./
RUN npm ci
COPY unigig-frontend/ ./
RUN npm run build

FROM eclipse-temurin:25-jdk-noble AS backend
WORKDIR /src/backend
COPY unigig-backend/ ./
RUN chmod +x mvnw && ./mvnw -B -DskipTests package

FROM caddy:2 AS webserver
FROM eclipse-temurin:25-jre-noble
WORKDIR /app
COPY --from=webserver /usr/bin/caddy /usr/bin/caddy
COPY --from=backend /src/backend/target/*.jar /app/app.jar
COPY --from=frontend /src/frontend/dist/unigig-frontend/browser/ /app/web/
COPY deploy/Caddyfile /app/Caddyfile
COPY deploy/start.sh /app/start.sh
CMD ["sh", "/app/start.sh"]
