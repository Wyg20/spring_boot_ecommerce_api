# 电商平台后端 API 服务

基于 **Spring Boot 3.2.5 + MyBatis-Plus 3.5.5 + MySQL 8 + Redis 7 + JWT** 的单体后端服务，覆盖「注册登录 → 商品浏览 → 购物车 → 下单支付 → 后台管理」完整电商核心链路，共 25 个 RESTful API。

---

## 1. 技术栈与目录

| 领域 | 选型 |
| --- | --- |
| JDK / 框架 | Java 17 / Spring Boot 3.2.5 |
| 持久层 | MyBatis-Plus 3.5.5（零 XML，原子 SQL 用注解） |
| 数据库 | MySQL 8（业务数据）+ Redis 7（购物车 Hash） |
| 安全 | Spring Security 6 + jjwt 0.12.5（HS256，BCrypt 密码） |
| 文档 / 监控 | springdoc 2.3.0（Swagger UI）+ Actuator |
| 构建 / 部署 | Maven 3 / 多阶段 Dockerfile / docker-compose |

代码结构：`controller → service → mapper → MySQL / Redis`，横切逻辑位于 `common`、`config`、`security`。

---

## 2. 本地启动

### 2.1 准备依赖服务

```bash
# 本机已有 MySQL 8 与 Redis 时使用；也可用 docker-compose 只起依赖：
docker compose up -d mysql redis
```

MySQL 需创建数据库 `ecommerce`，字符集 `utf8mb4`。应用首次启动会由 `db/schema.sql` 与 `db/data.sql` 自动建表并灌入种子数据（`spring.sql.init.mode=always`）。

### 2.2 配置环境变量

```bash
cp .env.example .env
# 按本地实际情况修改数据源、Redis 与 JWT_SECRET
```

