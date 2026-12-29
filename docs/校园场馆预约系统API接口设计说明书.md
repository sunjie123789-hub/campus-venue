# 校园场馆预约系统 API 接口设计说明书

v1.0.0 接口补充说明 ｜ 需求 v1.1 · 架构与数据库 v1.1 ｜ 配套 campus-openapi.yaml

本阶段定义 60 个 HTTP 操作、55 条路径和 67 个命名数据模型。接口仍待实现。字段名、必填项、枚举和请求体以同版本 YAML 为准，本文说明跨接口规则、错误处理和验收步骤。第 8 节列出全部操作。

## 1. 联调约定

- 本地开发地址暂定为 http://localhost:8080/api。生产页面使用同源 /api。目录中的路径均省略 /api。普通请求与响应为 UTF-8 JSON，封面上传使用 multipart/form-data，导出返回 xlsx。成功返回 200，结构直接使用对应模型，不额外包 data。无业务数据时返回 {"success":true}。
- 使用北京时间。日期示例 2027-03-02，时间示例 2027-03-02T14:00:00+08:00。日期范围 from、to 首尾均含，时段左闭右开。所有 BIGINT 主键在 JSON 中用十进制字符串表示。version 为订单整数版本，Policy.version 是字符串规则主键，二者不能混用。
- 列表 page 从 1 开始，默认 size 为 20，最大 100。返回 items、page、size、total。无数据时 items 为空数组。可选字段无值时省略。查询范围为空默认全部授权记录。学生列表按预约日期倒序，后台待审核优先按开始时间升序，同一时间按订单号稳定排序。
- 对象不接受未声明字段。必填文本去除首尾空格后校验，密码保持输入原值。密码 8–64 字符且 UTF-8 不超过 72 字节。非空、长度和字段组合在服务端再次检查。PUT 更新资料按完整表单替换，可选字段省略视为清空。
- 在 Apifox 或其他支持 OpenAPI 3 的工具中新建测试项目，导入 YAML 文件，按实际服务端修改服务器地址。学生和管理员使用独立 Cookie 容器，避免第二次登录覆盖第一次会话。

## 2. 登录、会话与访问边界

1. 请求 GET /auth/csrf，保存响应 token，保留服务端设置的 Cookie。所有非 GET 请求都带 X-CSRF-TOKEN，包括登录、注册和重置密码。公开接口只免登录。
2. POST /auth/login 使用 JSON 账号密码。成功后接受新 JSESSIONID，再次取得当前会话的 CSRF 令牌。浏览器由同源 Cookie 管理会话，不向脚本暴露 HttpOnly 凭据。
3. GET /me 返回角色、授权场馆及专项授权，前端据此展示入口。每次请求服务端重新查验账号与授权，角色权限不由客户端传入。退出、禁用、改密或重置后旧会话失效。
4. 注册使用预录学号和一次性激活码，前端负责确认两次密码一致。管理员签发凭据时只返回一次明文，不缓存、不写日志、线下交付。重发使旧码失效，24 小时过期。重置码签发前线下核验身份并撤销原有会话。

| 身份 | 数据范围 |
| --- | --- |
| 学生 | 启用的场馆、自己的预约、消息和当前会话草稿，不得查询他人用途或身份 |
| 授权馆管理员 | 只操作已关联场馆。新增场馆时绑定创建者。无授权返回空列表，明确指定无权对象时拒绝 |
| STUDENT_MANAGE | 录入学生、发激活码、查询及禁用学生账号 |
| PASSWORD_RESET | 单独校验重置授权，不自动取得全部学生名单 |
| POLICY_EDIT | 读取和发布全校参数。无权改变场馆归属 |

全校日志按对应专项授权过滤。跨馆请求中任一目标越权则整批拒绝。后台订单、看板、统计和导出均从实际关联表反查授权范围，不能只相信 URL 参数。权限分配由初始化流程维护，不开放自助提权接口。

## 3. 首次联调示例

