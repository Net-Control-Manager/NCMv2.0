FROM node:26.15.0-alpine AS build
WORKDIR /build
COPY frontend/package.json frontend/package-lock.json frontend/.npmrc ./
RUN npm ci
COPY frontend .
RUN npm run build

# Runs as a non-root user, so it listens on 8080 and 8443 instead of 80 and 443.
FROM nginxinc/nginx-unprivileged:1.30.6-alpine
COPY docker/nginx/ncm.conf.template /etc/nginx/templates/default.conf.template
COPY --from=build /build/dist /usr/share/nginx/html
EXPOSE 8080 8443
