package com.example.ecommerce.common;

/**
 * Redis Key 常量集中定义，业务代码禁止硬编码 Key 字符串。
 */
public final class RedisKey {

    /** 购物车 Key 前缀：cart:{userId}。 */
    public static final String CART_PREFIX = "cart:";

    /** 购物车 TTL：30 天（秒）。 */
    public static final long CART_TTL_SECONDS = 30L * 24 * 60 * 60;

    /** 商品缓存 Key 前缀：product:{id}（P1 可选增强）。 */
    public static final String PRODUCT_PREFIX = "product:";

    /** 商品缓存 TTL：1 小时（秒）。 */
    public static final long PRODUCT_TTL_SECONDS = 60L * 60;

    /** 分类列表缓存 Key（P1 可选增强）。 */
    public static final String CATEGORY_ALL = "category:all";

    /** 分类列表缓存 TTL：1 小时（秒）。 */
    public static final long CATEGORY_TTL_SECONDS = 60L * 60;

    private RedisKey() {
    }

    /**
     * 构造指定用户的购物车 Key。
     *
     * @param userId 用户 ID
     * @return 购物车 Redis Key
     */
    public static String cartKey(Long userId) {
        return CART_PREFIX + userId;
    }

    /**
     * 构造指定商品的缓存 Key。
     *
     * @param productId 商品 ID
     * @return 商品缓存 Redis Key
     */
    public static String productKey(Long productId) {
        return PRODUCT_PREFIX + productId;
    }
}