前提是后端已经启动，演示库已初始化。以下 ID 和日期只作样例，实际使用日历返回的可订时段，不能把场馆或座位编号当成 slotId。

### 3.1 学生查询并提交

以 student02 登录后先请求 GET /venues，再选择一个营业日请求 GET /venues/1/slots?date=2027-03-02。physicalState 表示物理状态，bookable 还考虑本人时间和额度。展示座位属性时按 resourceId 关联 resources。FREE 并不保证当前学生可订。

~~~http
POST /api/reservations HTTP/1.1
Content-Type: application/json
Cookie: JSESSIONID=<当前会话>
X-CSRF-TOKEN: <当前令牌>
Idempotency-Key: 7ab32f49-9932-4ace-bf05-d20936e131b6

{"slotId":"301","purpose":"复习高等数学"}
~~~

成功示例（Order）：

~~~json
{
  "id":"1031","venueId":"1","venueName":"第一自习室","resourceCode":"A01",
  "slotId":"301","startsAt":"2027-03-02T14:00:00+08:00",
  "endsAt":"2027-03-02T15:00:00+08:00","purpose":"复习高等数学",
  "status":"PENDING","version":0,"createdAt":"2027-03-01T10:00:00+08:00",
  "cancelDeadline":"2027-03-02T13:30:00+08:00","canCancel":true
}
~~~

同一次点击生成一个 UUID。超时重发复用原键与原请求体，同一学生同键同摘要返回原订单，同键不同内容返回 409。变更用途、选择其他时段或取消后重新申请均须新键。请求追踪号 requestId 只用于排错。

### 3.2 审核与取消

管理员另开会话查询 GET /admin/reservations?status=PENDING，再用详情中的 order.version 提交。MANUAL 必须显式复核后才允许通过。两个请求体为互斥示例。

~~~http
POST /api/admin/reservations/1031/review HTTP/1.1
Content-Type: application/json
X-CSRF-TOKEN: <管理员令牌>
Cookie: JSESSIONID=<管理员会话>

{"version":0,"decision":"APPROVE","contentVerified":true}
~~~

~~~json
{"version":0,"decision":"REJECT","reason":"请补充活动用途"}
~~~

审批成功后学生查询 GET /me/messages，并按消息 orderId 跳转本人订单。审批通过和驳回均发消息。学生 POST /reservations/1031/cancel 提交最新 version，省略原因时服务端填“本人取消”。版本过期时必须刷新并再次确认，不允许自动改为新版本重发。

| 现状 | 允许变更 | 校验和后果 |
| --- | --- | --- |
| PENDING | APPROVED、REJECTED、CANCELLED | 待审已占位。开始前可审核或本人取消。到点由系统驳回，不提供公开超时接口 |
| APPROVED | CANCELLED | 本人不晚于快照截止时刻，管理员紧急取消限未开始订单，须确认和原因 |
| CANCELLED、REJECTED | 无 | 不可重复处理；释放本单占位，新申请用新键 |

12:00 提交、14:00 开始的订单若按默认规则已通过，13:30:00 可取消，13:30:01 拒绝。待审核单不受这一提前量限制。服务端事务中同步更新原状态、版本、有效占位、消息与日志。

## 4. 管理操作和冲突规则

