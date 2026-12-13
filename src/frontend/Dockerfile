# Imagem do frontend: compila o React e serve os arquivos com o Nginx.
# Data última atualização: 10/12/2026

FROM node:24-alpine AS build
WORKDIR /app

# Não instala o hook de pre-commit (Husky): dentro da imagem não há git.
ENV HUSKY=0

# Dependências primeiro, para o npm ci ficar em cache.
COPY package.json package-lock.json ./
RUN npm ci

# Código-fonte e build.
COPY . .
RUN npm run build

FROM nginx:alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80