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
│   ├── config/          # FilterConfig / TomcatConfig / TranslateConfig
│   ├── filter/          # CrossDomainFilter / TokenFilter / XSSFilter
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

1. 修改 `src/main/resources/application.yml` 中的 `mysql.datasource.*` 与 `translate.*` 配置。
2. 在数据库中创建 `article` 表（字段见 `mappers/ArticleMapper.xml`）。
3. 构建并启动：

```bash
mvn clean package -DskipTests
java -jar target/api-blog-springboot.jar start
```

> ⚠️ 启动参数 `start` 必须传入，否则 `main` 方法会直接返回，不启动容器。

服务地址：`http://localhost:9898/api-blog`

## 主要接口

| 方法 | 路径 | 说明 |
| ---- | ---- | ---- |
| GET  | `/article/get?status=` | 获取文章列表（含正文） |
| GET  | `/article/getSimple?status=` | 获取文章列表（不含正文） |
| GET  | `/article/getById?id=` | 按 ID 获取文章 |
| POST | `/article/add` | 新增文章 |
| POST | `/article/edit` | 编辑文章 |
| GET  | `/article/review?id=` | 阅读量 +1 |
| GET  | `/article/del?id=` | 删除文章 |
| POST | `/upload/image` | 图片上传（jpg/png/gif，≤10MB） |
| POST | `/translate/word` | 单词翻译（需 `X-Internal-Token` 请求头） |
| POST | `/translate/batch` | 批量翻译（≤50 条，需 `X-Internal-Token`） |

## 翻译接口的鉴权

`/translate/*` 双重防护：

- 请求来源 `Origin` 必须在 `translate.allowed-origins` 白名单中（CORS 层）。
- 请求头 `X-Internal-Token` 必须等于 `translate.internal-token`（应用层）。

任一缺失即拒绝，且 `application.yml` 中以上两项缺省时所有翻译请求都会被拒绝。

## 测试

```bash
mvn test                                      # 全量测试
mvn test -Dtest=TencentTranslateServiceImplTest   # 单个类
```

> `ApiApplicationTests` 会连接配置文件中的真实 MySQL 与 SFTP，本地执行前请确认目标环境。

## 提交规范

Conventional Commits，标题与正文使用中文：

```
feat(translate): 新增腾讯翻译后端中转接口
fix(article): 修复 edit 接口的 MySQL 错误
```

## License

MIT — 详见 [LICENSE](LICENSE)。
