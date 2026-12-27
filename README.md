# 云票 CloudTicket · 票务预订平台

面向演出场景的双端票务交易平台（主办方端 + 用户端），以**开售抢票**为核心高并发场景：实名限购、双池库存（公开池/会员池）、延迟取消、扫码核销、退票退款全闭环。

> 个人企业级学习项目 · 简历项目 · 全程按"问题 → 方案 → 验证实验 → 数据"的方式推进

## 技术栈

| 层 | 选型 |
|---|---|
| 基础 | Java 21（虚拟线程压测实验）· Spring Boot 3.5.x · Maven 多模块 |
| 持久层 | MyBatis-Plus（单表）+ MyBatis XML（复杂 SQL）· MySQL 8 |
| 缓存 | Redis 7 + Redisson + Caffeine 多级缓存 |
| 消息队列 | RocketMQ 5.x（异步削峰 / 延迟消息） |
| 鉴权 | 拦截器 + 自写 JWT（v1）→ Sa-Token（v2，演进点） |
| 防护 | Sentinel 限流熔断降级 |
| 实时通信 | WebSocket（来单提醒 / 抢票播报站） |
| 文档与工具 | Knife4j · EasyExcel · JMeter · Docker Compose |
| 支付 | 支付宝沙箱（RSA2 验签 + 异步回调 + 退款） |

## 仓库结构（Monorepo）

```
cloudticket
├── backend/                 后端 · Maven 聚合工程
│   ├── cloudticket-common   通用工具 / 统一返回 / 异常基类 / 请求上下文
│   ├── cloudticket-pojo     Entity / DTO / VO
│   └── cloudticket-server   启动类 · Controller · Service · Mapper · 配置
├── frontend/                前端（web-user / web-admin，随 P1 接入）
└── docs/                    项目文档（大纲 / SQL / 接口契约）
```

## 快速开始

```bash
# 环境要求：JDK 21、MySQL 8、Redis 7、RocketMQ 5.x（Docker，见 docs/docker/）、Maven 3.9+
# 1. 初始化数据库（按序执行 docs/sql/001 ~ 005）
mysql -uroot -p < docs/sql/001_cloudticket_p1_schema.sql
mysql -uroot -p < docs/sql/002_cloudticket_init_data.sql
mysql -uroot -p < docs/sql/003_mq_failure_record.sql
mysql -uroot -p < docs/sql/004_p4_schema.sql
mysql -uroot -p < docs/sql/005_p5_schema.sql
# 2. 配置本机连接：backend/cloudticket-server/src/main/resources/application-local.yml
#    （MySQL / Redis / RocketMQ / JWT 密钥 / 支付宝沙箱等真值；该文件不进 git）
# 3. 构建并启动（在 backend/ 下执行）
cd backend
mvn clean install -DskipTests
cd cloudticket-server && mvn spring-boot:run
# 4. 接口文档：http://localhost:8080/swagger-ui.html（OpenAPI JSON：/v3/api-docs）
```

## 文档索引

| 文档 | 说明 |
|---|---|
| [票务系统项目大纲.md](./docs/票务系统项目大纲.md) | 产品需求 + 技术方案 + 六期迭代路线（项目宪法） |
| [docs/api/](./docs/api/) | 接口契约（00 规范 + 01~14 模块：社区 13 / 积分 14 为 P5 新增） |
| [docs/sql/](./docs/sql/) | 建表 SQL（001~005 按期分文件：005 含帖子/评论/积分流水/积分券字段）+ 表设计说明 |
| [P4设计与实施记录.md](./docs/P4设计与实施记录.md) / [P5设计与实施记录.md](./docs/P5设计与实施记录.md) / [P6设计与实施记录.md](./docs/P6设计与实施记录.md) | 设计与实施记录（P4 §18 / P5 §十二 / P6 设计定稿） |
| [P3总结.md](./docs/P3总结.md) / [P4总结.md](./docs/P4总结.md) / [P5总结.md](./docs/P5总结.md) | 阶段总结（交付 / 决策 / 数据 / 偏差） |
| [AI协作交接文档.md](./docs/AI协作交接文档.md) | AI 协作规则、踩坑与历史进度 |

## 里程碑（2026-10-02 启动，允许 ±1 周弹性）

| 阶段 | 内容 | 状态 |
|---|---|---|
| P1 | 骨架与双端业务闭环（CRUD/状态机/数据权限/审计） | ✅ 已完成（2026-10） |
| P2 | 读优化与可观测（缓存三件套/多级缓存/压测基线/traceId） | ✅ 已完成（2026-11） |
| P3 | 抢票高并发（Lua 双池/RocketMQ 异步/超时三重保障/支付宝沙箱） | ✅ 已完成（2026-12-09） |
| P4 | 可靠性与实时（本地消息表/对账/Sentinel/WebSocket/EasyExcel/优惠券/退票闭环） | ✅ 已完成（2026-12-23） |
| P5 | 社区与玩法（帖子/点赞/评论/签到 Bitmap/积分兑换） | ✅ 已完成（2026-12-27） |
| P6 | 加分与交付（ES/部署上线/README 终版/简历） | 🔄 进行中（设计定稿 2026-12-27） |

## 提交规范

`<type>: <摘要>`，type 取值：`feat` 功能 / `fix` 修复 / `docs` 文档 / `refactor` 重构 / `test` 测试 / `chore` 构建。
示例：`feat: P1 演出审核状态机与条件更新流转`
