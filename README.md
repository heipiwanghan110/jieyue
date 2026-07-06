# 捷粤科技订单与提成管理系统

本仓库当前实现捷粤科技订单与提成管理系统的主要纵向切片原型，覆盖登录权限、基础资料、SKU、订单导入、订单状态、附件、开票导入、提成结算、Excel 导出和 Docker 部署骨架。

## 当前范围

- 后端：Spring Boot 3 + Java 17 + Maven。
- 前端：Vue 3 + Vite。
- 已实现后端能力：
  - 健康检查、登录、退出、当前用户
  - 首页统计和最近订单行
  - 客户、供应商、SKU 资料维护
  - SKU 批量导入和错误反馈
  - 标准订单模板下载/导入、旧模板过渡导入
  - 订单行列表、订单组汇总、订单详情、状态流转、操作日志、附件上传下载
  - 开票导入匹配
  - 提成规则、月度提成结算、提成导出
  - 订单行导出和 Docker 部署配置
- 已实现页面：
  - 首页
  - 订单管理
  - SKU资料
  - 供应商资料
  - 客户基础资料
  - 提成结算

## 后端运行

```powershell
cd D:\WorkGZJA\jieyue-backend
mvn spring-boot:run
```

## 后端测试

```powershell
cd D:\WorkGZJA\jieyue-backend
mvn test
```

## 前端运行

```powershell
cd D:\WorkGZJA\jieyue-frontend
npm.cmd install --cache D:\WorkGZJA\.npm-cache
npm.cmd run dev
```

## 前端测试与构建

```powershell
cd D:\WorkGZJA\jieyue-frontend
npm.cmd test -- --run
npm.cmd run build
```

## 当前测试状态

- 后端：`mvn test`，56 个测试通过。
- 前端：`npm.cmd test -- --run`，33 个测试通过。
- 后端打包：`mvn package -DskipTests` 通过。
- 前端构建：`npm.cmd run build` 通过。

## 交付前建议

- 将内存 Token 替换为可配置过期时间的 JWT 或服务端持久会话。
- 将角色权限从菜单控制进一步收紧到所有敏感 API。
- 根据客户最终确认，完善旧模板类型、提成规则和税率口径。
