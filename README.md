# 订单数据看板系统

基于 Spring Boot 3、Vue 3、Vite、ECharts 和 H2 Database 的订单数据看板系统，包含订单管理、数据统计、CSV 导入导出和异常分析中心。

## 版本说明

本仓库采用四个候选产物中后端能力覆盖最完整的一版作为基线：

- 后端来源：`5D2ZBN_dagger_quick/backend`
- 前端来源：`5D2ZBN_dagger_quick/frontend`
- 选择原因：异常分析后端接口覆盖完整，包含规则管理、手动/批量异常检测、异常记录查询、异常处理、未处理红点、概览统计、趋势图、类型分布和处理效率接口。

## 功能特性

- 数据看板：展示总订单数、总销售额、平均订单金额、分类销售额和每日趋势。
- 订单列表：支持分页、状态筛选、分类筛选、日期筛选和 CSV 导出。
- 数据导入：支持 CSV 批量导入订单，也支持一键生成模拟订单。
- 异常分析中心：支持异常概览、异常趋势、异常类型分布、异常记录列表、异常详情和处理。
- 规则配置：支持异常检测规则查询、新增、编辑、启停和删除。
- 定时检测：系统每天凌晨 2 点自动执行异常检测，也支持手动检测指定日期或最近 N 天。

## 技术栈

| 层级 | 技术 |
|---|---|
| 后端 | Spring Boot 3.2.5、Spring Data JPA、H2、OpenCSV |
| 前端 | Vue 3、Vite 5、Vue Router、Axios、ECharts |
| 构建 | Maven Wrapper、npm |
| Java | JDK 17+ |

## 快速启动

### 启动后端

```bash
cd backend
./mvnw spring-boot:run
```

后端默认地址：

- API 地址：`http://localhost:8080`
- H2 Console：`http://localhost:8080/h2-console`
- JDBC URL：`jdbc:h2:file:./data/orderdb`
- 用户名：`sa`
- 密码：留空

### 启动前端

```bash
cd frontend
npm install
npm run dev
```

前端默认地址：`http://localhost:5173`

Vite 已配置代理，前端 `/api` 请求会转发到后端 `http://localhost:8080`。

## 主要接口

### 订单接口

| 方法 | 路径 | 说明 |
|---|---|---|
| `GET` | `/api/orders` | 分页查询订单，支持筛选 |
| `POST` | `/api/orders/import` | 上传 CSV 导入订单 |
| `POST` | `/api/orders/mock` | 生成模拟订单 |
| `GET` | `/api/orders/export` | 导出 CSV |
| `GET` | `/api/orders/stats/summary` | 看板概览统计 |
| `GET` | `/api/orders/stats/category` | 分类销售额 |
| `GET` | `/api/orders/stats/daily` | 每日趋势 |

### 异常分析接口

| 方法 | 路径 | 说明 |
|---|---|---|
| `GET` | `/api/anomaly/rules` | 查询异常规则 |
| `POST` | `/api/anomaly/rules` | 新增异常规则 |
| `PUT` | `/api/anomaly/rules/{id}` | 更新异常规则 |
| `PUT` | `/api/anomaly/rules/{id}/toggle` | 启停异常规则 |
| `DELETE` | `/api/anomaly/rules/{id}` | 删除异常规则 |
| `POST` | `/api/anomaly/detect` | 手动触发异常检测 |
| `GET` | `/api/anomaly/records` | 分页查询异常记录 |
| `GET` | `/api/anomaly/records/{id}` | 查询异常详情 |
| `PUT` | `/api/anomaly/records/{id}/handle` | 处理异常记录 |
| `GET` | `/api/anomaly/pending-count` | 查询未处理异常数 |
| `GET` | `/api/anomaly/stats/summary` | 异常概览 |
| `GET` | `/api/anomaly/stats/trend` | 异常趋势 |
| `GET` | `/api/anomaly/stats/type-distribution` | 异常类型分布 |
| `GET` | `/api/anomaly/stats/efficiency` | 处理效率 |

## CSV 导入格式

CSV 文件需要包含表头：

```csv
订单ID,用户名,商品名称,商品分类,订单金额,订单状态,下单时间
ORD001001,张三,iPhone 15,电子产品,6999.00,已完成,2026-06-15 14:30:00
```

## 验收路径

1. 启动后端。
2. 启动前端。
3. 打开 `http://localhost:5173` 查看数据看板。
4. 进入“订单列表”验证分页、筛选和导出。
5. 进入“数据导入”验证 CSV 上传和模拟数据生成。
6. 进入“异常分析中心”验证概览、记录、规则配置和手动检测。

## 注意事项

- 本项目使用 H2 作为演示数据库，生产环境应替换为 MySQL/PostgreSQL 等正式数据库。
- 当前 H2 Console 和空密码配置仅适合本地演示。
- 真实生产环境应补充鉴权、权限控制、参数校验、安全错误响应和数据库唯一约束。