- **开放规则**　先 POST /admin/rules/preview，传 venueIds 与完整 rules，再向 PUT /admin/rules 提交同一内容和 previewDigest。每条规则在 isoDay（周一为 1）和 specialDate 中二选一。闭馆省略小时，否则 0 ≤ openHour < closeHour ≤ 24。周规则缺失默认关闭，例外日优先。预览包含冲突或摘要过期时拒绝保存。摘要由服务端根据规范化请求、授权和数据版本计算，提交时重新计算。
- **普通检修**　targets 包含日期、场馆、起止小时，省略 resourceIds 表示全馆，空数组无效。锁定必须填原因，冲突整批拒绝。解锁不修改停用、闭馆状态或恢复已取消订单。
- **紧急检修**　POST /admin/maintenance/preview 返回受影响订单、短期凭据及过期时间。二次确认仅提交 token。服务端复核操作者、实际授权、范围、规则和全部订单版本。若订单被调换，即使总数相同也拒绝。成功时批量取消、锁定、通知和日志同事务提交。单笔紧急取消另用管理员取消接口，不自动锁馆。
- **参数管理**　expectedVersion 来自 GET /admin/policy。默认窗口 7 天、每日 3 小时、同时待审 3 单、已通过取消提前量 30 分钟。发布新版本仅影响新申请。历史订单的截止时间始终使用快照。
- **统计口径**　记录列表、柱状图与导出均按预约日、状态、授权场馆组合过滤，统计不分页，包含已取消和驳回。看板只展示指定日期，停用且未占用的资源计入 unavailable。已占和锁定不重复计数。导出失败返回 JSON 错误，成功使用 xlsx 文件流。
- **选做封面**　op060 传 multipart 的 file，服务端验证实际 JPEG 或 PNG 格式及 5 MB 上限，上传到阿里云 OSS。响应 coverUrl 供展示，过期后刷新场馆详情。数据库保存 cover_key。普通资料接口如回传 coverUrl 不用于修改对象归属，禁止任意外部地址。

## 5. AI 确认与降级

外部推理由 Java 服务端调用 DeepSeek 官方 API。浏览器只使用现有 /assistant 接口，不传供应商密钥。

~~~mermaid
sequenceDiagram
  participant U as 学生
  participant A as 对话接口
  participant B as 预约服务
  U->>A: turns 输入明天下午靠窗，revision=0
  A-->>U: 返回条件、候选项和新 revision
  U->>A: turns 追加带插座及当前 revision
  A-->>U: 返回更新后的候选项
  U->>A: drafts 提交 slotId、用途和 revision
  A-->>U: 返回确认卡片，五分钟有效
  U->>B: 本人点击 confirm
  B-->>U: 真实订单号或冲突原因
~~~

revision 表示当前对话条件版本。初始为 0，变更条件后旧卡片失效。主动清空或退出后不得复用旧卡片。草稿不占位，确认接口无需请求体，使用草稿 UUID 作为提交标识。只允许本人同会话确认，成功重试返回原订单。候选被占用时不得自动替换。

模型只负责解析和解释；推荐过滤、条件检查和真实下单由服务端执行。模型单次最长等待 5 秒。解析失败可返回 200 与 FALLBACK 状态供手工筛选。明确违规拒绝且不建单，审核无法判断时标记 MANUAL 等待人工复核。聊天、网页与 AI 确认共用预约和额度校验。

## 6. 错误协议

~~~json
{"code":"SLOT_TAKEN","message":"该时段刚被预约，请重新选择。","requestId":"req-demo-1031"}
~~~

| HTTP | 建议业务码 | 前端处理 |
| --- | --- | --- |
| 400 | INVALID_INPUT、CONTENT_BLOCKED | 标记输入问题，保留可修改内容 |
| 401 | SESSION_EXPIRED | 清除本地身份，重新登录 |
| 403 | FORBIDDEN、CSRF_INVALID、ACCOUNT_DISABLED | 区分权限、令牌和禁用，不能盲目重发写操作 |
| 404 | NOT_FOUND | 统一处理不存在或不应看见的个人记录 |
| 409 | SLOT_TAKEN、SLOT_LOCKED、TIME_CONFLICT | 刷新余位，不自动改订 |
| 409 | DAILY_LIMIT、PENDING_LIMIT、CANCEL_TOO_LATE | 显示额度或截止原因 |
| 409 | VERSION_CONFLICT、PREVIEW_STALE、DRAFT_EXPIRED | 拉取最新详情或重新预览 |
| 409 | IDEMPOTENCY_MISMATCH | 拒绝同键不同内容，待用户重新确认 |
| 429、500 | RATE_LIMITED、INTERNAL_ERROR | 暂停请求，凭追踪号排查；下单结果不明时只用原键重试 |

