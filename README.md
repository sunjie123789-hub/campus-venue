# 校园场馆预约系统 · 第 1 课

本包包含 Spring Boot 3.5.16、Java 21、MyBatis、Flyway、Vue 3 和 Vite 的开发骨架。仅用于本地练习，尚未实现正式鉴权、预约、OSS 和 DeepSeek。不要暴露到公网。原有完整交互原型位于 docs/prototype/index.html，frontend 是连接真实后端的开发页。

## 打开工程

将压缩包解压到 E:\develop\IdeaProjects，包内已有 campus-venue 根目录。若目标同名目录已存在，请另选空目录，避免覆盖。IDEA 打开 campus-venue，将 backend/pom.xml 添加为 Maven 项目。项目 SDK 和 Maven 运行 JDK 均选 21，Maven Home 选择 E:\develop\apache-maven-3.9.16。无需切换系统默认 JDK。

1. 在 IDEA 运行 CampusVenueApplication。浏览器打开 http://127.0.0.1:8080/api/health 应返回 {"status":"UP"}。此时不要求启动数据库。端口只监听本机。
2. 在 frontend 目录执行 npm.cmd ci，再执行 npm.cmd run dev，打开终端输出的本机 URL。页面通过 Vite 代理访问后端。首次下载依赖需要网络或完整缓存。
3. 后端测试运行 SmokeTest，前端构建使用 npm.cmd run build。若在终端运行 Maven，先将当前终端 JAVA_HOME 指向 JDK 21，再在 backend 执行 mvn test。若 mvn 未加入 PATH，使用 Maven 安装目录中的 bin/mvn.cmd。

## 准备本地练习数据库

先在独立 MySQL 测试实例创建空库 campus_demo。配置 IDEA 运行环境变量 DB_URL、DB_USER 和 DB_PASSWORD，不要将真实凭据写入仓库。第一次启动针对新空库设置 RUN_MIGRATIONS=true，Flyway 按序执行两个迁移。成功后可关闭该选项，再在同一个库执行 deploy/demo_seed.sql 一次，最后运行 deploy/verify.sql。已经手动执行过建表 SQL 的库不要重复初始化。默认未启用迁移，未自动连接你的已有业务库。

## 练习 01

在 backend/src/main/java/edu/campus/venue/catalog 依次打开 VenueMapper、VenueService、VenueController。按七处 TODO 完成学生端 GET /api/venues/{id}。VenueVO 已提供。不要返回密码、内部对象键等额外字段。

- 新建工程暂未注册该 GET 路由，访问返回 404 属预期。
- 完成后访问 /api/venues/1，演示库中应返回第一自习室，id 为字符串。
- 不存在或已停用的场馆应返回 404。先独立尝试，再检查空值判断是否在读取 enabled 之前。
- 完成后保留你的代码，下一次评审再补接口测试与统一异常处理。

docs 收录需求、数据库、API 及原型，deploy 收录本地演示脚本。不要在正式数据库执行演示脚本。
