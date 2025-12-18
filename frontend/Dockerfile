# --- Stage 1: Build the React App ---
FROM node:18-alpine AS build
WORKDIR /app

# Copy package.json and install dependencies
COPY package.json package-lock.json ./
RUN npm install -g pnpm && pnpm install

# Copy source code and build
COPY . .
RUN pnpm run build

# --- Stage 2: Serve with Nginx ---
FROM nginx:alpine

EXPOSE 80
CMD ["-g", "daemon off;"]