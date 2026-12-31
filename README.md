# 青柠商城全栈项目（qingning-mall）

基于 Spring Boot 4.2.1 / Spring Cloud 2026.0.1 / Spring Cloud Alibaba 微服务架构的青柠商城，接入同级目录的 `oauth2-sso` 统一认证中心（OAuth2 授权码 + PKCE）。前后端完全重做，不复用旧代码。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Java 21、Spring Boot 4.2.1、Spring Cloud 2026.0.1、Spring Cloud Gateway、Spring Cloud OpenFeign、Spring JDBC（JdbcClient）、Jackson 3 |
| 数据库/缓存 | MySQL 8（`qingning_mall_product` / `qingning_mall_order`）、Redis（oauth2-sso 使用） |
| 认证 | oauth2-sso（Spring Authorization Server 7.2.1，端口 9000），公共 SPA 客户端 `qingning-mall-spa`，授权码 + PKCE S256 |
| 前端 | Vue 3.5、Vue Router 5、Pinia 4、TypeScript 5.9、Vite 8，纯自定义 CSS 暖橙风格（无 UI 组件库） |

## 模块结构

```
qingning-mall
├── mall-common          公共模块：统一响应/异常、JWT 解析（Jwt.getSubject()）等
├── gateway-server       网关 :8080：路由转发、CORS、透传 OAuth2/OIDC 端点
├── product-service      商品服务 :8081：首页聚合、类目、搜索、商品详情、库存扣减/回补
├── order-service        订单服务 :8082：购物车、收货地址、订单（创建/支付/发货/收货/取消）
├── mall-web             前端 SPA :5174（Vite dev），构建产物 dist/
├── sql                  01-product.sql、02-order.sql
└── scripts              e2e-smoke.mjs 端到端冒烟脚本
```

## 架构与请求链路

```
浏览器 :5174 (Vue SPA)
  │  同源 /api、/oauth2、/userinfo、/connect、/.well-known（Vite 代理）
  ▼
gateway-server :8080
  ├─ /api/home,/api/categories,/api/products/** ──▶ product-service :8081
  ├─ /api/cart/**,/api/addresses/**,/api/orders/** ──▶ order-service :8082
  └─ /oauth2/**,/userinfo,/connect/**,/.well-known/** ──▶ oauth2-sso :9000
```

- 前端登录跳转 `http://localhost:9000/oauth2/authorize`，回调 `http://localhost:5174/oauth/callback`，在回调页用 PKCE `code_verifier` 经网关 `POST /oauth2/token` 换取令牌；之后所有业务请求带 `Authorization: Bearer <access_token>`。
- 后端资源服务校验 JWT 签名（JWKS `http://localhost:9000/oauth2/jwks`），用户标识取 `sub`；用户资料经 `/userinfo` 获取。
- order-service 通过 OpenFeign 调用 product-service（`mall.services.product-url`）校验商品、扣减/回补库存，并透传 Authorization 头。
- 下单为事务流程：校验地址与库存 → 逐行扣库存（失败则补偿已扣行）→ 写订单与明细 → 删除对应购物车项。满 99 免运费，否则运费 8 元。

## 环境要求

- JDK 21、Maven 3.9+、Node.js 20+（开发使用 24）、MySQL 8、Redis（oauth2-sso 需要）
- `F:\myWork\oauth2-sso` 已启动（端口 9000），`admin`/`Admin@123456`、`user`/`User@123456` 为认证中心 dev profile 初始化账号

## 数据库初始化

MySQL 默认 `root/root`，端口 3306：

```powershell
D:\mysql-8.0.45\bin\mysql.exe -uroot -proot --default-character-set=utf8mb4 --execute="source F:/myWork/qingning-mall/sql/01-product.sql"
D:\mysql-8.0.45\bin\mysql.exe -uroot -proot --default-character-set=utf8mb4 --execute="source F:/myWork/qingning-mall/sql/02-order.sql"
```

- `01-product.sql`：创建 `qingning_mall_product` 库及 category/banner/hot_keyword/product/product_sku/product_review，种子数据 9 个顶级类目 + 36 个子类目、4 个 banner、10 个热词、30 个商品、82 个 SKU、60 条评价。
- `02-order.sql`：创建 `qingning_mall_order` 库及 cart_item/address/orders/order_item。
- 两脚本均先 DROP 再建表，重复执行会清空数据。

### 认证中心客户端注册（qingning-mall-spa）

oauth2-sso 的 `oauth2_sso.oauth2_registered_client` 中已注册公共 SPA 客户端 `qingning-mall-spa`：

| 项 | 值 |
| --- | --- |
| client_id | `qingning-mall-spa` |
| 认证方式 | `none`（公共客户端，无密钥） |
| 授权类型 | `authorization_code` |
| redirect_uris | `http://localhost:5174/oauth/callback`、`http://127.0.0.1:5174/oauth/callback` |
| post_logout_redirect_uris | `http://localhost:5174/`、`http://127.0.0.1:5174/` |
| scopes | `read,openid,profile,write,email` |
| require-proof-key | `true`（强制 PKCE） |
| require-authorization-consent | `false` |
| access token TTL | 2 小时 |

