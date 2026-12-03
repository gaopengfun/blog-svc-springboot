# 个人博客系统（后端）

基于 Spring Boot 2.3.1 的个人博客后端服务，提供文章管理、图片上传与翻译中转接口。

## 技术栈

- Java 8 / Spring Boot 2.3.1 / Spring 5.2.7
- MyBatis（XML 映射） + MySQL
- 腾讯云 TMT（翻译） + SFTP（图片上传）
- Maven 构建，JUnit 4 测试

## 目录结构

```
src/main/java/com/genesis/blog/
├── webapp/              # Web 层（启动类、Controller、Filter、Config、DTO）
│   ├── RunApplication.java
│   ├── controller/      # Article / Translate / Upload / Index
│   ├── config/          # TomcatConfig / TranslateConfig / FilterConfig
│   ├── filter/          # CrossDomainFilter（由 FilterConfig 以 FilterRegistrationBean 注册）
│   └── service/impl/    # TencentTranslateServiceImpl
├── service/             # 领域服务接口与实现（ArticleService）
├── mappers/             # MyBatis Mapper 接口
└── model/               # 领域模型（Article）
src/main/resources/
├── application.yml      # 端口、数据源、翻译配置
├── config/*.xml         # 数据源与 DAO 的 Spring XML 配置
├── mappers/*Mapper.xml  # SQL 映射
└── mybatis.xml          # MyBatis 全局设置
```

## 快速开始

1. 按 [服务器环境变量配置](docs/operations/environment-variables.md) 注入数据库、SFTP、腾讯云凭证与管理员 token。`application.yml` 中只保留 `${...}` 占位符且无默认值，变量缺失时启动失败。
2. 在数据库中创建 `article` 表（字段见 `mappers/ArticleMapper.xml`）。
3. 构建并启动：

```bash
mvn clean package -DskipTests
java -jar target/api-blog-springboot.jar start
```

> ⚠️ 启动参数 `start` 必须传入；缺失时 `main` 会记录错误并以非 0 退出，不会静默“启动成功”。

服务地址：`http://localhost:9898/api-blog`

## 主要接口

| 方法 | 路径 | 说明 |
| ---- | ---- | ---- |
| GET  | `/article/get?status=` | 获取文章列表（含正文） |
| GET  | `/article/getSimple?status=` | 获取文章列表（不含正文） |
| GET  | `/article/getById?id=` | 按 ID 获取文章 |
| POST | `/article/add` | 新增文章（需 `X-Token` 请求头） |
| POST | `/article/edit` | 编辑文章（需 `X-Token` 请求头） |
| POST | `/article/review?id=` | 阅读量 +1（公开，仅正常文章） |
| POST | `/article/del?id=` | 删除文章（需 `X-Token` 请求头） |
| POST | `/upload/image` | 图片上传（jpg/png/gif，≤10MB，需 `X-Token` 请求头） |
| POST | `/translate/word` | 单词翻译（需 `X-Token` 请求头） |
| POST | `/translate/batch` | 批量翻译（≤50 条，需 `X-Token`） |

> 文章读接口默认只返回 `status=1`；显式查询其他 status、或按 id 读取非正常文章，需要 `X-Token`，否则返回 401。

## 写接口鉴权

所有写接口（`/article/add|edit|del`、`/upload/image`、`/translate/*`）共用同一套校验：

- 请求头 `X-Token` 必须等于 `application.yml` 中的 `translate.token`（由 `TokenAuthenticator` 处理）。
- 浏览器侧跨域请求由 `CrossDomainFilter`（经 `FilterConfig` 注册）统一处理，当前对所有 `Origin` 放行并回写 CORS 响应头。

`translate.token` / `translate.tencent.*` 任一缺省时，应用启动阶段会抛 `IllegalStateException` 直接失败。

## 测试

```bash
mvn test                                      # 全量测试
mvn test -Dtest=TencentTranslateServiceImplTest   # 单个类
```

> `ApiApplicationTests` 默认走 `src/test/resources/application.yml`（`localhost` MySQL + SFTP），本地执行前请确认目标环境已就绪，否则跳过该类。

## 提交规范

Conventional Commits，标题与正文使用中文：

```
feat(translate): 新增腾讯翻译后端中转接口
fix(article): 修复 edit 接口的 MySQL 错误
```

## License

MIT — 详见 [LICENSE](LICENSE)。
