# ============================================================
# 码上作业 CodeHive - 后端镜像（多阶段构建）
# 构建上下文：项目根目录 online-homework
#   docker build -f docker/backend/Dockerfile -t codehive-backend .
# ============================================================

# ---------- 构建阶段：Maven + JDK 25 ----------
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /build

# 先复制 pom 拉取依赖，充分利用镜像层缓存
COPY backend/pom.xml ./
RUN mvn -B dependency:go-offline

# 再复制源码进行编译打包
COPY backend/src ./src
RUN mvn -B -DskipTests package

# ---------- 运行阶段：JRE 25 ----------
FROM eclipse-temurin:25-jre
WORKDIR /app
ENV TZ=Asia/Shanghai \
    JAVA_OPTS="-Xms256m -Xmx512m -Dfile.encoding=UTF-8"

COPY --from=build /build/target/homework-server-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]