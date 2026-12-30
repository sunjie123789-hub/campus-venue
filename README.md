# 校园场馆服务 · 核心业务联调版

## 新建演示库时设置密码

已有演示库无需重新导入。仅对新空库，在导入 deploy/demo_seed.sql 前用 BCrypt 生成演示密码哈希，在同一 MySQL 连接中先执行 SET @pwd = '替换为本地生成的 BCrypt 哈希'; 再运行脚本。请勿提交明文密码或实际哈希。运行 deploy 下的 Python 测试前，将本地演示密码设置在环境变量 CAMPUS_DEMO_PASSWORD 中。

## 先运行，再看代码

1. 在 campus-venue 项目根目录操作。停止原有占用 8080 的 Spring Boot 进程，启动本机 MySQL80。不要重复导入演示数据。
2. 如果已经在 campus_demo 执行 V1、V2 和 demo_seed.sql，可直接双击“启动项目.cmd”。输入本机有权访问 campus_demo 的 MySQL 用户名和密码（不回显）。不要把密码写在代码里。启动器仅向当前进程传递连接配置，不执行迁移。若本机禁止执行 PowerShell 脚本，用以下 IDEA 方式运行，无需修改安全策略。
3. IDEA 打开 backend/pom.xml，项目 SDK 21，运行 CampusVenueApplication，运行配置设置 DB_USER 和 DB_PASSWORD。默认连接 127.0.0.1:3306/campus_demo，若实际库不同再设置 DB_URL。默认 RUN_MIGRATIONS=false。运行打包好的 JAR 与运行 IDEA 源码二选一。
4. 浏览器打开 http://127.0.0.1:8080/ 。不要双击静态 index.html。演示库账号 student02、admin_all、admin_study 使用初始化时自行设置的演示密码。使用不同浏览器或普通窗口和隐私窗口分别登录。测试时用虚构数据，勿用默认账号公开部署。
5. 若没有演示库，先在新空库依次执行 backend/src/main/resources/db/migration 中 V1 和 V2、deploy/demo_seed.sql、deploy/verify.sql。手工初始化的库不要再开启 Flyway 自动迁移。自己建立的库需要有演示账号才能使用。应用会按访问日期补齐时段，并自动处理超时的待审核单。请仅连接练习库。

## 演示路线

学生选场馆、明天的日期和空位，填写用途并提交。管理员进入预约审核，核对用途后通过或填写驳回原因。学生打开站内消息，再到我的预约检查状态。打开时段管理测试锁定和解锁。管理员可以录入名单并签发一次性激活码，让新学生在登录页激活。admin_study 只能管理第一自习室。

## 工程说明

- backend 使用 Java 21、Spring Boot 3.5.16 和 MyBatis。控制器处理请求，业务实现负责事务和校验，Mapper 接口通过同包路径的 XML 执行 SQL。
- frontend 是真实 Vue 页面。执行 npm ci 和 npm run dev 开发；生产构建用 npm run build。将 dist 的内容整体替换 backend/src/main/resources/static 后再在 backend 执行 mvn package，更新根目录 campus-venue.jar。原 docs/prototype 仅供设计参考。
- docs 中的接口为规划稿。本版时段、消息、统计、后台列表及检修接口与规划的响应包装或路径存在差异，以当前源码为准。增加了 /api/admin/maintenance/slot 与 /api/admin/venues/{id}/hours。查询列表当前最多载入 100 个场馆。账号鉴权使用 HttpSession、MVC 拦截器与 BCrypt。此版本用于本地演示，尚未做上线安全审查。
- 已接入真实库的关键词查空位支持日期、上午/下午/晚上、靠窗和插座等条件，缺少日期或时间会追问。助手支持多轮查询、推荐、规则问答和可选 DeepSeek 解析。审核需人工确认。尚未接入 OSS、批量紧急检修、密码重置、跨馆汇总日历。图表使用原生柱形图。尚未部署 Ubuntu。

## 管理员操作日志

