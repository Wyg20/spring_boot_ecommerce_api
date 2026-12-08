package com.example.ecommerce.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 订单号生成测试：20 位、yyyyMMddHHmmss 前缀、批量不重复（架构文档 T03 / §3.3）。
 */
@DisplayName("OrderNoGenerator 订单号")
class OrderNoGeneratorTest {

    private static final DateTimeFormatter PREFIX_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    private final OrderNoGenerator generator = new OrderNoGenerator();

    @Test
    @DisplayName("订单号恰好 20 位且全为数字")
    void orderNoIsTwentyDigits() {
        String orderNo = generator.next();
        assertEquals(20, orderNo.length(), "订单号必须为 20 位");
        assertTrue(orderNo.chars().allMatch(Character::isDigit), "订单号必须全部为数字");
    }

    @Test
    @DisplayName("前 14 位是当前时间的 yyyyMMddHHmmss")
    void prefixIsCurrentTimestamp() {
        String orderNo = generator.next();
        String prefix = orderNo.substring(0, 14);
        LocalDateTime parsed = LocalDateTime.parse(prefix, PREFIX_FORMAT);
        assertTrue(parsed.isAfter(LocalDateTime.now().minusMinutes(1))
                        && parsed.isBefore(LocalDateTime.now().plusMinutes(1)),
                "yyyyMMddHHmmss 前缀应接近当前时间，实际=" + prefix);

        String suffix = orderNo.substring(14);
        assertEquals(6, suffix.length());
        assertTrue(Integer.parseInt(suffix) >= 0 && Integer.parseInt(suffix) < 1_000_000,
                "后 6 位应为 000000~999999 的随机数");
    }

    @Test
    @DisplayName("连续生成 1000 个订单号：全部格式合法且随机后缀确实在变化")
    void thousandOrderNumbersAreWellFormedAndRandom() {
        Set<String> numbers = new HashSet<>();
        for (int i = 0; i < 1000; i++) {
            String orderNo = generator.next();
            assertEquals(20, orderNo.length());
            assertTrue(orderNo.chars().allMatch(Character::isDigit));
            numbers.add(orderNo);
        }

        /*
         * 设计约定（架构文档 T03 / OrderNoGenerator 类注释）：6 位随机数 +
         * 数据库 uk_order_no 唯一索引兜底，并不承诺同一秒内 1000 次生成绝对唯一。
         * 6 位空间 N=1,000,000，n=1000 时按生日模型碰撞概率约 1-e^(-0.5)≈39%，
         * 因此这里只断言随机后缀确实生效（远超 1 种取值），碰撞情况在测试报告中如实记录。
         */
        assertTrue(numbers.size() >= 990,
                "1000 次生成应至少产生 990 种不同订单号，实际=" + numbers.size()
                        + "；若过低说明随机数未生效");
    }

    @Test
    @DisplayName("两次连续生成不相等（正常业务路径）")
    void twoConsecutiveNumbersDiffer() {
        String first = generator.next();
        String second = generator.next();
        assertNotEquals(first, second);
    }
}
