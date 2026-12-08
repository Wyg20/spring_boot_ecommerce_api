package com.example.ecommerce.config;

import io.swagger.v3.oas.models.Components;
import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.security.SecurityRequirement;
import io.swagger.v3.oas.models.security.SecurityScheme;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * OpenAPI 配置：声明 Bearer JWT 鉴权方案，Swagger UI 可通过 Authorize 按钮填写 Token。
 */
@Configuration
public class OpenApiConfig {

    /** Bearer 鉴权方案名称，与 SecurityRequirement 中一致。 */
    public static final String SECURITY_SCHEME_NAME = "bearerAuth";

    /**
     * 构造 OpenAPI 文档定义。
     *
     * @return OpenAPI 对象
     */
    @Bean
    public OpenAPI openAPI() {
        SecurityScheme bearerAuth = new SecurityScheme()
                .name(SECURITY_SCHEME_NAME)
                .type(SecurityScheme.Type.HTTP)
                .scheme("bearer")
                .bearerFormat("JWT")
                .description("在登录接口获取 token 后填入此处（无需输入 Bearer 前缀）");

        return new OpenAPI()
                .info(new Info()
                        .title("电商平台后端 API")
                        .version("1.0.0")
                        .description("注册登录 → 商品浏览 → 购物车 → 下单支付 → 后台管理的完整电商链路接口"))
                .components(new Components().addSecuritySchemes(SECURITY_SCHEME_NAME, bearerAuth))
                .addSecurityItem(new SecurityRequirement().addList(SECURITY_SCHEME_NAME));
    }
}
