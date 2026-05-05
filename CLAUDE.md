# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

## 项目概述

个人博客后端服务，基于 Spring Boot 2.3.1 + Spring 5.2.7 + Java 8 + MyBatis + MySQL，对外提供文章 CRUD、图片上传与翻译中转接口。

## 常用命令

```bash
# 编译并打包（生成 target/api-blog-springboot.jar 与 zip 部署包）
mvn clean package

# 跳过测试打包
mvn clean package -DskipTests

# 运行所有测试
mvn test

# 运行单个测试类 / 单个测试方法
mvn test -Dtest=TencentTranslateServiceImplTest
mvn test -Dtest=TencentTranslateServiceImplTest#methodName

# 启动应用（必须传 start 参数，否则 main 方法直接返回）
mvn spring-boot:run -Dspring-boot.run.arguments=start
java -jar target/api-blog-springboot.jar start
```

启动后服务监听 `http://localhost:9898/api-blog`（`server.port=9898`，`context-path=/api-blog`）。

## 启动行为的关键陷阱

`RunApplication.main` 仅在 `args[0] == "start"` 时才调用 `SpringApplication.run`。直接 `java -jar` 不传参数会**静默退出**，IDE 调试也需要在 Run Configuration 里配置程序参数 `start`。

## 代码架构

### 双包根布局

源码分布在两个并列的根包下，约定不同：

- `com.genesis.blog.webapp.*` — Web 层（Controller、Filter、Config、Dto、本地 Service 实现），由 `RunApplication` 的 `@SpringBootApplication` 自动扫描。
- `com.genesis.blog.*`（`service` / `service.impl` / `mappers` / `model` / `dao`）— 领域层与数据访问层，靠 `@ComponentScan({"com.genesis.blog.**"})` 与 XML 中的 `<context:component-scan base-package="com.genesis.blog.dao"/>`、`MapperScannerConfigurer basePackage=com.genesis.blog.mappers` 共同装配。

新增 Service / Mapper 时遵循已有分层；不要把领域服务挪到 `webapp` 包下。

### Spring Boot 与 XML 混合配置

`RunApplication` 通过 `@ImportResource` 加载两个 XML：

- `config/applicationContext_datasource.xml` — 用 `commons-dbcp` 定义 `blogDataSource`，并以 `LazyConnectionDataSourceProxy` 包装为 `dataSourceFun`。占位符 `${mysql.datasource.*}` 来自 `application.yml`，依赖 `pom.xml` 中 `<filtering>true</filtering>` 对 `**/*.properties` 的过滤，**修改属性占位语法时需同步检查 properties 资源过滤是否仍能解析**。
- `config/applicationContext_dao.xml` — 注册 `JdbcTemplate`、`SqlSessionFactoryBean`（`configLocation=mybatis.xml`，`mapperLocations=classpath:mappers/*Mapper.xml`）和 `MapperScannerConfigurer`。

新增 Mapper：在 `com.genesis.blog.mappers` 下加接口 + 在 `src/main/resources/mappers/` 下加同名 `*Mapper.xml`，无需注册其他配置。

### 翻译模块的安全边界

`TranslateController` 与 `TencentTranslateServiceImpl` 是腾讯云 TMT 的中转层，鉴权通过 **两道独立机制**：

1. `CrossDomainFilter` 按 `translate.allowed-origins` 白名单校验 `Origin`，不在白名单的请求不会回写任何 CORS 响应头。
2. `/translate/word`、`/translate/batch` 强制要求 `X-Internal-Token` 请求头与 `translate.internal-token` 完全一致，否则返回 401。

修改翻译相关接口时务必保留这两层校验；`TranslateConfig` 的 `@PostConstruct validate()` 仅打印 warning，**不会阻止启动**，配置缺失会让接口在运行时全量拒绝。

### 过滤器注册

`FilterConfig` 只显式注册 `CrossDomainFilter`（order=1）。`TokenFilter`、`XSSFilter` 在文件中保留为注释模板，启用时取消注释并设置不冲突的 `setOrder`。

### 图片上传

`UploadController` → `SftpUtil`（静态方法 + 静态会话字段）。**`SftpUtil` 中硬编码了线上服务器主机、用户名、密码与目标目录**——改动文件路径或迁移服务器需直接修改该类常量；不要把同样的硬编码扩散到其它工具类中。

### 已删除文件提示

`src/main/java/com/genesis/blog/webapp/config/CrossDomainConfig.java` 已在 git 中标记删除（跨域逻辑已移到 `FilterConfig` + `CrossDomainFilter`）。新建跨域配置前先检查现有实现，避免重复注册。

## 测试约定

- `ApiApplicationTests` 使用 `@SpringBootTest`，会**真实连接生产 MySQL 与 SFTP**（`application.yml` 中的 `mysql.datasource.url` 指向线上 IP）。在本地全量跑测试前注意切换数据源或谨慎选择执行的方法。
- 翻译相关单测在 `src/test/java/com/genesis/blog/webapp/`，可独立运行不依赖外部资源。
- 测试框架是 JUnit 4（`junit:junit:4.13.2` + `surefire-junit47`），不要按 JUnit 5 写注解。

## 配置敏感信息

`src/main/resources/application.yml` 与 `SftpUtil.java` 中含真实数据库密码、SFTP 密码、腾讯云 SecretId/SecretKey。改这些文件时谨慎处理 diff，**不要将敏感值贴入提交说明、PR 描述或聊天日志**。

## 提交规范

遵循 Conventional Commits，**subject 与正文使用中文**，type/scope 使用英文小写，例如：

```
feat(translate): 新增腾讯翻译后端中转接口
fix(article): 修复 edit 接口的 MySQL 错误
```
