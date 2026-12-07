FROM node:22.14.0-alpine3.21 AS build

WORKDIR /frontend
COPY package.json package-lock.json ./
RUN npm ci --no-audit --no-fund
COPY . .
RUN npm run build -- --configuration production

FROM nginxinc/nginx-unprivileged:1.27.5-alpine
COPY nginx.conf /etc/nginx/nginx.conf
COPY --from=build /frontend/dist/frontend/browser /usr/share/nginx/html
EXPOSE 8080