如需在新环境重新注册，可用认证中心管理 API（需 ROLE_ADMIN 的 Bearer JWT，先 `POST /api/login` 用 admin 登录取 token）：

```json
POST http://localhost:9000/api/clients
{
  "clientId": "qingning-mall-spa",
  "clientName": "青柠商城 SPA",
  "clientAuthenticationMethods": ["none"],
  "authorizationGrantTypes": ["authorization_code"],
  "redirectUris": ["http://localhost:5174/oauth/callback", "http://127.0.0.1:5174/oauth/callback"],
  "postLogoutRedirectUris": ["http://localhost:5174/", "http://127.0.0.1:5174/"],
  "scopes": ["read", "openid", "profile", "write", "email"],
  "requireConsent": false,
  "requireProofKey": true,
  "accessTokenTtl": 7200,
  "refreshTokenTtl": 604800
}
```

## 启动步骤

### 1. 启动 oauth2-sso（端口 9000，已存在，不要修改）

```powershell
cd F:\myWork\oauth2-sso
mvn -pl oauth-server spring-boot:run
```

### 2. 构建并启动后端

```powershell
cd F:\myWork\qingning-mall
# 编译 + 单元测试（product-service 9 个、order-service 8 个）
D:\apache-maven-3.9.12\bin\mvn.cmd test
# 打包
D:\apache-maven-3.9.12\bin\mvn.cmd -DskipTests package

# 三个进程分别启动
java -jar product-service\target\product-service-1.0.0.jar   # :8081
java -jar order-service\target\order-service-1.0.0.jar       # :8082
java -jar gateway-server\target\gateway-server-1.0.0.jar     # :8080
```

若 8080 被占用，可给网关换端口，例如 `--server.port=18080`，并让前端代理指向它（见下）。

### 3. 启动前端

```powershell
cd F:\myWork\qingning-mall\mall-web
npm install
npm run dev        # http://localhost:5174
# 网关不是 8080 时：
$env:MALL_GATEWAY_URL='http://localhost:18080'; npm run dev
# 生产构建：
npm run build      # 产物在 mall-web/dist
```

## 测试账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | Admin@123456 | ROLE_ADMIN, ROLE_USER |
| user | User@123456 | ROLE_USER |

## 功能清单

- **首页**：顶级类目侧栏、Banner 轮播（自动切换 + 圆点）、热搜词、精选商品、热销榜
- **搜索**：关键词、类目树筛选（父类目自动含子类目）、综合/销量/新品排序、价格升序降序、价格区间、分页（每页 24）
- **商品详情**：图片画廊、SKU 规格选择（缺货禁用）、数量步进、加入购物车、立即购买、宝贝详情/规格参数/用户评价标签页、猜你喜欢
- **购物车**：列表、数量增减、勾选/全选、删除/删除选中、金额与已选件数统计（需登录）
- **结算**：购物车结算或立即购买两种模式、收货地址管理（新增/编辑/删除/设为默认，手机号校验）、订单备注、运费计算（满 99 免运费否则 8 元）
- **订单**：订单列表按状态筛选（待付款/待发货/待收货/已完成/已取消）带数量角标、订单详情、支付、模拟发货、确认收货、取消订单（仅待付款，回补库存）
- **会员中心**：OAuth 用户资料（昵称/邮箱/手机号等）、订单数量宫格、快捷入口
- **登录**：OAuth2 授权码 + PKCE 公共客户端；受保护路由未登录自动跳认证中心，登录后回到原页面

## 已知限制（oauth2-sso 侧缺陷，未修改认证中心）

- 认证中心 `/connect/logout` 在 Spring Authorization Server 7.2.1 下要求 ID Token 携带 `sid` 声明（会话注册表哈希），但 oauth2-sso 未注册 `SessionRegistry`，签发的 ID Token 无 `sid`，带 `id_token_hint` 调用该端点恒返回 400，SSO 会话不会被销毁。
- 因此商城前端的「退出登录」只清理本站令牌与资料并回到首页；认证中心会话保留，再次点击登录时若 SSO 会话仍有效会直接签发授权码（免密登录）。
- 若要恢复完整的单点登出，需要在 oauth2-sso 的 `SecurityConfig` 中注册 `SessionRegistry` 并开启会话并发管理，使 ID Token 带 `sid`，之后前端可改回跳转 `/connect/logout`。

## 验证

```powershell
# 后端单元测试
D:\apache-maven-3.9.12\bin\mvn.cmd test
# 端到端冒烟（需 oauth2-sso:9000、product:8081、order:8082、gateway:8080 已启动）
node scripts\e2e-smoke.mjs
# 网关在其它端口时：
$env:MALL_GATEWAY_URL='http://localhost:18080'; node scripts\e2e-smoke.mjs
```

`e2e-smoke.mjs` 覆盖：PKCE 授权码登录 → 换取令牌 → /userinfo → 加购 → 新增地址 → 下单 → 支付 → 发货 → 确认收货 → 立即购买 → 取消订单 → 订单列表/计数 → 无效令牌 401。