登录管理端，进入“操作日志”，可按授权场馆、操作人编号、操作类型和起止日期筛选预约审核与取消记录。日期按北京时间计算，含结束日。每页 10 条。该功能使用已有 audit_log 表，无需新增迁移。

## 原版 v2 回归测试记录（不含新增日志功能）

使用隔离 MySQL 8.0.25、JDK 21 和真实 HTTP 验证了分页、权限、激活码单次消费、账号禁用、创建和停用场馆、开放区间、检修、提交幂等、同时段冲突、审批与撤销、驳回、消息。20 个学生同时争用同一位置，1 个成功、19 个冲突。浏览器测试通过学生端 375px 提交、1280px 管理端通过、学生查看消息及管理员统计渲染。未使用你的日常数据库做写入测试。

deploy 下两个 Python 集成测试只可分别在全新、可丢弃的演示库运行，会写订单和变更数据。服务端口设置为 18438。check_api.py 使用 requests；browser_test.py 使用 Playwright 和 Chrome。不要在已有数据的库上运行。

## 公告、节假日和预约规则

管理员可在授权场馆发布、编辑和撤回公告，学生在预约页看到生效期内的公告。节假日按单个日期设置闭馆或特殊开放时间，也可恢复周规则。若与未来有效预约冲突，须先处理订单。单日设置使用 PUT /api/admin/venues/{id}/holidays/{date}，请求体示例为 {"closed":true}、{"closed":false,"openHour":9,"closeHour":17} 或 {"reset":true}。

具有 POLICY_EDIT 权限的管理员可发布全校规则，学生端日期列表随预约窗口更新。已有预约保留原取消截止时间。上述功能沿用现有表，无需重新导入演示库。更新后重启后端并刷新页面。

