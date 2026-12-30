# Etape 1 : compiler l'application Angular (Node est dans l'image, rien a installer)
FROM node:22-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
# cache partage : les dependances npm ne sont telechargees qu'une fois
RUN --mount=type=cache,target=/root/.npm npm ci --no-audit --no-fund
COPY . .
RUN npm run build

# Etape 2 : image finale legere, avec nginx et les fichiers compiles seulement
FROM nginx:1.28-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist/vocalibre-frontend/browser /usr/share/nginx/html
EXPOSE 4200
