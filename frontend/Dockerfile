FROM node:22-alpine AS build
WORKDIR /app
ARG PUBLIC_SITE_URL=http://localhost:4321
ENV PUBLIC_SITE_URL=$PUBLIC_SITE_URL
COPY frontend/package*.json ./
RUN npm install
COPY frontend/ ./
RUN npm run build
FROM nginx:1.27-alpine
COPY --from=build /app/dist /usr/share/nginx/html
COPY docs/plantilla-menu-sin-gluten.docx /usr/share/nginx/html/plantilla-menu-sin-gluten.docx
EXPOSE 80
