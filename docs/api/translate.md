# 翻译接口文档

基础路径：`http://localhost:9898/api-blog/translate`

## 通用约定

### 鉴权

两个接口均需要满足 **双重校验**，任一不通过均会失败：

| 校验层 | 机制 | 失败后果 |
|--------|------|----------|
| CORS 白名单 | 请求 `Origin` 必须命中 `translate.allowed-origins` 配置 | 不回写 CORS 响应头，浏览器侧拦截 |
| 内部 Token | 请求头 `X-Token` 必须等于 `translate.token` | 返回 `401 unauthorized` |

### 通用响应结构 `TranslateResponse<T>`

```json
{
  "success": true,
  "message": "string | null",
  "data": "T | null"
}
```

- `success`：业务是否成功
- `message`：失败时的错误描述，成功时为 `null`
- `data`：成功时的业务数据，失败时为 `null`

### 通用错误码

| HTTP | message | 触发条件 |
|------|---------|----------|
| 401 | `unauthorized` | `X-Token` 缺失或不匹配 |
| 400 | `invalid request` | 请求体为空、JSON 解析失败、必填字段为空 |
| 400 | `word too long` | 单个待翻译文本 trim 后长度 > 200 |
| 400 | `batch size exceeded` | 批量条数 > 50（仅 `/batch`） |

---

## 1. 单词翻译 `POST /translate/word`

将单个文本翻译为目标语言（具体语向由 `TencentTranslateService` 配置决定）。

### 请求

- Method：`POST`
- Headers：
  - `Content-Type: application/json`
  - `X-Token: <translate.token>`（必填）
- Body：

```json
{
  "word": "hello"
}
```

| 字段 | 类型 | 必填 | 约束 |
|------|------|------|------|
| word | string | 是 | 非空白；trim 后长度 ≤ 200 |

### 响应

成功（HTTP 200）：

```json
{
  "success": true,
  "message": null,
  "data": {
    "word": "hello",
    "translatedText": "你好",
    "success": true,
    "message": null
  }
}
```

`data` (`TranslateItemResult`) 字段：

| 字段 | 类型 | 说明 |
|------|------|------|
| word | string | 原始输入文本 |
| translatedText | string | 翻译结果，单条失败时可能为空 |
| success | boolean | 单条翻译是否成功 |
| message | string | 单条失败原因，成功时为 `null` |

失败示例（HTTP 401 / 400）：

```json
{ "success": false, "message": "unauthorized", "data": null }
{ "success": false, "message": "invalid request", "data": null }
{ "success": false, "message": "word too long", "data": null }
```

### 调用示例

```bash
curl -X POST http://localhost:9898/api-blog/translate/word \
  -H "Content-Type: application/json" \
  -H "X-Token: ${INTERNAL_TOKEN}" \
  -d '{"word":"hello"}'
```

---

## 2. 批量翻译 `POST /translate/batch`

一次提交多条文本，按腾讯 TMT 批量接口翻译。

### 请求

- Method：`POST`
- Headers：
  - `Content-Type: application/json`
  - `X-Token: <translate.token>`（必填）
- Body：

```json
{
  "words": ["hello", "world", "spring boot"]
}
```

| 字段 | 类型 | 必填 | 约束 |
|------|------|------|------|
| words | string[] | 是 | 非空数组；长度 ≤ 50；每个元素非空白；每个元素 trim 后长度 ≤ 200 |

### 响应

成功（HTTP 200）：

```json
{
  "success": true,
  "message": null,
  "data": [
    {
      "word": "hello",
      "translatedText": "你好",
      "success": true,
      "message": null
    },
    {
      "word": "world",
      "translatedText": "世界",
      "success": true,
      "message": null
    }
  ]
}
```

`data` 为 `TranslateItemResult[]`，顺序与请求 `words` 一一对应；单条失败不会影响整体 `success`，错误信息体现在元素的 `success`/`message` 字段。

失败示例（HTTP 401 / 400）：

```json
{ "success": false, "message": "unauthorized", "data": null }
{ "success": false, "message": "invalid request", "data": null }
{ "success": false, "message": "batch size exceeded", "data": null }
{ "success": false, "message": "word too long", "data": null }
```

### 调用示例

```bash
curl -X POST http://localhost:9898/api-blog/translate/batch \
  -H "Content-Type: application/json" \
  -H "X-Token: ${INTERNAL_TOKEN}" \
  -d '{"words":["hello","world"]}'
```

---

## 源码索引

- `TranslateController.translateWord` / `translateBatch` — `src/main/java/com/genesis/blog/webapp/controller/TranslateController.java`
- 鉴权组件 `TokenAuthenticator` — `src/main/java/com/genesis/blog/webapp/auth/TokenAuthenticator.java`
- 全局异常处理 `GlobalExceptionHandler` — `src/main/java/com/genesis/blog/webapp/exception/GlobalExceptionHandler.java`
- 配置项 `translate.allowed-origins` / `translate.token` — `src/main/resources/application.yml`
