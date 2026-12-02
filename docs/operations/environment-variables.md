# Linux 服务器环境变量配置

数据库、SFTP、腾讯云凭证与管理员 token 已全部改为从环境变量读取，`src/main/resources/application.yml` 中只保留 `${BLOG_DB_USERNAME}` 这类占位符，**不再提供默认值**。变量值必须在启动 Java 进程之前注入，否则应用启动失败。

本文给出 Linux 机器上从零配置的操作步骤。部署包内**不需要**再改 `application.yml`。

## 1. 需要配置的变量

| 变量 | 用途 | 缺失后果 |
| --- | --- | --- |
| `BLOG_DB_USERNAME` | MySQL 用户名 | 启动失败 |
| `BLOG_DB_PASSWORD` | MySQL 密码 | 启动失败 |
| `BLOG_SFTP_USERNAME` | 图片上传 SFTP 用户名 | 启动失败 |
| `BLOG_SFTP_PASSWORD` | 图片上传 SFTP 密码 | 启动失败 |
| `BLOG_ADMIN_TOKEN` | 写接口 `X-Token` 校验值（对应 `translate.token`） | 启动失败 |
| `TENCENT_SECRET_ID` | 腾讯云 TMT SecretId | 启动失败 |
| `TENCENT_SECRET_KEY` | 腾讯云 TMT SecretKey | 启动失败 |

`translate.tencent.region`（`ap-beijing`）与 endpoint 仍写在 `application.yml` 里，不需要环境变量。

> 注意到「启动失败」的边界：占位符缺失会在 Spring 创建数据源 bean 时抛异常，`RunApplication` 捕获后 `System.exit(1)`。但**值写错不会在启动时报错**——数据源被 `LazyConnectionDataSourceProxy` 包装，数据库连不上要等第一个查询才暴露；SFTP 和腾讯云凭证同理，要等第一次上传/翻译才校验。所以第 5 节的验证必须真正调用接口。

## 2. 推荐做法：独立 env 文件 + systemd

凭证集中放在 `/etc/blog-svc/blog.env`，文件归 root 所有、权限 `600`，不进部署包、不进 Git。

### 2.1 创建凭证文件

```bash
sudo mkdir -p /etc/blog-svc
sudo install -m 600 -o root -g root /dev/null /etc/blog-svc/blog.env
sudo vi /etc/blog-svc/blog.env
```

内容示例（把尖括号替换为真实值）：

```sh
BLOG_DB_USERNAME='<数据库用户名>'
BLOG_DB_PASSWORD='<数据库密码>'
BLOG_SFTP_USERNAME='<sftp用户名>'
BLOG_SFTP_PASSWORD='<sftp密码>'
BLOG_ADMIN_TOKEN='<管理端token>'
TENCENT_SECRET_ID='<腾讯云secretid>'
TENCENT_SECRET_KEY='<腾讯云secretkey>'
```

写法注意：

- **等号两边不能有空格**。
- 值一律用**单引号**包住，否则密码里的 `$`、`#`、空格、`!` 会被 shell 或 systemd 解释。这是本文件唯一需要记住的格式规则。
- 单引号内部不能再出现单引号；若密码本身含单引号，改用 systemd 的双引号 + `\` 转义，或重新生成一个不含单引号的密码。
- 不要用 `export` 前缀：systemd 的 `EnvironmentFile` 和 `set -a` 都会处理，写了反而容易在别处重复导出。

确认权限：

```bash
sudo ls -l /etc/blog-svc/blog.env
# 期望：-rw------- 1 root root ... /etc/blog-svc/blog.env
```

### 2.2 配置 systemd 服务

如果之前用 `bin/startup.sh` 起进程，建议改用 systemd：脚本把标准输出重定向到了 `/dev/null` 并在后台运行，启动失败时看不到任何报错，还会照样打印 `started successfully`。

新建 `/etc/systemd/system/blog-svc.service`：

```ini
[Unit]
Description=blog-svc-springboot
After=network-online.target
Wants=network-online.target

[Service]
Type=simple
User=<运行用户>
WorkingDirectory=/opt/blog-svc/api-blog-springboot/bin
EnvironmentFile=/etc/blog-svc/blog.env
Environment=JAVA_HOME=/usr/lib/jvm/java-8-openjdk-amd64
ExecStart=/usr/lib/jvm/java-8-openjdk-amd64/bin/java -Xms512m -Xmx512m \
  -classpath "/opt/blog-svc/api-blog-springboot:/opt/blog-svc/api-blog-springboot/lib/*" \
  com.genesis.blog.webapp.RunApplication start
Restart=on-failure
RestartSec=5
StandardOutput=journal
StandardError=journal
SuccessExitStatus=143

