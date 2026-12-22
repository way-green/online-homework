# ============================================================
# 码上作业 CodeHive - 前端镜像（Node 构建 + Nginx 托管）
# 构建上下文：项目根目录 online-homework
#   docker build -f frontend/Dockerfile -t codehive-frontend .
# ============================================================

# ---------- 构建阶段：Node 24 构建 Vue 3 静态资源 ----------
FROM node:24-alpine AS build
WORKDIR /build

COPY frontend/package.json frontend/package-lock.json ./
RUN npm ci --no-audit --no-fund

COPY frontend/ ./
RUN npm run build

# ---------- 运行阶段：Nginx 提供静态资源并反向代理 /api ----------
FROM nginx:1.27-alpine
ENV TZ=Asia/Shanghai

COPY docker/nginx/nginx.conf /etc/nginx/conf.d/default.conf
COPY --from=build /build/dist /usr/share/nginx/html

EXPOSE 80
HEALTHCHECK --interval=30s --timeout=3s --start-period=5s --retries=3 \
  CMD wget -qO- http://127.0.0.1/ >/dev/null || exit 1
CMD ["nginx", "-g", "daemon off;"]