package com.example.ecommerce;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 电商平台后端 API 服务启动类。
 *
 * <p>通过 {@link MapperScan} 扫描全部 MyBatis-Plus Mapper 接口，无需在每个接口上重复添加 @Mapper。</p>
 */
@SpringBootApplication
@MapperScan("com.example.ecommerce.mapper")
public class EcommerceApplication {

    /**
     * 应用入口。
     *
     * @param args 命令行参数
     */
    public static void main(String[] args) {
        SpringApplication.run(EcommerceApplication.class, args);
    }
}
