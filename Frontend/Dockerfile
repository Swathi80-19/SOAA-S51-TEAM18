# Stage 1: Build React application
FROM node:20-alpine AS build

WORKDIR /app

# Copy package files
COPY package*.json ./

# Install dependencies using the lockfile
RUN npm ci

# Copy application source code
COPY . .

# Build Vite application
RUN npm run build


# Stage 2: Serve application using Nginx
FROM nginx:alpine

# Gateway running on the host; override when using a container network
ENV API_GATEWAY_URL=http://host.docker.internal:8000

# Configure React routes and forward API requests to the gateway
COPY nginx.conf.template /etc/nginx/templates/default.conf.template

# Copy React build files to Nginx
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80

CMD ["nginx", "-g", "daemon off;"]
