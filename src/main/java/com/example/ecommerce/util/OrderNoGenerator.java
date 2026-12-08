package com.example.ecommerce.util;

import org.springframework.stereotype.Component;

import java.security.SecureRandom;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

/**
 * 业务订单号生成器：yyyyMMddHHmmss（14 位）+ 6 位随机数 = 20 位。
 *
 * <p>数据库 uk_order_no 唯一索引作为最终兜底；并发下极小概率重复可由重试或唯一约束拦截。</p>
 */
@Component
public class OrderNoGenerator {

    private static final DateTimeFormatter TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final int RANDOM_BOUND = 1_000_000;

    /**
     * 生成下一个订单号。
     *
     * @return 20 位订单号
     */
    public String next() {
        String timestamp = LocalDateTime.now().format(TIME_FORMATTER);
        String randomPart = String.format(Locale.ROOT, "%06d", RANDOM.nextInt(RANDOM_BOUND));
        return timestamp + randomPart;
    }
}
