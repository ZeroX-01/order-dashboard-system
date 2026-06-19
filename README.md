---
AIGC:
    Label: "1"
    ContentProducer: 001191440300708461136T1XGW3
    ProduceID: a46dc6c1ca1d267bbc58ae678d995611_09fc6c906bfc11f1a99c5254007bceed
    ReservedCode1: SoI5h8B+OhO4dk8rxastIXogw7pSRsdMWUxvvGumh0bLqjsm69Qjaj1C1r8GDQ/yVT9WpBzZuzWN5REaieqN8SrSQSf4kCXBZto3Hgan+UfbTD/v6YEu1MQg0lhOPgePgSdCYi33MecsZ1vCNXg6RWEcEdt4LsgEKI/qtmvHV8j8j4IRLN6m86bTuSw=
    ContentPropagator: 001191440300708461136T1XGW3
    PropagateID: a46dc6c1ca1d267bbc58ae678d995611_09fc6c906bfc11f1a99c5254007bceed
    ReservedCode2: SoI5h8B+OhO4dk8rxastIXogw7pSRsdMWUxvvGumh0bLqjsm69Qjaj1C1r8GDQ/yVT9WpBzZuzWN5REaieqN8SrSQSf4kCXBZto3Hgan+UfbTD/v6YEu1MQg0lhOPgePgSdCYi33MecsZ1vCNXg6RWEcEdt4LsgEKI/qtmvHV8j8j4IRLN6m86bTuSw=
---

# 订单数据看板系统 (Order Dashboard System)

基于 **Spring Boot 3** + **Vue 3** + **H2 Database** 的订单数据管理看板系统。

## 功能特性

- **数据看板**：总订单数、总销售额、平均订单金额、各分类销售额饼图、每日订单趋势图
- **订单列表**：分页展示、按状态/分类/时间范围筛选、CSV 导出
- **数据导入**：支持上传 CSV 文件批量导入订单、一键生成模拟测试数据
- **开箱即用**：H2 嵌入式数据库，无需安装 MySQL/PostgreSQL

## 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 3.2.5 |
| 数据库 | H2 (嵌入式) |
| ORM | Spring Data JPA |
| CSV 解析 | OpenCSV 5.9 |
| 构建工具 | Maven 3.9+ |
| 前端框架 | Vue 3.4 + Vite 5 |
| 图表库 | ECharts 5.5 |
| HTTP 客户端 | Axios |
| Java 版本 | 17+ |

## 环境要求

- **JDK 17** 或更高版本
- **Maven 3.9+**（项目自带 Maven Wrapper `./mvnw`，无需手动安装 Maven）
- **Node.js 18+** 和 npm（用于运行前端）
- 操作系统：Windows / macOS / Linux

## 项目结构

```
order-dashboard-system/
├── backend/                    # Spring Boot 后端
│   ├── pom.xml
│   ├── mvnw / mvnw.cmd        # Maven Wrapper（无需手动安装 Maven）
│   ├── .mvn/wrapper/
│   └── src/main/java/com/example/orderdashboard/
│       ├── OrderDashboardApplication.java
│       ├── DataInitializer.java         # 启动时自动生成模拟数据
│       ├── config/WebConfig.java        # CORS 配置
│       ├── model/Order.java             # 订单实体
│       ├── repository/OrderRepository.java
│       ├── service/OrderService.java    # 业务逻辑
│       └── controller/
│           ├── OrderController.java      # REST API
│           └── GlobalExceptionHandler.java
├── frontend/                   # Vue 3 前端
│   ├── package.json
│   ├── vite.config.js
│   ├── index.html
│   └── src/
│       ├── main.js
│       ├── App.vue
│       ├── router/index.js
│       ├── api/order.js                 # API 封装
│       ├── views/
│       │   ├── Dashboard.vue            # 数据看板页
│       │   ├── OrderList.vue            # 订单列表页
│       │   └── DataImport.vue           # 数据导入页
│       └── assets/style.css
├── .gitignore
└── README.md
```

## 快速启动

### 1. 启动后端

```bash
cd backend

# macOS / Linux
./mvnw spring-boot:run

# Windows
mvnw.cmd spring-boot:run
```

首次运行会自动下载 Maven 及依赖（约 2-5 分钟），请保持网络畅通。

后端启动后：
- API 地址：http://localhost:8080
- H2 控制台：http://localhost:8080/h2-console（JDBC URL: `jdbc:h2:file:./data/orderdb`，用户名 `sa`，密码留空）
- 启动时会自动生成 50 条模拟订单数据

### 2. 启动前端

