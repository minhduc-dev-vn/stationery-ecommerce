FROM node:22-bookworm-slim

WORKDIR /app

ARG VITE_BACKEND_URL=http://localhost:8080

COPY ./package*.json ./

RUN npm ci --no-audit --no-fund

COPY . .

RUN npm run build

EXPOSE 5173

CMD [ "npm", "run", "preview", "--", "--port", "5173", "--host", "0.0.0.0" ]
