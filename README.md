# TeacherTalkServer

TeacherTalk（大学生家教交流平台）的后端服务：Spring Boot 3 + Java 17 + Maven + MySQL 8 + MyBatis-Plus + JWT。

## 开发约定

动手前先读 [`AGENTS.md`](./AGENTS.md)。接口契约以
[`docs/api/openapi.yaml`](./docs/api/openapi.yaml) 为准，表结构和业务决策以
[`docs/backend-plan.md`](./docs/backend-plan.md) 为准。

`openapi.yaml` 由后端维护，客户端只读。VS Code 可以使用 `redhat.vscode-yaml`
和 `42Crunch.vscode-openapi` 两个插件查看和校验。

## 本地环境

| 工具 | 版本 | 说明 |
| --- | --- | --- |
| JDK | 17 | 已安装，需设置 `JAVA_HOME` |
| Maven | 3.9.9 | 使用项目自带 `mvnw`，首次运行会下载 Maven |
| MySQL | 8.0 | 本地实例，库名 `teachertalk` |
| IDE | IntelliJ IDEA | 打开本目录即可 |

## 工程配置

应用从环境变量读取本地数据库凭据，仓库中不保存密码。

| 环境变量 | 是否必填 | 默认值 | 用途 |
| --- | --- | --- | --- |
| `DB_URL` | 否 | `jdbc:mysql://localhost:3306/teachertalk?...` | MySQL 连接地址 |
| `DB_USERNAME` | 否 | `teachertalk_app` | 只拥有增删改查权限的应用账号 |
| `DB_PASSWORD` | 是 | 无 | 数据库密码 |
| `SERVER_PORT` | 否 | `8080` | 后端端口 |
| `DEV_USER_ID` | 否 | `1` | `local` Profile 下模拟的当前用户 ID |
| `UPLOAD_DIR` | 否 | `uploads` | 原图和缩略图保存目录 |
| `JWT_SECRET` | 是 | 无 | JWT 签名密钥，至少 32 字节 |
| `ALIYUN_ACCESS_KEY_ID` | 是 | 无 | 阿里云 RAM AccessKey ID |
| `ALIYUN_ACCESS_KEY_SECRET` | 是 | 无 | 阿里云 RAM AccessKey Secret |
| `ALIYUN_SMS_SIGN_NAME` | 是 | 无 | 号码认证赠送短信签名 |
| `ALIYUN_SMS_TEMPLATE_CODE` | 是 | 无 | 号码认证赠送短信模板 CODE |
| `ALIYUN_SMS_TEMPLATE_PARAM` | 是 | 无 | 阿里云模板变量，必须与实际模板一致，如 `{"code":"##code##","min":"5"}` |
| `ALIYUN_SMS_SCHEME_NAME` | 否 | 空 | 非默认认证方案名称 |
| `ALIYUN_SMS_ENDPOINT` | 否 | `dypnsapi.aliyuncs.com` | 号码认证 API 接入点 |
| `ALIYUN_SMS_REGION_ID` | 否 | `cn-hangzhou` | 号码认证 API 地域 |

PowerShell 当前窗口设置密码后启动：

```powershell
$env:DB_PASSWORD = "你的 MySQL 密码"
.\mvnw.cmd spring-boot:run
```

在 IntelliJ IDEA 中运行时，也可以把 `DB_PASSWORD` 加到 Run Configuration 的
Environment variables 中。不要把真实密码写入 `application.yml` 或提交到 Git。

## 真实认证与本地开发身份

默认 Profile 使用手机验证码登录注册和 JWT。`local` Profile 仍会由
`LocalDevUserInterceptor` 把 `/api/posts/**`、`/api/files` 和 `/api/users/me/avatar`
请求的当前用户固定为 `DEV_USER_ID`，
不会信任客户端传来的 `userId`。这是仅用于本地联调的临时机制，不是真实认证。
必须显式启用 Profile：

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
```

先执行以下脚本创建 ID 为 1 的本地测试用户：

```sql
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/local/seed_local_dev_user.sql;
```

不要在生产环境启用 `local` Profile。默认 Profile 下，帖子、图片上传和
`/api/auth/me` 接口由 JWT 拦截器保护。

## 当前进度

工程骨架包含 Spring Boot 启动类、统一响应体、分页结构、全局异常处理、MySQL/MyBatis-Plus
配置和 `Asia/Shanghai` 时区配置。当前已实现纯文字发帖、手机验证码注册登录、JWT 鉴权、
当前用户查询、图片上传、头像管理、带图发帖、帖子列表和帖子详情。

## 图片上传

接口需要登录，每张图片最大 2MB，只接受 JPG、PNG，图片单边不能超过 4096px。
服务端会同时保存原图并生成最长边 480px 的列表缩略图。

```powershell
$env:TOKEN = "<登录返回的 token>"
curl.exe -X POST http://127.0.0.1:8080/api/files `
  -H "Authorization: Bearer $env:TOKEN" `
  -F "file=@C:\path\to\test.jpg;type=image/jpeg"
```

