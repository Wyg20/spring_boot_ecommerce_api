package com.example.ecommerce.config;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 种子数据校验：直接从 db/data.sql 读取 admin 的 BCrypt 串并验证可匹配 admin123，
 * 避免"工程师声称已校验"但实际不可登录的情况。
 */
@DisplayName("种子数据 admin 口令")
class SeedDataTest {

    private static final Pattern ADMIN_HASH = Pattern.compile(
            "VALUES\\s*\\(\\s*1\\s*,\\s*'admin'\\s*,\\s*'(\\$2[aby]\\$\\d+\\$[^']+)'");

    @Test
    @DisplayName("data.sql 中 admin 的 BCrypt 串确实对应明文 admin123")
    void adminSeedPasswordIsAdmin123() throws IOException {
        Path dataSql = DeploymentConfigTest.projectRoot()
                .resolve("src/main/resources/db/data.sql");
        assertTrue(Files.exists(dataSql), "data.sql 必须存在");
        String sql = Files.readString(dataSql, StandardCharsets.UTF_8);

        Matcher matcher = ADMIN_HASH.matcher(sql);
        assertTrue(matcher.find(), "data.sql 中应存在 id=1 / username=admin 的种子记录");
        String encoded = matcher.group(1);
        assertEquals(60, encoded.length(), "BCrypt 密文应为 60 字符");

        BCryptPasswordEncoder encoder = new BCryptPasswordEncoder(10);
        assertTrue(encoder.matches("admin123", encoded),
                "种子 BCrypt 串必须能被 admin123 匹配，否则后台无法登录");
        assertFalse(encoder.matches("wrong-password", encoded));
        assertFalse(sql.contains("'admin123'"), "种子脚本禁止出现明文口令");
    }

    @Test
    @DisplayName("种子数据含 4 个分类与 10 个上架商品")
    void seedDataHasCategoriesAndProducts() throws IOException {
        Path dataSql = DeploymentConfigTest.projectRoot()
                .resolve("src/main/resources/db/data.sql");
        String sql = Files.readString(dataSql, StandardCharsets.UTF_8);
        assertTrue(sql.contains("'数码电子'") && sql.contains("'图书文娱'"));
        long productRows = sql.lines()
                .filter(line -> line.trim().startsWith("(") && line.contains("https://example.com/images/"))
                .count();
        assertEquals(10L, productRows, "应预置 10 个示例商品");
    }
}
