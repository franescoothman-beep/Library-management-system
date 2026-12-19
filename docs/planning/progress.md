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

## 2026-12-19 · 阶段 2 实现、验证与交付（轻量三层）

- **用户决策**：对分层问题回复“那就用轻量三层”。采用 `ui → service → repository`、`model` 贯穿；不引入 Spring/MyBatis/数据库，Gson 2.11.0 负责 JSON 编解码并由 `maven-shade-plugin` 打进单一可执行 JAR；版本升至 `0.2.0-stage2`，主类 `ui.Stage2Demo`。
- **模型恢复能力**：`Book.restoreBorrowState(...)` 恢复借阅者/日期并重算可用状态；`User.resetBorrowedCount()` 清除派生计数；`Librarian.managedBooks` 仅作为阶段 1 指导书兼容目录，系统馆藏由 service + repository 统一管理。
- **仓储层**（`src/main/java/repository/`）：`LibraryRepository`、`LibraryData` 快照、`InMemoryLibraryRepository`、`LibraryJsonCodec`（私有 DTO、schemaVersion=1、UTF-8 中文不转义、拒绝未知类型/非法日期/缺字段）、`JsonFileLibraryRepository`（同目录临时文件 → 主文件存在时复制 `.bak` → 原子替换/回退普通替换 → finally 清理；主文件损坏/缺失且有有效备份则恢复并修复主文件；无可用备份给出明确异常）。
- **服务层**（`src/main/java/service/`）：`LibraryService` 提供 `getBooks/getUsers/findBookById/findUserById/addBook/addUser/removeBook/removeUser/borrowBook/returnBook/calculateFine`；加载时校验重复 ID、悬空借阅者、上限，并先清零再按借出图书重建 `borrowedCount`；每次成功变更立即保存，保存异常时逆操作回滚并重抛原异常；`SampleData` 仅在空馆藏写入 3 用户/4 图书种子。
- **演示**：`ui.Stage2Demo` 支持默认 `data/` 或命令行指定数据目录；首次生成种子，已有数据识别恢复；演示借阅 → 重启恢复计数 → 逾期罚款（3.00 / 40.00 元）→ 归还 → 再次重启计数归零且在馆。
- **测试**：新增 31 个（`BorrowStateRestoreTest` 5、`LibraryJsonCodecTest` 6、`JsonFileLibraryRepositoryTest` 8、`LibraryServiceTest` 12），总计 **87 个**。`mvn -B clean test` 与 `mvn -B clean verify` 均 `Tests run: 87, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`。
- **运行验证**：`target\library-0.2.0-stage2.jar`（358343 字节）在新目录（`_work/stage2-fresh-data`）首次运行 exit 0，写入种子并完成重启恢复演示；在已有 `data/` 上连续运行两次均 exit 0、输出“检测到已有数据：已从数据文件恢复馆藏。”且不重复追加种子。`data/library.json` 与 `data/library.json.bak` 已生成并被 `.gitignore` 忽略。
- **文档**：重写 `README.md`（技术栈、目录、快速开始、数据文件与 JSON 示例、保存/恢复机制、三层图、演示节选、87 测试表、路线图、已知边界）；新增 `docs/阶段2设计说明.md`（架构、Schema、流程、回滚、测试、验证证据、取舍与阶段 3 衔接）；同步 `docs/项目开发计划.md`（阶段 1、2 已完成，阶段 2 WBS 2-1..2-9 全 ✅，阶段 3 标为下一步）与 `docs/planning/task_plan.md`、`findings.md`。
- **提交**：`1f22f71 feat(storage): add lightweight three-tier JSON persistence`（.gitignore、pom.xml、Book/Librarian/User、repository/service/ui 共 13 文件）；`0e55771 test(storage): cover restore, codec, file recovery and service rollback`（4 个测试文件）；本次文档提交 `docs: complete stage 2 README, design notes and progress`。
- **已知边界**：尚未加业务级并发锁（阶段 5）、未建自定义异常与日志体系（阶段 4）、仓储仍用线性查找（阶段 3）；本阶段不实现登录/密码，`Stage2Demo` 是存储流程演示而非完整交互菜单。

## 下一步（待用户确认后开始）

- 阶段 3：集合优化与泛型应用——引入 `Map` 索引、`Set` 去重、泛型仓储/结果类型，支持搜索排序统计、续借与借阅历史；保持 JSON 数据兼容或提供迁移，保证现有 87 个测试回归通过。
- 阶段 4：异常体系与日志；阶段 5：并发控制与并发测试；阶段 6：登录与角色菜单、续借整合、Word 课程设计报告、5–8 分钟 MP4 演示视频、打包 ZIP 发布 `v1.0.0`。