```bash
cd frontend

# 安装依赖（首次运行）
npm install

# 启动开发服务器
npm run dev
```

前端启动后访问：http://localhost:5173

Vite 已配置代理，前端 `/api` 请求会自动转发到后端 `http://localhost:8080`。

## API 接口说明

### 基础路径

```
http://localhost:8080/api
```

### 接口列表

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/orders` | 查询订单列表（支持分页和筛选） |
| POST | `/api/orders/import` | 上传 CSV 导入订单 |
| POST | `/api/orders/mock` | 生成模拟数据 |
| GET | `/api/orders/stats/summary` | 获取统计概览 |
| GET | `/api/orders/stats/category` | 获取各分类销售额 |
| GET | `/api/orders/stats/daily` | 获取每日订单趋势 |
| GET | `/api/orders/export` | 导出全部订单为 CSV |

### 接口详情

#### GET /api/orders

查询参数：

| 参数 | 类型 | 必填 | 说明 |
|------|------|------|------|
| status | string | 否 | 订单状态筛选：已完成/待发货/已发货/已取消 |
| category | string | 否 | 商品分类筛选 |
| startDate | string | 否 | 开始日期 yyyy-MM-dd |
| endDate | string | 否 | 结束日期 yyyy-MM-dd |
| page | int | 否 | 页码（从 0 开始），默认 0 |
| size | int | 否 | 每页条数，默认 20 |

响应：
```json
{
  "content": [...],
  "totalElements": 50,
  "totalPages": 3,
  "currentPage": 0,
  "pageSize": 20
}
```

#### POST /api/orders/import

表单上传，字段名 `file`。

CSV 格式要求（**必须包含表头行**）：
```
订单ID,用户名,商品名称,商品分类,订单金额,订单状态,下单时间
ORD001001,张三,iPhone 15,电子产品,6999.00,已完成,2025-06-15 14:30:00
```

#### POST /api/orders/mock

参数：

| 参数 | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| count | int | 50 | 生成数量（1~1000） |

#### GET /api/orders/stats/summary

响应：
```json
{
  "totalOrders": 50,
  "totalSales": 234567.89,
  "avgAmount": 4691.36
}
```

#### GET /api/orders/stats/category

响应：
```json
[
  { "category": "电子产品", "totalSales": 89000.00 },
  { "category": "服装鞋帽", "totalSales": 45600.00 }
]
```

#### GET /api/orders/stats/daily

响应：
```json
[
  { "date": "2025-01-15", "totalSales": 12345.00, "orderCount": 3 },
  { "date": "2025-01-16", "totalSales": 8900.00, "orderCount": 2 }
]
```

#### GET /api/orders/export

返回 CSV 文件下载，包含全部订单数据。

## 测试数据说明

### 自动生成

后端启动后会自动生成 **50 条**模拟订单数据，包含：
- 8 个模拟用户
- 6 个商品分类（电子产品、服装鞋帽、食品饮料、家居用品、图书音像、运动户外）
- 4 种订单状态（已完成、待发货、已发货、已取消）
- 时间范围：2025 年全年随机分布
- 金额范围：100 ~ 9100 元

### 手动生成

访问前端「数据导入」页面，选择生成数量后点击「生成模拟数据」即可增加数据。

## 功能验证

### 验证 Dashboard

1. 启动后端和前端
2. 访问 http://localhost:5173
3. 首页应显示三个指标卡片（总订单数、总销售额、平均订单金额）
4. 下方应显示饼图（各分类销售额）和柱状+折线混合图（每日趋势）

### 验证导入功能

1. 进入「数据导入」页面
2. 拖拽或点击上传 CSV 文件
3. 查看提示消息确认导入成功
4. 切换到「订单列表」查看新导入的数据

### 验证导出功能

1. 进入「订单列表」页面
2. 点击「导出 CSV」按钮
3. 浏览器自动下载 CSV 文件

### 验证筛选功能

1. 在订单列表页面选择状态/分类/日期
2. 表格实时更新显示筛选结果

## 常见问题

**Q: 启动报错 "Port 8080 already in use"？**
A: 端口被占用，修改 `backend/src/main/resources/application.properties` 中 `server.port` 的值。

**Q: 前端请求后端报 CORS 错误？**
A: 检查 `application.properties` 中 `app.cors.allowed-origins` 是否与前端地址一致。

**Q: npm install 很慢？**
A: 可配置国内镜像：`npm config set registry https://registry.npmmirror.com`

**Q: H2 数据库文件在哪里？**
A: 在 `backend/data/` 目录下。删除该目录可重置所有数据，重新启动会自动生成模拟数据。
*（内容由AI生成，仅供参考）*
