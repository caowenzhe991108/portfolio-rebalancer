# ---- 构建阶段：Node 打包静态资源 ----
FROM node:20-alpine AS build
WORKDIR /app

# 可选：通过构建参数指定 npm 镜像源（国内加速），默认官方源
ARG NPM_REGISTRY=https://registry.npmjs.org
COPY package.json ./
RUN npm config set registry "$NPM_REGISTRY" \
    && npm install --no-audit --no-fund

COPY . .
RUN npm run build

# ---- 运行阶段：Nginx 托管静态资源 + 反向代理 /api ----
FROM nginx:1.27-alpine

COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /app/dist /usr/share/nginx/html

EXPOSE 80