## 7. 验收清单

| 需求用例 | 联调重点 |
| --- | --- |
| T01、T10、T17、T18 | 未激活、禁用、跨账号消息读取、分馆越权、专项权限与导出 |
| T02、T03、T08、T15、T21–T23 | 日期边界、空白用途、闭馆、锁定和预约竞争、检修预览过期与参数快照 |
| T04、T05、T19 | 20 个独立学生会话使用不同键抢同一时段，只有一单；同一学生相同时刻跨馆及不同时间并发超额均受限 |
| T06、T07、T09、T20 | 状态版本、超时补偿、取消秒级边界、消息去重 |
| T11、T16 | 图表总数、跨页导出与上传格式 |
| T12–T14、T24、T25 | 解析、推荐、复核、旧卡片、重复确认和候选被抢占 |

## 8. 全部接口目录

| 编号 | 模块 | 方法与路径 | 功能 | 访问范围 |
| --- | --- | --- | --- | --- |
| op001 | 登录与身份 | `GET /auth/csrf` | 获取防伪令牌 | 公开 |
| op002 | 登录与身份 | `POST /auth/register` | 激活并注册 | 公开 |
| op003 | 登录与身份 | `POST /auth/login` | 账号密码登录 | 公开 |
| op004 | 登录与身份 | `POST /auth/reset` | 使用一次性重置码 | 公开 |
| op005 | 登录与身份 | `POST /auth/logout` | 退出并清除会话 | 已登录 |
| op006 | 登录与身份 | `GET /me` | 我的资料与授权 | 已登录 |
| op007 | 登录与身份 | `PUT /me/password` | 校验原密码并改密 | 已登录 |
| op008 | 场馆与日历 | `GET /venues` | 分页浏览启用场馆 | 学生 |
| op009 | 场馆与日历 | `GET /venues/{id}` | 场馆详情 | 学生 |
| op010 | 场馆与日历 | `GET /venues/{id}/announcements` | 生效公告 | 学生 |
| op011 | 场馆与日历 | `GET /venues/{id}/rules` | 开放时间和例外 | 学生 |
| op012 | 场馆与日历 | `GET /venues/{id}/slots` | 日历及座位图 | 学生 |
| op013 | 场馆与日历 | `GET /booking-policy` | 当前预约限制 | 学生 |
| op014 | 预约与消息 | `POST /reservations` | 提交预约 | 学生 |
| op015 | 预约与消息 | `GET /me/reservations` | 我的预约 | 学生 |
| op016 | 预约与消息 | `GET /me/reservations/{id}` | 预约详情 | 学生 |
| op017 | 预约与消息 | `POST /reservations/{id}/cancel` | 本人取消 | 学生 |
| op018 | 预约与消息 | `GET /me/messages` | 消息和未读数 | 学生 |
| op019 | 预约与消息 | `PUT /me/messages/{id}/read` | 标记已读 | 学生 |
| op020 | 场馆维护 | `GET /admin/venues` | 管理范围内场馆 | 授权馆 |
| op021 | 场馆维护 | `POST /admin/venues` | 新增场馆并绑定创建人 | 管理员 |
| op022 | 场馆维护 | `PUT /admin/venues/{id}` | 更新场馆资料 | 授权馆 |
| op023 | 场馆维护 | `PUT /admin/venues/{id}/enabled` | 停用或恢复场馆 | 授权馆 |
| op024 | 场馆维护 | `GET /admin/venues/{id}/resources` | 列出全部资源 | 授权馆 |
| op025 | 场馆维护 | `POST /admin/venues/{id}/resources` | 批量新增资源 | 授权馆 |
| op026 | 场馆维护 | `PUT /admin/resources/{id}` | 修改资源属性 | 授权馆 |
| op027 | 场馆维护 | `PUT /admin/resources/{id}/enabled` | 停用或恢复资源 | 授权馆 |
| op028 | 场馆维护 | `GET /admin/venues/{id}/announcements` | 查询公告 | 授权馆 |
| op029 | 场馆维护 | `POST /admin/venues/{id}/announcements` | 发布公告 | 授权馆 |
| op030 | 场馆维护 | `PUT /admin/announcements/{id}` | 修改公告 | 授权馆 |
| op031 | 场馆维护 | `POST /admin/announcements/{id}/withdraw` | 撤回公告 | 授权馆 |
| op032 | 开放与检修 | `GET /admin/venues/{id}/rules` | 读取周规则与指定日期例外 | 授权馆 |
| op033 | 开放与检修 | `POST /admin/rules/preview` | 预览规则替换影响 | 授权馆 |
| op034 | 开放与检修 | `PUT /admin/rules` | 批量替换开放规则 | 授权馆 |
| op035 | 开放与检修 | `GET /admin/venues/{id}/slots` | 管理端时段和检修详情 | 授权馆 |
| op036 | 开放与检修 | `POST /admin/maintenance/lock` | 普通锁定，冲突则整批拒绝 | 授权馆 |
| op037 | 开放与检修 | `POST /admin/maintenance/unlock` | 解除检修标记 | 授权馆 |
| op038 | 开放与检修 | `POST /admin/maintenance/preview` | 紧急检修预览 | 授权馆 |
| op039 | 开放与检修 | `POST /admin/maintenance/confirm` | 确认紧急取消及锁定 | 授权馆 |
| op040 | 审核与统计 | `GET /admin/reservations` | 预约记录查询 | 授权馆 |
| op041 | 审核与统计 | `GET /admin/reservations/{id}` | 审核详情 | 授权馆 |
| op042 | 审核与统计 | `POST /admin/reservations/{id}/review` | 审核预约 | 授权馆 |
| op043 | 审核与统计 | `POST /admin/reservations/{id}/cancel` | 管理员紧急取消 | 授权馆 |
| op044 | 审核与统计 | `GET /admin/board` | 全馆日看板 | 授权馆 |
| op045 | 审核与统计 | `GET /admin/statistics` | 总量和各馆柱状图 | 授权馆 |
| op046 | 审核与统计 | `GET /admin/export` | 导出全部匹配记录（P2） | 授权馆 |
| op047 | 审核与统计 | `GET /admin/audit-logs` | 查询权限内日志 | 授权馆 |
| op048 | 学生管理与规则 | `GET /admin/students` | 学生名单与账号状态 | STUDENT_MANAGE |
| op049 | 学生管理与规则 | `POST /admin/students` | 录入学生名单 | STUDENT_MANAGE |
| op050 | 学生管理与规则 | `POST /admin/students/{studentNo}/activation-code` | 签发或重发激活码 | STUDENT_MANAGE |
| op051 | 学生管理与规则 | `PUT /admin/students/{studentNo}/enabled` | 禁用或恢复账号 | STUDENT_MANAGE |
| op052 | 学生管理与规则 | `POST /admin/students/{studentNo}/reset-code` | 核验身份后签发重置码 | PASSWORD_RESET |
| op053 | 学生管理与规则 | `GET /admin/policy` | 读取全校规则 | POLICY_EDIT |
| op054 | 学生管理与规则 | `PUT /admin/policy` | 发布新规则版本 | POLICY_EDIT |
| op055 | 智能助手 P1 | `POST /assistant/turns` | 追加条件或澄清 | 学生 |
| op056 | 智能助手 P1 | `GET /assistant/recommendations` | 最多三个推荐 | 学生 |
| op057 | 智能助手 P1 | `POST /assistant/drafts` | 生成确认卡片 | 学生 |
| op058 | 智能助手 P1 | `POST /assistant/drafts/{id}/confirm` | 本人点击确认后提交 | 学生 |
| op059 | 智能助手 P1 | `DELETE /assistant/context` | 清空条件并使旧草稿失效 | 学生 |
| op060 | 场馆维护 | `POST /admin/venues/{id}/cover` | 上传场馆封面（P2） | 授权馆 |
