FROM node:20-alpine AS build
WORKDIR /app
COPY package*.json ./
RUN npm ci
COPY . .
ENV REACT_APP_USE_MOCK=false
RUN npm run build

# Cần Nginx >= 1.27.3 cho tham số "resolve" trong upstream (nginx.conf)
FROM nginx:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/build /usr/share/nginx/html
EXPOSE 80