[Install]
WantedBy=multi-user.target
```

按实际环境调整的地方：

- `User`：进程运行用户（原脚本若由 root 执行就写 `root`）。环境变量文件是 root 600，非 root 用户读不到，需要同样把属主改为该用户，或把服务保持为 root。
- `WorkingDirectory` 与 `-classpath` 中的部署目录：换成部署包实际解压路径。`-classpath` 的第一段是包根目录（`application.yml`、`config/`、`mappers/` 都在这里），第二段是 `lib/*`。
- `JAVA_HOME` / `ExecStart` 里的 java 路径：`startup.sh` 原本用 `$JAVA_HOME8`，systemd 不读 shell 配置，必须写绝对路径。用 `readlink -f $(which java)` 确认。
- `ExecStart` 末尾的 `start` 参数不能丢，否则 `main` 直接返回，进程以 0 退出，看起来「启动成功」但端口没起来。

启用并启动：

```bash
sudo systemctl daemon-reload
sudo systemctl enable blog-svc
sudo systemctl start blog-svc
```

查看状态与最近日志：

```bash
sudo systemctl status blog-svc
sudo journalctl -u blog-svc -n 100 --no-pager
```

如果日志里出现 `Could not resolve placeholder 'BLOG_xxx'` 或 `translate config missing required properties`，说明对应变量没被读到：先确认 `EnvironmentFile` 路径、文件权限和服务运行用户。

### 2.3 不迁移 systemd 的临时方案

仍需用 `bin/startup.sh` 时，在脚本里 `source` 凭证文件。注意部署包每次重新解压都会覆盖 `bin/`，这行改动会丢失，需要在每次部署后补回，因此只建议临时使用。

编辑 `bin/startup.sh`，在 `#!/bin/sh` 之后、`java` 之前加入：

```sh
set -a
. /etc/blog-svc/blog.env
set +a
```

`set -a` 的作用是把文件中未声明的变量自动 `export` 给子进程；没有它，脚本里的赋值对 `java` 不可见。

另外建议把启动行里的 `>/dev/null 2>&1` 改成 `>>/var/log/blog-svc/startup.log 2>&1`，否则启动失败无迹可查。`startup.sh` 使用 `CURRENT_DIR=$(pwd)`，必须在 `bin` 目录下执行：

```bash
cd /opt/blog-svc/api-blog-springboot/bin
sh startup.sh <实例名>
```

## 3. 只在当前终端临时验证

不落盘、只对当前 shell 生效，适合首次联调：

```bash
set -a
. /etc/blog-svc/blog.env
set +a
cd /opt/blog-svc/api-blog-springboot/bin
sh startup.sh test
```

关闭终端后变量消失，重启机器也不会恢复。

## 4. 不要做的做法

- 不要把凭证写进 `~/.bashrc`、`/etc/profile` 或 `/etc/environment`：所有用户/进程都能读到，且容器化或切换用户时容易失效。
- 不要把凭证写回 `application.yml` 或提交到仓库；部署包里的 `application.yml` 保持占位符即可。
- 不要在命令行用 `java -DBLOG_DB_PASSWORD=xxx` 传值：会出现在 `ps` 输出里，也会被 shell 历史记录。
- 不要把 `blog.env` 内容贴进聊天、工单或日志；排障时只看变量名是否存在，不看值。
- 历史提交里存在旧明文凭证，本文档只解决新部署的取值方式，**旧密码与密钥仍需轮换**（数据库、SFTP、管理端 token、腾讯云 SecretId/SecretKey）。

## 5. 验证

按顺序做，前一步通过再做下一步。

**1) 进程与端口**

```bash
sudo systemctl status blog-svc
ss -lntp | grep 9898
```

期望服务为 `active (running)`，9898 端口处于 `LISTEN`。

**2) 数据库凭证（会真正建连接）**

`/article/getSimple` 是公开接口，会查询 `article` 表：

```bash
curl -s 'http://127.0.0.1:9898/api-blog/article/getSimple?status=1' | head -c 300
```

返回 JSON 数组（哪怕是 `[]`）说明连接正常。若返回 500，到 `journalctl` 里找 `Access denied` / `Communications link failure` 之类的异常，基本就是 `BLOG_DB_*` 不对。

**3) 管理员 token 与数据库写链路**

用当前 shell 里的 token 发一次翻译请求，token 不会打印到终端：

```bash
curl -s -X POST 'http://127.0.0.1:9898/api-blog/translate/word' \
  -H "X-Token: $BLOG_ADMIN_TOKEN" \
  -H 'Content-Type: application/json' \
  -d '{"word":"hello"}'
```

（请求体字段以 `docs/api/translate.md` 为准，只有 `word`。）返回业务体而非 401 说明 token 生效；同时能验证腾讯云 `TENCENT_SECRET_*` 是否正确——如果返回鉴权失败，检查 SecretId/SecretKey。

**4) SFTP 凭证（可选）**

只有图片上传会用到 `BLOG_SFTP_*`，可等实际传图时再确认；失败时接口返回 500，日志里能看到 `Auth fail` 一类的 SFTP 异常。

## 6. 修改密码 / 轮换凭证

1. 在数据库、SFTP、腾讯云控制台、管理端前端配置中先完成新值的启用（保留旧值可用）。
2. 编辑 `/etc/blog-svc/blog.env` 中的对应变量。
3. `sudo systemctl restart blog-svc`。
4. 按第 5 节复验。
5. 确认无误后，再在各自控制台禁用旧凭证。

前端 `blog-next` 的 `BLOG_ADMIN_TOKEN` 存在用户 `sessionStorage` 的 `blog-admin-token` 中；轮换后旧页面会在下一次写请求收到 401/403 并清除 token，需要用户重新输入。应提前告知使用者。