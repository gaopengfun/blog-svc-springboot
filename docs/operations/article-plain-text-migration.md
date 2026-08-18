# 文章纯文本存量数据审计

旧版 `ArticleSanitizer` 使用 HTML Cleaner 处理 `title`、`summary`、`module` 和 `tag`。它可能把 `<`、`>`、`&` 写成 HTML 实体，也可能把 `Java <T>` 中的 `<T>` 当作标签删除。

当前实现只防止新写入继续被改写。存量数据没有版本标记，无法可靠区分清洗产生的 `&lt;` 与作者有意输入的实体，因此禁止在应用启动、查询或保存时自动解码。

## 审计

先备份 `article` 表，再用只读查询筛选包含常见实体的候选记录：

```sql
SELECT id, title, summary, module, tag, createTime, updateTime
FROM article
WHERE CONCAT_WS('', title, summary, module, tag)
      REGEXP '&(amp|lt|gt|quot|apos|#[0-9]+|#x[0-9A-Fa-f]+);'
ORDER BY id;
```

逐条对照文章原稿、历史备份或发布页面确认。对确认由旧清洗产生的实体只解码一次，并通过当前管理端重新保存；不要对整表执行通用 HTML unescape。

被旧清洗直接删除的 `<T>` 等片段无法从数据库值推导恢复，只能从原稿、备份或 Git 历史补回。完成后重新运行上述查询并人工确认仍命中的记录确实是作者希望保留的字面实体。
