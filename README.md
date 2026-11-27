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
`LocalDevUserInterceptor` 把 `/api/posts/**`、`/api/files`、
`/api/users/me`、`/api/users/me/avatar` 和 `/api/users/me/cancel` 请求的当前用户固定为 `DEV_USER_ID`，
不会信任客户端传来的 `userId`。这是仅用于本地联调的临时机制，不是真实认证。
必须显式启用 Profile：

```powershell
$env:SPRING_PROFILES_ACTIVE = "local"
```

先执行以下脚本创建 ID 为 1 的本地测试用户：

```sql
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/local/seed_local_dev_user.sql;
```

不要在生产环境启用 `local` Profile。默认 Profile 下，帖子、需求单、图片上传、
头像管理、账号注销和 `/api/auth/me` 接口由 JWT 拦截器保护。

## 当前进度

工程骨架包含 Spring Boot 启动类、统一响应体、分页结构、全局异常处理、MySQL/MyBatis-Plus
配置和 `Asia/Shanghai` 时区配置。当前已实现纯文字发帖、手机验证码注册登录、JWT 鉴权、
当前用户查询、图片上传、头像管理、账号注销、带图发帖、帖子列表、帖子详情、点赞、
收藏、评论、我的帖子、我的收藏、帖子编辑、修改昵称，以及家教需求单发布、列表、详情、
接单、取消、完成和我的需求单。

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

## 修改昵称

修改当前登录用户的昵称：

```powershell
$env:TOKEN = "<登录返回的 token>"
curl.exe -X PUT http://127.0.0.1:8080/api/users/me `
  -H "Authorization: Bearer $env:TOKEN" `
  -H "Content-Type: application/json" `
  -d "{`"nickname`":`"新昵称`"}"
```

昵称去除首尾空白后必须为 2～20 个字符，允许重复。成功响应中的 `data` 是完整用户信息，
客户端应同步更新本地会话；重复提交相同昵称也返回成功。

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

## 注销账号

先请求当前账号绑定手机号的验证码：

```powershell
$env:PHONE = "13800138000"
curl.exe -X POST http://127.0.0.1:8080/api/auth/sms-code `
  -H "Content-Type: application/json" `
  -d "{`"phone`":`"$env:PHONE`"}"
```

收到验证码后注销账号：

```powershell
$env:CODE = "123456"
curl.exe -X POST http://127.0.0.1:8080/api/users/me/cancel `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $env:TOKEN" `
  -d "{`"code`":`"$env:CODE`"}"
```

预期 HTTP 200，`code` 为 `0`，`data` 为 `null`。注销后手机号、密码哈希和头像地址被清空，
昵称改为“已注销用户”，历史帖子与评论保留，原手机号可以重新注册。

注销后的旧 token 不能继续使用。再次请求 `/api/auth/me` 预期返回 HTTP 401：

```powershell
curl.exe http://127.0.0.1:8080/api/auth/me `
  -H "Authorization: Bearer $env:TOKEN"
```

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

## 我的帖子与收藏

分页查看自己发布的帖子：

```powershell
curl.exe "http://127.0.0.1:8080/api/posts/mine?page=1&size=10" `
  -H "Authorization: Bearer $env:TOKEN"
```

分页查看自己收藏的帖子：

```powershell
curl.exe "http://127.0.0.1:8080/api/posts/favorites?page=1&size=10" `
  -H "Authorization: Bearer $env:TOKEN"
```

两个接口都返回现有 `PostListItem` 结构。“我的帖子”按发布时间倒序，“我的收藏”按收藏时间倒序；
每项都保留当前用户对帖子的点赞和收藏状态。

## 编辑帖子

只有帖子作者可以编辑，标题、正文和图片会按请求内容整体替换：

```powershell
curl.exe -X PUT http://127.0.0.1:8080/api/posts/1 `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $env:TOKEN" `
  -d '{"title":"更新后的标题","content":"更新后的正文。","imageUrls":[]}'
```

预期 HTTP 200。`createdAt`、点赞数、收藏数和评论数保持不变，`updatedAt` 更新。
`imageUrls` 为空数组时清空全部配图；旧图片文件不会从磁盘删除。

## 帖子详情

```powershell
curl.exe http://127.0.0.1:8080/api/posts/1 `
  -H "Authorization: Bearer $env:TOKEN"
```

预期 HTTP 200，`data.content` 是完整正文，`data.imageUrls` 按发帖时的顺序返回全部原图；
`liked`、`favorited` 表示当前登录用户是否已点赞、收藏。帖子不存在时返回 HTTP 404。

## 点赞与收藏

点赞和取消点赞：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/posts/1/like `
  -H "Authorization: Bearer $env:TOKEN"

curl.exe -X DELETE http://127.0.0.1:8080/api/posts/1/like `
  -H "Authorization: Bearer $env:TOKEN"