预期 HTTP 200，响应中的 `data.url` 是原图地址，`data.thumbnailUrl` 是缩略图地址。
例如原图地址为 `/uploads/xxx.jpg` 时，可通过以下地址访问：

```text
http://电脑局域网IP:8080/uploads/xxx.jpg
http://电脑局域网IP:8080/uploads/xxx_thumb.jpg
```

上传目录由 `UPLOAD_DIR` 配置，默认是项目工作目录下的 `uploads/`，该目录不会提交到 Git。

## 头像管理

使用 `PUT /api/users/me/avatar` 上传或更换头像：

```powershell
curl.exe -X PUT http://127.0.0.1:8080/api/users/me/avatar `
  -H "Authorization: Bearer $env:TOKEN" `
  -F "file=@C:\path\to\avatar.jpg;type=image/jpeg"
```

预期 HTTP 200，响应中的 `data.avatarUrl` 是新头像地址。再次上传会替换头像，
并尽力删除上一组原图和缩略图。

恢复默认头像：

```powershell
curl.exe -X DELETE http://127.0.0.1:8080/api/users/me/avatar `
  -H "Authorization: Bearer $env:TOKEN"
```

预期 HTTP 200，响应中的 `data.avatarUrl` 为 `null`；重复删除也返回成功。

## 手机验证码登录注册

先请求验证码：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/auth/sms-code `
  -H "Content-Type: application/json" `
  -d '{"phone":"13800138000"}'
```

注册时 `nickname` 可传 `null`，后端会返回 `新用户+6位随机字符`：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/auth/register `
  -H "Content-Type: application/json" `
  -d '{"phone":"13800138000","code":"123456","nickname":null,"role":"STUDENT"}'
```

已注册用户登录：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/auth/login `
  -H "Content-Type: application/json" `
  -d '{"phone":"13800138000","code":"123456"}'
```

把登录响应中的 token 放入请求头：

```powershell
curl.exe http://127.0.0.1:8080/api/auth/me `
  -H "Authorization: Bearer <token>"
```

## 发布纯文字帖子

启动后端后执行：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/posts `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $env:TOKEN" `
  -d '{"title":"高数辅导经验分享","content":"这是我第一次发帖。"}'
```

预期 HTTP 200，响应中的 `code` 为 `0`，`data.id` 为新帖编号。标题或正文为空时返回 HTTP 400。

## 帖子列表

```powershell
curl.exe "http://127.0.0.1:8080/api/posts?page=1&size=20" `
  -H "Authorization: Bearer $env:TOKEN"
```

列表按发布时间倒序返回。`thumbnailUrls` 按图片顺序返回最多三张 480px 缩略图；
没有图片时返回空数组。

## 帖子详情

```powershell
curl.exe http://127.0.0.1:8080/api/posts/1 `
  -H "Authorization: Bearer $env:TOKEN"
```

预期 HTTP 200，`data.content` 是完整正文，`data.imageUrls` 按发帖时的顺序返回全部原图；
`liked`、`favorited` 表示当前登录用户是否已点赞、收藏。帖子不存在时返回 HTTP 404。

## 发布带图帖子

先调用 `/api/files` 上传图片，再把返回的原图 `url` 按展示顺序提交：

```json
{
  "title": "",
  "content": "这是帖子正文。",
  "imageUrls": [
    "/uploads/6c7319f1024f4cbf86de40a7ed34f28e.jpg"
  ]
}
```

图片最多 5 张，必须来自当前服务的上传接口；不能重复。带图发帖成功后会同时写入
`post` 和 `post_image`。标题可省略、传 `null` 或传空字符串，后端统一保存为 `""`。

## 初始化数据库

建表脚本位于 `src/main/resources/db/V1__init.sql`，当前包含用户表和论坛相关表。
手机验证码用户不需要密码，因此已经初始化过数据库的环境还需要执行
`src/main/resources/db/V2__sms_auth.sql`，将 `password_hash` 改为可空。
本机 MySQL 客户端没有加入 PATH，可在 PowerShell 中使用完整路径：

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p
```

登录后执行：

```sql
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V1__init.sql;
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V2__sms_auth.sql;
SHOW TABLES;
```

预期能看到 `user`、`post`、`post_image`、`post_like`、`post_favorite`、`post_comment`
共 6 张表。`created_at` / `updated_at` 由后端程序写入，不依赖数据库默认时间。

## 待补充

- 接口清单
