# ===== 阶段一：使用 Maven 与 JDK 17 编译打包 =====
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /build
COPY pom.xml ./
# 先单独复制 pom 以复用依赖下载层
RUN mvn -B -f pom.xml dependency:go-offline
COPY src ./src
RUN mvn -B -DskipTests clean package

# ===== 阶段二：精简运行镜像，非 root 用户运行 =====
FROM eclipse-temurin:17-jre-jammy
# 安装 curl 供容器健康检查使用
RUN apt-get update \
    && apt-get install -y --no-install-recommends curl \
    && rm -rf /var/lib/apt/lists/* \
    && groupadd --system appgroup \
    && useradd --system --gid appgroup --create-home appuser

WORKDIR /app
COPY --from=build /build/target/*.jar /app/app.jar
RUN chown -R appuser:appgroup /app

USER appuser
ENV PORT=8080
EXPOSE 8080
# PORT 由环境变量注入，默认 8080，与 application.yml 的 server.port 占位符一致
ENTRYPOINT ["sh", "-c", "exec java -jar /app/app.jar --server.port=${PORT}"]
