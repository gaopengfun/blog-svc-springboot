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

### 接口鉴权与安全边界

写接口的统一鉴权由 [`TokenAuthenticator`](src/main/java/com/genesis/blog/webapp/auth/TokenAuthenticator.java) + [`GlobalExceptionHandler`](src/main/java/com/genesis/blog/webapp/exception/GlobalExceptionHandler.java) 提供，所有写接口共用同一个 token：

1. `/translate/word`、`/translate/batch`、`/article/add|edit|del`、`/upload/image` 强制要求 `X-Token` 请求头与 `translate.token` 完全一致，否则由 `TokenAuthenticator.check` 抛 `UnauthorizedException`，被 `GlobalExceptionHandler` 统一转为 401 + `TranslateResponse` 体。公开读接口（`get`/`getSimple`/`getById`）默认只暴露 `status=1`；显式查询其他 status 或按 id 读取非正常文章同样要求 `X-Token`。
2. `GlobalExceptionHandler` 是全局 `@RestControllerAdvice`，会把所有 `@RestController` 抛出的 `IllegalArgumentException` / `HttpMessageNotReadableException` / 其它 `Exception` 统一包装成 `TranslateResponse` 返回（HTTP 400/500）。修改任一 `@RestController` 时注意：抛异常即等于"返回非业务正常体"，前端会收到 `{success,message,data}` 形态而不是原本的裸 `boolean`/`Article`。

3. `AuthFilter`（`FilterRegistrationBean` order=2）挂在 `/upload/*`、`/article/add|edit|del`、`/translate/*` 上，在 DispatcherServlet 解析 multipart/JSON **之前**校验 `X-Token`。Controller 方法体内的 `TokenAuthenticator.check` 保留作纵深防御；不要把鉴权只留在控制器里，否则未授权请求也会先完成请求体解析。

`TranslateConfig` 的 `@PostConstruct validate()` 会在以下任一字段缺失时**直接抛 `IllegalStateException` 阻止启动**：`translate.token`、`translate.tencent.{secret-id,secret-key,region}`。新增/调整这些配置时确认本地与部署环境都齐全，否则容器无法起来。

### 过滤器与跨域

CORS 由 [`CrossDomainFilter`](src/main/java/com/genesis/blog/webapp/filter/CrossDomainFilter.java) 统一处理，普通类（**非** `@Component`），通过 [`FilterConfig`](src/main/java/com/genesis/blog/webapp/config/FilterConfig.java) 的 `@Bean FilterRegistrationBean` 注册到 `/*`，order=1。当前实现 `allowedToCROS` 依据内置白名单 `ALLOWED_ORIGINS`（当前仅 `https://gaopeng.fun`）判断，只对白名单内的 Origin 回写 CORS 头，其余（含空 Origin）不放行。调整放行域名直接改 `CrossDomainFilter.ALLOWED_ORIGINS` 常量，不要在外部配置类里加属性，避免业务模块感知 CORS 细节。

> 注意：在 `CrossDomainFilter` 上加回 `@Component`、同时保留 `FilterConfig` 的 `@Bean` 会触发 `BeanDefinitionOverrideException`（同名 bean `crossDomainFilter`）。要么走 `@Component` 自注册并删 `FilterConfig`，要么保留 `FilterConfig` 不要加 `@Component`——二选一。

文章持久化边界由 [`ArticleSanitizer`](src/main/java/com/genesis/blog/webapp/utils/ArticleSanitizer.java) 统一处理：`title/summary/tag/module` 按纯文本原样存储并由前端文本插值转义，`content` 基于 Jsoup `Safelist` 做标签、属性、URL 协议以及编辑器属性值清洗。`ArticleController.add/edit` 均在写入前调用；新增文章写入口时必须复用同一处理。

旧版纯文本清洗曾把比较符写成 HTML 实体并吞掉形似标签的技术文本。部署本修复前按 [`docs/operations/article-plain-text-migration.md`](docs/operations/article-plain-text-migration.md) 审计存量数据；不要在请求链路或启动流程中自动 HTML decode。

### 文章时间字段

`createTime` 与 `updateTime` 都由 Java 写入（`ArticleController.add/edit`），mapper 不再用 `NOW()` 或依赖列的 `ON UPDATE CURRENT_TIMESTAMP`。原因：生产 JVM 的 JDBC 时区假定与 MySQL 会话时区不一致，混用会让两个字段相差整 14 小时；详见根目录 `docs/blog-system-architecture.md` 的已知风险。

### 图片上传

`UploadController` → `SftpUtil`（已重构为 Spring Bean，凭证通过 `@Value` 从 `application.yml` 的 `sftp.{host,username,password}` 注入）。上传流程：`X-Token` 鉴权 → Content-Type 校验 → 读取字节后用 magic bytes 二次识别（防止 Content-Type 伪造）→ 通过 SFTP 写到 `/root/webviews/static/sftp/images`，对外返回 `https://www.gaopeng.fun/static/sftp/images/<filename>`。改路径或迁服务器：直接动 `application.yml` 与 `SftpUtil` 中的 `IMAGE_PATH` / `PREFIX` 常量。

### 已删除文件提示

`src/main/java/com/genesis/blog/webapp/config/CrossDomainConfig.java`、`CrossDomainProperties.java` 均已在 git 中删除——跨域属性不再走外部配置类。`FilterConfig.java` 仍保留，作为 `CrossDomainFilter` 的注册入口。新建跨域相关配置前先确认现有实现，避免再次拆分耦合到业务模块。

## 测试约定

- `ApiApplicationTests` 使用 `@SpringBootTest`，但 Spring Boot 测试会优先加载 `src/test/resources/application.yml`（已切换至 `localhost` MySQL/SFTP 与占位 token），**不会再连接生产环境**。它默认通过 `Assume` 跳过；本机准备好 `blog_test` 库与 SFTP 服务后，用 `mvn test -DrunIntegrationTests=true` 开启。
- 翻译相关单测（`TencentTranslateServiceImplTest`、`TranslateControllerTest`）以及 `ArticleControllerEditTest`、`ArticleSanitizerTest` 全部使用 Mockito，可独立运行不依赖外部资源；`TencentTranslateServiceImplTest` 不再真实调用腾讯云。
- 测试框架是 JUnit 4（`junit:junit:4.13.2` + `surefire-junit47`），不要按 JUnit 5 写注解。

## 配置敏感信息

`src/main/resources/application.yml` 的数据库/SFTP/腾讯云凭证与 `translate.token` 只从环境变量读取，且**不提供默认值**：

- `BLOG_DB_USERNAME` / `BLOG_DB_PASSWORD`
- `BLOG_SFTP_USERNAME` / `BLOG_SFTP_PASSWORD`
- `BLOG_ADMIN_TOKEN`
- `TENCENT_SECRET_ID` / `TENCENT_SECRET_KEY`

启动前必须在部署环境（systemd / 启动脚本 / 容器）注入这些变量；缺失时启动失败并以非 0 退出（见 `RunApplication`）。仓库历史中仍残留旧明文凭证，需在评估泄露范围后轮换全部相关密码与密钥。**不要将敏感值贴入提交说明、PR 描述或聊天日志。**

## 提交规范

遵循 Conventional Commits，**subject 与正文使用中文**，type/scope 使用英文小写，例如：

```
feat(translate): 新增腾讯翻译后端中转接口
fix(article): 修复 edit 接口的 MySQL 错误
```
