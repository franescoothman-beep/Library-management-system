# 进度日志

## 2026-12-19 · 阶段 0–1 启动

- 读取 `实训1.doc`：通过 Word COM 转为 `_work/实训1_extracted.docx`，再用 python-docx 完整提取正文与表格（提取结果 3.7K tokens，含 5 张表）。
- 读取评分表图片：确认三项提交物（源代码 Git/ZIP、Word 报告、5–8 分钟 MP4）。
- 探测远程仓库：经本地代理访问 GitHub API，确认仓库为 public、空仓库、默认分支 `main`；凭据可用。
- 探测工具链：JDK 21、IntelliJ 自带 Maven 3.9.11、Maven Central 可达。
- 初始化本地仓库 `Library-management-system/`（`main`，remote origin 已配置，仓库级代理已配置）。
- 输出六阶段开发计划与工作记忆文件。

## 待办 / 下一步

- ~~编写 `pom.xml` 与 model 层源码~~（已完成）
- ~~编写 JUnit 5 测试与 `Stage1Demo`~~（已完成）
- ~~构建、测试、运行演示~~（已完成）
- ~~分步提交推送并打 `stage1-framework` 标签~~（已完成，见下）

## 2026-12-19 · 阶段 1 实现、验证与交付

- **模型层**：在 `src/main/java/model/` 实现 `LibraryItem`（静态 `totalItems`、抽象 `getType/getDetails`、必填校验）、`BookCategory`（4 个枚举值 + 中文显示名）、`IBorrowable`、`IReturnable`、`Book`（借阅/归还/逾期/罚款，规则内聚）、`User`、`Student`、`Teacher`、`Librarian`（上限 0、内存馆藏增删查、`processFine` 两重载）。
- **测试**：`src/test/java/model/` 5 个测试类 + `TestSupport` 固定日期工具，共 56 个用例；`mvn -B test` 结果 `Tests run: 56, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`。
- **演示**：`app.Stage1Demo` 使用固定借阅日 2026-03-01 10:00 与模拟当前日 2026-05-10 10:00，七个小节覆盖创建/多态/借阅资格与借期/上限拦截/逾期罚款/归还同步/馆藏管理。`mvn -B -q package` 成功，`java -jar target\library-0.1.0-stage1.jar` exit 0，中文 UTF-8 输出正常；罚款 3.00 / 40.00 / 20.00 / 8.00 元，归还后用户计数 1/5 → 0/5、教师 2/10 → 0/10，归还后罚款 0.00 元，totalItems = 10。
- **提交**：`c88a593 feat(model): implement stage 1 OO domain model`（pom.xml + 9 个 model 类）；`f0ad1b2 test(model): add JUnit suite and stage 1 demo`（6 个测试文件 + Stage1Demo）；`docs: complete stage 1 README, design notes and progress`（README、阶段1设计说明、planning 更新）。
- **交付物**：`README.md`、`docs/阶段1设计说明.md`（含类图、核心代码说明、测试表、局限与阶段2衔接）；构建产物 `target/library-0.1.0-stage1.jar`（被 .gitignore 忽略，可本地重新生成）。
- **里程碑**：附注标签 `stage1-framework`，已推送 `main` 与标签到 GitHub。

## 下一步（待用户确认后开始）

- 阶段 2：数据存储实现——设计持久化文件格式与数据访问层（启动加载、变更保存、重启恢复），迁移管理员馆藏，处理借阅者引用与 `borrowedCount` 重建。
- 阶段 6 汇总时：将 `docs/阶段1设计说明.md` 等素材整理进 Word 课程设计报告，并录制 5–8 分钟 MP4 演示视频、打包 ZIP 发布 `v1.0.0`。
