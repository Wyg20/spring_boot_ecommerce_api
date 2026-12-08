package com.example.ecommerce.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Swagger Bearer 鉴权声明验证（架构文档 T02 / §1.1 D2）。
 */
@DisplayName("OpenApiConfig Bearer 鉴权")
class OpenApiConfigTest {

    @Test
    @DisplayName("声明 bearerAuth SecurityScheme 并作为全局 SecurityRequirement")
    void declaresBearerAuth() {
        OpenAPI openAPI = new OpenApiConfig().openAPI();

        assertNotNull(openAPI.getComponents());
        SecurityScheme scheme = openAPI.getComponents().getSecuritySchemes()
                .get(OpenApiConfig.SECURITY_SCHEME_NAME);
        assertNotNull(scheme, "必须声明名为 bearerAuth 的 SecurityScheme");
        assertEquals("bearerAuth", OpenApiConfig.SECURITY_SCHEME_NAME);
        assertEquals(SecurityScheme.Type.HTTP, scheme.getType());
        assertEquals("bearer", scheme.getScheme());
        assertEquals("JWT", scheme.getBearerFormat());
        assertNotNull(openAPI.getSecurity());
        assertTrue(openAPI.getSecurity().stream()
                .anyMatch(requirement -> requirement.containsKey(OpenApiConfig.SECURITY_SCHEME_NAME)),
                "应设置为全局 SecurityRequirement，Swagger UI 才能出现 Authorize 按钮");
    }
}