```

收藏和取消收藏：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/posts/1/favorite `
  -H "Authorization: Bearer $env:TOKEN"

curl.exe -X DELETE http://127.0.0.1:8080/api/posts/1/favorite `
  -H "Authorization: Bearer $env:TOKEN"
```

四个操作都返回当前状态和最新计数。重复执行同一个操作仍返回 HTTP 200，但不会重复写入
关系记录或重复修改计数。

## 评论

分页查询评论：

```powershell
curl.exe "http://127.0.0.1:8080/api/posts/1/comments?page=1&size=10" `
  -H "Authorization: Bearer $env:TOKEN"
```

发布评论：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/posts/1/comments `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $env:TOKEN" `
  -d '{"content":"这篇帖子对我很有帮助。"}'
```

评论按发布时间正序返回，包含作者昵称和头像。发布成功后，帖子详情和列表中的
`commentCount` 会同步加一。评论内容去除首尾空白后必须为 1～500 个字符。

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

## 家教需求单

发布单学科需求，每周时间从 `startDate` 到 `endDate` 按周重复：

```powershell
curl.exe -X POST http://127.0.0.1:8080/api/demands `
  -H "Content-Type: application/json" `
  -H "Authorization: Bearer $env:TOKEN" `
  -d '{"title":"初二数学一对一辅导","subject":"MATH","grade":"JUNIOR_2","budget":120.00,"description":"主要补函数和几何。","startDate":"2026-12-01","endDate":"2026-12-31","teachingMode":"OFFLINE","location":"海淀区中关村附近","weeklySchedule":[{"dayOfWeek":"SATURDAY","startTime":"08:00","endTime":"10:00"},{"dayOfWeek":"SATURDAY","startTime":"14:00","endTime":"16:00"},{"dayOfWeek":"SUNDAY","startTime":"15:00","endTime":"17:00"}]}'
```

预期 HTTP 200。开始日期不能早于当天，结束日期不能早于开始日期；每周填写
1～14 个时间段，同一星期允许多个时间段但不能重复或重叠。线下和混合授课必须填写地点。

查询待接单需求：

```powershell
curl.exe "http://127.0.0.1:8080/api/demands?page=1&size=10&subject=MATH&status=PENDING&dayOfWeek=SATURDAY" `
  -H "Authorization: Bearer $env:TOKEN"
```

`subject` 和 `dayOfWeek` 可省略，`status` 默认 `PENDING`。已过结束日期或发布者已注销的需求
不会出现在公共列表。
详情、接单、取消和完成分别使用：

```text
GET  /api/demands/{id}
POST /api/demands/{id}/accept
POST /api/demands/{id}/cancel
POST /api/demands/{id}/complete
```

接单只能由 `STUDENT` 执行，且不能接自己发布的需求。两个学生并发接同一需求时只有一个成功，
另一个返回 HTTP 409。`PENDING` 只有发布者可以取消；`ACCEPTED` 双方都可以取消；
完成只能由发布者操作。

查询我的发布或我的接单：

```powershell
curl.exe "http://127.0.0.1:8080/api/demands/mine?type=published&page=1&size=10" `
  -H "Authorization: Bearer $env:TOKEN"

curl.exe "http://127.0.0.1:8080/api/demands/mine?type=accepted&page=1&size=10" `
  -H "Authorization: Bearer $env:TOKEN"
```

## 初始化数据库

建表脚本位于 `src/main/resources/db/`。`V1__init.sql` 包含用户表和论坛相关表。
手机验证码用户不需要密码，因此已经初始化过的环境还需要执行
`src/main/resources/db/V2__sms_auth.sql`。账号注销相关字段由
`V3__account_cancel.sql` 添加；需求单和每周时间表由 `V4__demand.sql` 添加。
V1 已同步包含账号状态字段。
本机 MySQL 客户端没有加入 PATH，可在 PowerShell 中使用完整路径：

```powershell
& 'C:\Program Files\MySQL\MySQL Server 8.0\bin\mysql.exe' -u root -p
```

登录后执行：

```sql
-- 全新环境：V1 已包含账号注销字段，执行 V1、V2 和 V4。
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V1__init.sql;
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V2__sms_auth.sql;
SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V4__demand.sql;
SHOW TABLES;

-- 历史上已经执行过 V1/V2 的环境，再执行 V3 和 V4：
-- SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V3__account_cancel.sql;
-- SOURCE C:/Users/feasycom/AndroidStudioProjects/TeacherTalkServer/src/main/resources/db/V4__demand.sql;
```

预期能看到 `user`、`post`、`post_image`、`post_like`、`post_favorite`、`post_comment`
、`demand`、`demand_schedule` 共 8 张表。`created_at` / `updated_at` 由后端程序写入，
不依赖数据库默认时间。

## 待补充

- 接口清单
