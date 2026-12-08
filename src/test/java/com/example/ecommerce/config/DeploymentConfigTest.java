package com.example.ecommerce.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 部署配置静态校验：compose / Dockerfile / 环境变量占位符 / 数据库脚本（架构文档 T01、D6）。
 * 这些断言不依赖 Docker 运行时，可离线执行。
 */
@DisplayName("部署配置静态校验")
class DeploymentConfigTest {

    /** 从当前目录向上查找含 pom.xml 的项目根目录，兼容不同 IDE 的 working directory。 */
    static Path projectRoot() {
        Path dir = Path.of(System.getProperty("user.dir")).toAbsolutePath();
        while (dir != null) {
            if (Files.exists(dir.resolve("pom.xml"))) {
                return dir;
            }
            dir = dir.getParent();
        }
        throw new IllegalStateException("无法从 " + System.getProperty("user.dir") + " 向上定位项目根目录");
    }

    private static String read(String relativePath) throws IOException {
        Path file = projectRoot().resolve(relativePath);
        assertTrue(Files.exists(file), "缺少文件：" + relativePath);
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("docker-compose 定义 mysql/redis/app 三服务与健康检查依赖")
    void composeHasThreeServicesWithHealthGates() throws IOException {
        String compose = read("docker-compose.yml");
        assertTrue(compose.contains("  mysql:"));
        assertTrue(compose.contains("  redis:"));
        assertTrue(compose.contains("  app:"));
        assertEquals(2, countOccurrences(compose, "condition: service_healthy"),
                "app 必须等待 mysql 与 redis 均 healthy");
        assertTrue(compose.contains("healthcheck:"));
        assertTrue(compose.contains("restart: unless-stopped"));
    }

    @Test
    @DisplayName("compose 按 01_schema.sql / 02_data.sql 顺序挂载初始化脚本")
    void composeMountsSqlInOrder() throws IOException {
        String compose = read("docker-compose.yml");
        int schemaIndex = compose.indexOf("01_schema.sql");
        int dataIndex = compose.indexOf("02_data.sql");
        assertTrue(schemaIndex > 0 && dataIndex > schemaIndex, "必须先建表后灌数据");
        assertTrue(compose.contains("/docker-entrypoint-initdb.d/"));
        assertTrue(compose.contains("SQL_INIT_MODE: never"), "容器由 MySQL 挂载脚本初始化，应用侧应为 never");
    }

    @Test
    @DisplayName("compose 环境变量键与 application.yml 占位符一致")
    void composeEnvMatchesApplicationPlaceholders() throws IOException {
        String compose = read("docker-compose.yml");
        String appYml = read("src/main/resources/application.yml");
        for (String key : new String[]{
                "PORT", "SPRING_PROFILES_ACTIVE", "SPRING_DATASOURCE_URL",
                "SPRING_DATASOURCE_USERNAME", "SPRING_DATASOURCE_PASSWORD",
                "REDIS_HOST", "REDIS_PORT", "REDIS_PASSWORD", "REDIS_DB",
                "JWT_SECRET", "JWT_EXPIRATION_MS"}) {
            assertTrue(compose.contains(key + ":"), "compose 缺少环境变量 " + key);
        }
        assertTrue(appYml.contains("${PORT:8080}"));
        assertTrue(appYml.contains("${SPRING_DATASOURCE_URL:"));
        assertTrue(appYml.contains("${REDIS_HOST:"));
        assertTrue(appYml.contains("${JWT_SECRET:"));
        assertTrue(appYml.contains("${SQL_INIT_MODE:always}"));
        assertTrue(read("src/main/resources/application-docker.yml").contains("mode: never"));
    }

    @Test
    @DisplayName("compose 将 PORT 映射到容器端口并配置应用健康检查")
    void composeMapsPortAndHealthcheck() throws IOException {
        String compose = read("docker-compose.yml");
        assertTrue(compose.contains("\"${PORT:-8080}:${PORT:-8080}\""), "宿主机/容器端口都应读取 PORT");
        assertTrue(compose.contains("/actuator/health"));
    }

    @Test
    @DisplayName("Dockerfile 多阶段构建、非 root 用户、JAR 路径与 PORT 一致")
    void dockerfileIsMultiStageAndNonRoot() throws IOException {
        String dockerfile = read("Dockerfile");
        assertEquals(2, countOccurrences(dockerfile, "FROM "), "必须多阶段构建");
        assertTrue(dockerfile.contains("AS build"));
        assertTrue(dockerfile.contains("maven:3.9.6-eclipse-temurin-17"));
        assertTrue(dockerfile.contains("eclipse-temurin:17-jre-jammy"));
        assertTrue(dockerfile.contains("USER appuser"), "必须以非 root 用户运行");
        assertTrue(dockerfile.contains("EXPOSE 8080"));
        assertTrue(dockerfile.contains("ENV PORT=8080"), "运行时 PORT 通过 ENV 注入（ARG 为构建期变量）");
        assertTrue(dockerfile.contains("COPY --from=build /build/target/*.jar /app/app.jar"));
        assertTrue(dockerfile.contains("--server.port=${PORT}"));
        assertTrue(dockerfile.contains("-DskipTests"), "构建阶段跳过测试避免依赖测试期环境");
    }

    @Test
    @DisplayName(".env.example 覆盖全部必需环境变量")
    void envExampleIsComplete() throws IOException {
        String env = read(".env.example");
        for (String key : new String[]{
                "PORT=", "SPRING_PROFILES_ACTIVE=", "SPRING_DATASOURCE_URL=",
                "SPRING_DATASOURCE_USERNAME=", "SPRING_DATASOURCE_PASSWORD=", "MYSQL_PORT=",
                "REDIS_HOST=", "REDIS_PORT=", "JWT_SECRET=", "JWT_EXPIRATION_MS=", "SQL_INIT_MODE="}) {
            assertTrue(env.contains(key), ".env.example 缺少 " + key);
        }
    }

    @Test
    @DisplayName("schema.sql 建立 5 张业务表并设置唯一索引")
    void schemaCreatesAllTables() throws IOException {
        String schema = read("src/main/resources/db/schema.sql");
        for (String table : new String[]{"t_user", "t_category", "t_product", "t_order", "t_order_item"}) {
            assertTrue(schema.contains(table), "schema.sql 缺少表 " + table);
        }
        assertTrue(schema.toLowerCase().contains("unique"), "username / order_no 需唯一索引兜底");
    }

    @Test
    @DisplayName("pom.xml 包含 spring-boot-starter-test 测试依赖")
    void pomHasTestDependency() throws IOException {
        String pom = read("pom.xml");
        assertTrue(pom.contains("spring-boot-starter-test"));
        assertTrue(pom.contains("<scope>test</scope>"));
        assertTrue(pom.contains("<release>17</release>") || pom.contains("<java.version>17</java.version>"));
    }

    private static int countOccurrences(String text, String token) {
        int count = 0;
        int index = 0;
        while ((index = text.indexOf(token, index)) >= 0) {
            count++;
            index += token.length();
        }
        return count;
    }
}
