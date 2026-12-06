# ---------- 1ª etapa: gera o build de produção do Angular ----------
FROM node:22-alpine AS build
WORKDIR /app

COPY package*.json ./
RUN npm install

COPY . .
RUN npm run build

# ---------- 2ª etapa: serve os arquivos com nginx ----------
FROM nginx:1.27-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist/vagas-temporada-web/browser /usr/share/nginx/html

EXPOSE 80
