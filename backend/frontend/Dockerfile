# Frontend build + serve with nginx
FROM node:18 AS build
WORKDIR /app/frontend

# copy package files and install
COPY frontend/package*.json ./
COPY frontend/package-lock.json* ./

COPY frontend/ ./
RUN npm install && npm run build

FROM nginx:alpine
COPY --from=build /app/frontend/dist /usr/share/nginx/html
COPY frontend/nginx.conf /etc/nginx/conf.d/default.conf
EXPOSE 80
CMD ["nginx", "-g", "daemon off;"]