登录页照片来源：[Isaac Benhesed / Unsplash](https://unsplash.com/photos/people-inside-library-RqtElNpHcs8)。

## 后端阅读顺序

以 POST /api/reservations 为例，从 backend/src/main/java/edu/campus/venue 下的 controller/BookingController.java 进入，查看 dto/BookingSubmitDTO.java 和 service/BookingService.java，再阅读 service/impl/BookingServiceImpl.java 的 submit 方法。事务覆盖规则读取、加锁、幂等校验、预约写入和占位。entity/Reservation.java 保存写入参数，vo/BookingVO.java 定义响应。

mapper/BookingMapper.java 的 SQL 位于 backend/src/main/resources/edu/campus/venue/mapper/BookingMapper.xml。查询列表与总数共用 filters 条件。调整返回字段时请同步核对 record 的构造参数顺序。

WebConfig 注册 AccessInterceptor，会话和 CSRF 校验在拦截器中完成。PermissionService 校验场馆与专项权限。GlobalExceptionHandler 统一处理错误响应。ReservationExpiryTask 定时调用业务层处理过期预约。

测试使用 JDK 21。在 backend 目录执行 mvn clean test。LayerTest 和 SmokeTest 无需导入数据库。真实订单回归仍需独立的可丢弃演示库。

## 预约助手

学生登录后选择“预约助手”，输入“明天下午三点靠窗自习”，再输入“还要带插座”。选定候选项、填写用途后点击“核对预约”。只有点击“确认提交预约”才会提交。草稿五分钟内有效，不占用时段。修改条件、重新进入助手或退出登录会清除旧草稿。结果只显示部分候选，查询范围为前 100 个启用场馆。

默认在本地解析。若要演示模型解析，在启动后端前设置环境变量 DEEPSEEK_API_KEY，可用 DEEPSEEK_MODEL 指定模型。勾选后会向 DeepSeek 发送本轮输入和当前日期，可能产生 API 费用，请只使用虚构的演示信息。调用失败时自动切回本地解析。不会把订单、会话凭证或学生档案发送给模型。

当前使用单实例 HTTP 会话保存结构化条件、候选与待确认草稿，未用数据库持久化对话，重启后需重新查询。草稿确认复用 BookingService.submit，规则版本变更会要求重新核对。

## 推荐、用途检查与预约规则问答

- 学生在预约助手中查询，最多展示三项空位。日期、小时、类型、设施偏好先过滤，再依据本人近 30 天已开始且状态为 APPROVED 的订单排序。同馆每次加 3 分，同小时加 2 分，靠窗和插座匹配各加 1 分；同分按开始时间、资源编号和时段编号排序。设施以当前资源表为准。推荐不占位，最终可提交性仍取决于确认时的冲突与限额检查。
- 普通预约和助手确认都会检查用途。默认使用本地规则，命中明确禁止活动会拦截，其余标记 MANUAL。管理员在预约审核页核对用途。设置 PURPOSE_AI_ENABLED=true 且配置 DEEPSEEK_API_KEY 后，提交的用途会在本地替换常见号码、邮箱和带标签的个人信息，再交由外部模型分类，可能产生费用。脱敏并不完备，只使用虚构数据。模型异常、结果无效或不确定时转人工复核。PASS 仅代表内容初筛通过。
- 在预约助手切换到预约规则问答。知识库是 backend/src/main/resources/edu/campus/venue/booking-rules.tsv，每行以竖线分隔标题、检索词和模板。关键词检索最多取三条，结合当前策略填充数值，默认返回规则原文。选用 DeepSeek 后按检索结果生成答案，使用时请核对显示的依据。该知识库仅描述本系统行为，无正式校规。修改知识库后需重建并重启后端。

## 预约记录导出

管理员进入预约审核，按场馆、状态、起止日期筛选，点击“导出全部匹配记录 (.xlsx)”。日期首尾均包含，留空表示不限制该端。导出读取当前筛选框中的值，覆盖所有匹配页。学生账号、长订单号和驳回原因以文本写入。无结果时保留表头。

GET /api/admin/export 与列表复用 MyBatis 筛选片段，仅返回授权范围内的订单。每次成功生成文件时，按本次授权查询范围为每个涉及的场馆分别写一条 EXPORT 日志，共用追踪编号。超过单个工作表行数限制时请缩小日期范围。ExportTest 使用独立的 H2 内存库，无需导入演示数据。

## Redis 场馆缓存和滑动窗口限流

默认不连接 Redis。启动前设置 CAMPUS_REDIS_ENABLED=true 可开启共享缓存和限流。CAMPUS_REDIS_HOST 默认 127.0.0.1，CAMPUS_REDIS_PORT 默认 6379，CAMPUS_REDIS_PASSWORD 默认空。请给使用不同数据库的实例设置不同的 CAMPUS_REDIS_NAMESPACE，默认值为 campus-venue:demo。使用 IDEA 时先重新加载 backend/pom.xml，启动脚本使用的 JAR 已包含依赖。

启用后缓存已开放的场馆详情和无筛选条件、每页 20 或 100 条的首页，缓存时间 60 秒。新增、编辑和启停场馆的事务成功提交后切换缓存版本。时段、订单和授权仍查 MySQL。连接失败时跳过 Redis，5 秒后重试。失效通知失败时旧简介可能保留至过期。

| 入口 | 范围 | 每 60 秒请求上限 |
| --- | --- | ---: |
| 登录 | 客户端 IP | 60 |
| 普通预约与助手确认 | 同一用户共享 | 12 |
| 助手查询、推荐、问答、生成草稿 | 同一用户共享 | 30 |
| Excel 导出 | 每位管理员 | 6 |

Redis 模式使用有序集合和 Lua 原子操作。未开启或连接失败时使用进程内滑动窗口。两种模式计数独立，切换时不迁移历史。超过限制返回 429 和 Retry-After（秒）。限流用于控制频率，预约是否冲突由数据库事务保证。

deploy/check_api.py 必须使用全新、可丢弃的测试库。脚本会写入预约、更改权限和规则，并验证并发抢位、场馆缓存失效、助手确认和导出限流。启动 JAR 后可先访问 /api/health 和 /api/auth/csrf 核对业务接口是否已加载。
