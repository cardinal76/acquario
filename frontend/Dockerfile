FROM node:22-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npx ng build

FROM nginx:1.27-alpine
ENV BACKEND_URL=http://backend:3000 \
    KEYCLOAK_URL=http://localhost:8085 \
    KEYCLOAK_REALM=acquario \
    KEYCLOAK_CLIENT_ID=acquario-frontend \
    NGINX_ENVSUBST_FILTER=^(BACKEND|KEYCLOAK)_
COPY nginx.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /build/dist/acquario-frontend/browser /usr/share/nginx/html
EXPOSE 80