关键变量见 [§5 环境变量表](#5-环境变量表)。

### 2.3 编译运行

```bash
mvn -DskipTests package
java -jar target/spring_boot_ecommerce_api-1.0.0.jar
```

或：

```bash
mvn spring-boot:run
```

### 2.4 Docker Compose 一键启动

```bash
cp .env.example .env
# 容器环境建议：SPRING_PROFILES_ACTIVE=docker，JWT_SECRET 换成 32 字符以上随机串
docker compose up -d --build
docker compose logs -f app
```

Compose 会拉起 `mysql`、`redis`、`app` 三个服务，依赖服务健康后才启动应用；MySQL 首次启动挂载 `db/schema.sql`、`db/data.sql` 自动初始化，应用侧 `spring.sql.init.mode=never` 避免重复执行。

---

## 3. 访问入口

| 资源 | 地址 |
| --- | --- |
| 应用 API | `http://localhost:8080` |
| Swagger UI | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs` |
| 健康检查 | `http://localhost:8080/actuator/health`（返回 `{"status":"UP"}`） |

Swagger UI 点击右上角 **Authorize**，填入登录接口返回的 `token`（不要带 `Bearer ` 前缀）即可调试需登录接口。

### 种子账号

| 账号 | 密码 | 角色 | 说明 |
| --- | --- | --- | --- |
| `admin` | `admin123` | ADMIN | 预置于 `data.sql`，BCrypt 密文存储，可登录后台接口 |

种子数据另含 4 个分类、10 个上架商品（库存充足），可直接演示完整下单链路。

---

## 4. 接口一览（25 个）

| # | 方法 | 路径 | 鉴权 |
| --- | --- | --- | --- |
| 1 | POST | `/api/auth/register` | 公开 |
| 2 | POST | `/api/auth/login` | 公开 |
| 3 | GET | `/api/users/me` | 用户 |
| 4 | GET | `/api/categories` | 公开 |
| 5 | GET | `/api/products` | 公开 |
| 6 | GET | `/api/products/{id}` | 公开 |
| 7 | GET | `/api/products/category/{categoryId}` | 公开 |
| 8 | GET | `/api/products/search?keyword=` | 公开 |
| 9 | GET | `/api/cart` | 用户 |
| 10 | POST | `/api/cart/items` | 用户 |
| 11 | PUT | `/api/cart/items/{productId}?quantity=` | 用户 |
| 12 | DELETE | `/api/cart/items/{productId}` | 用户 |
| 13 | DELETE | `/api/cart` | 用户 |
| 14 | POST | `/api/orders` | 用户 |
| 15 | GET | `/api/orders` | 用户 |
| 16 | GET | `/api/orders/{id}` | 用户 |
| 17 | POST | `/api/orders/{id}/pay` | 用户 |
| 18 | POST | `/api/orders/{id}/cancel` | 用户 |
| 19 | POST | `/api/admin/products` | 管理员 |
| 20 | PUT | `/api/admin/products/{id}` | 管理员 |
| 21 | DELETE | `/api/admin/products/{id}` | 管理员 |
| 22 | PUT | `/api/admin/products/{id}/status` | 管理员 |
| 23 | GET | `/api/admin/products` | 管理员 |
| 24 | GET | `/api/admin/orders` | 管理员 |
| 25 | PUT | `/api/admin/orders/{id}/status` | 管理员 |

统一响应：`{ "code": 200, "message": "成功", "data": {...}, "timestamp": 1733654400000 }`。
异常码：`200 / 400 / 401 / 403 / 404 / 409 / 4101 商品下架 / 4102 库存不足 / 4103 购物车空 / 4104 订单状态非法 / 500`。
业务码 4101–4104 的 HTTP 状态为 400，响应体 `code` 保留具体业务码。

分页参数：`pageNum` 默认 1，`pageSize` 默认 10、最大 50。金额使用 `BigDecimal`，时间格式 `yyyy-MM-dd HH:mm:ss`。登录响应 `expiresIn` 单位与 `jwt.expiration-ms` 一致，为**毫秒**。

---

## 5. 环境变量表

| 变量 | 默认值 | 说明 |
| --- | --- | --- |
| `PORT` | `8080` | 应用监听端口，Dockerfile 与 `server.port` 均读取此值 |
| `SPRING_PROFILES_ACTIVE` | `dev` | `dev` / `docker`；容器用 `docker` |
| `SPRING_DATASOURCE_URL` | `jdbc:mysql://localhost:3306/ecommerce?...` | MySQL 连接串，容器内默认主机 `mysql` |
| `SPRING_DATASOURCE_USERNAME` | `root` | 数据库账号 |
| `SPRING_DATASOURCE_PASSWORD` | `root` | 数据库口令，同时用于 MySQL 容器 `MYSQL_ROOT_PASSWORD` |
| `MYSQL_PORT` | `3306` | 宿主机映射的 MySQL 端口 |
| `REDIS_HOST` | `localhost` | Redis 主机，容器内默认 `redis` |
| `REDIS_PORT` | `6379` | Redis 端口 |
| `REDIS_PASSWORD` | 空 | Redis 口令 |
| `REDIS_DB` | `0` | Redis 库编号 |
| `JWT_SECRET` | `change-this-to-a-32-chars-secret-in-prod` | HS256 签名密钥，生产必须替换为 32 字符以上随机串 |
| `JWT_EXPIRATION_MS` | `86400000` | Token 有效期（毫秒，默认 24 小时） |
| `SQL_INIT_MODE` | `always` | 是否由应用执行 `schema.sql` / `data.sql`；容器固定 `never` |

---

## 6. 8 步冒烟测试

> 以下命令中的 `$TOKEN` 为第 2 步返回的 `data.token`；`$USER_TOKEN` 为第 1、2 步注册的普通用户令牌。

1. **注册**
   ```bash
   curl -X POST http://localhost:8080/api/auth/register \
     -H 'Content-Type: application/json' \
     -d '{"username":"smoke_user","password":"smoke123"}'
   ```

2. **登录**（普通用户；管理员用 `admin` / `admin123`）
   ```bash
   curl -X POST http://localhost:8080/api/auth/login \
     -H 'Content-Type: application/json' \
     -d '{"username":"smoke_user","password":"smoke123"}'
   ```

3. **查看分类与商品**
   ```bash
   curl http://localhost:8080/api/categories
   curl 'http://localhost:8080/api/products?pageNum=1&pageSize=10'
   curl http://localhost:8080/api/products/1
   ```

4. **加入购物车并查看**
   ```bash
   curl -X POST http://localhost:8080/api/cart/items \
     -H "Authorization: Bearer $TOKEN" -H 'Content-Type: application/json' \
     -d '{"productId":1,"quantity":2}'
   curl http://localhost:8080/api/cart -H "Authorization: Bearer $TOKEN"
   ```

5. **修改购物车数量**（可选）
   ```bash
   curl -X PUT 'http://localhost:8080/api/cart/items/1?quantity=3' \
     -H "Authorization: Bearer $TOKEN"
   ```

6. **下单**（结算整个购物车，返回 `orderNo` 与状态 `PENDING_PAY`）
   ```bash
   curl -X POST http://localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
   ```

7. **模拟支付**（把 `{id}` 替换为第 6 步返回的 `data.id`）
   ```bash
   curl -X POST http://localhost:8080/api/orders/{id}/pay -H "Authorization: Bearer $TOKEN"
   ```

8. **查询订单并做后台流转**（管理员令牌 `$ADMIN_TOKEN`）
   ```bash
   curl http://localhost:8080/api/orders -H "Authorization: Bearer $TOKEN"
   curl -X PUT http://localhost:8080/api/admin/orders/{id}/status \
     -H "Authorization: Bearer $ADMIN_TOKEN" -H 'Content-Type: application/json' \
     -d '{"status":"SHIPPED"}'
   ```

---

## 7. 关键实现约定

- **防超卖**：`ProductMapper.deductStock` 使用 `UPDATE ... WHERE status=1 AND stock>=qty` 原子条件更新，影响行数为 0 抛 4102，订单事务整体回滚。
- **订单状态机**：`OrderStatus.canTransition` 集中判定，合法流转为 `PENDING_PAY → PAID → SHIPPED → COMPLETED` 与 `PENDING_PAY → CANCELLED`；非法流转返回 4104。
- **归属校验**：订单详情/支付/取消均校验 `userId`，非本人订单返回 403。
- **购物车**：Redis Key 为 `cart:{userId}`，Hash field 为 `productId`、value 为数量字符串，写操作刷新 30 天 TTL，下单成功后 DEL。
- **JWT**：无 Token 放行由 SecurityFilterChain 决策；无效/过期 Token 直接返回 401 JSON 并终止链路；`/api/admin/**` 要求 `ROLE_ADMIN`。
- **金额与快照**：订单明细的名称与单价为下单时快照，后续改价不影响历史订单。

> 已知边界：取消订单仅变更状态为 `CANCELLED`，本版不做库存回滚（架构文档未定义该行为）；支付为纯模拟，无外部回调、退款与对账。
