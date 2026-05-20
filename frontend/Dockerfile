FROM node:18-alpine AS build
WORKDIR /app
COPY package.json package-lock.json* ./
COPY . .
RUN npm install
RUN npm run build

FROM node:18-alpine
WORKDIR /app
COPY --from=build /app/dist ./dist
EXPOSE 3000
CMD ["npx","serve","-s","dist","-l","3000"]
