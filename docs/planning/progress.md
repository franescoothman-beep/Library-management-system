# 进度日志

> 当前状态（2026-12-20）：**实训 2「数据存储实现」已完成轻量三层版**——固定容量数组 + 字符串处理 + 控制台菜单 + `service.LibraryService` 业务层，134 个测试全部通过。此前按 JSON 持久化完成的版本是误读任务书的阶段性记录，已废弃并移除，仅保留在下文作历史说明。

## 2026-12-19 · 阶段 0–1 启动

- 读取 `实训1.doc`：通过 Word COM 转为 `_work/实训1_extracted.docx`，再用 python-docx 完整提取正文与表格（含 5 张表）。
- 读取评分表图片：确认三项提交物（源代码 Git/ZIP、Word 报告、5–8 分钟 MP4）。
- 探测远程仓库：经本地代理访问 GitHub API，确认仓库为 public、空仓库、默认分支 `main`；凭据可用。
- 探测工具链：JDK 21、Maven、Maven Central 可达；初始化本地仓库 `Library-management-system/`（`main`，remote origin 与仓库级代理已配置）。
- 输出六阶段开发计划与工作记忆文件。

## 2026-12-19 · 阶段 1 实现、验证与交付（已完成）

- **模型层**：在 `src/main/java/model/` 实现 `LibraryItem`（静态 `totalItems`、抽象 `getType/getDetails`、必填校验）、`BookCategory`（4 个枚举值 + 中文显示名）、`IBorrowable`、`IReturnable`、`Book`（借阅/归还/逾期/罚款，规则内聚）、`User`、`Student`、`Teacher`、`Librarian`（上限 0、内存馆藏增删查、`processFine` 两重载）。
- **测试**：`src/test/java/model/` 5 个测试类 + `TestSupport` 固定日期工具，共 56 个用例；`mvn -B test` 结果 `Tests run: 56, Failures: 0, Errors: 0, Skipped: 0`、`BUILD SUCCESS`。
- **演示**：`app.Stage1Demo` 使用固定借阅日 2026-03-01 10:00 与模拟当前日 2026-05-10 10:00，七个小节覆盖创建/多态/借阅资格与借期/上限拦截/逾期罚款/归还同步/馆藏管理。`java -jar target\library-0.1.0-stage1.jar` exit 0，中文 UTF-8 输出正常；罚款 3.00 / 40.00 / 20.00 / 8.00 元，归还后同步计数与罚款归零均符合预期。
- **提交与里程碑**：`c88a593`（pom + 9 个 model 类）、`f0ad1b2`（6 个测试文件 + Stage1Demo）、阶段 1 文档提交；附注标签 `stage1-framework` 已推送 GitHub，`main` 已同步。
- **交付物**：`README.md`、`docs/阶段1设计说明.md`；构建产物 `target/library-0.1.0-stage1.jar`（被 .gitignore 忽略，可本地重新生成）。

## 2026-12-19 · 阶段 2 首次尝试（历史记录：误按轻量三层 + JSON 实现，已废弃）

- 用户曾就分层问题回复“那就用轻量三层”。当时据此采用 `ui → service → repository`，Gson 2.11.0 + `maven-shade-plugin`，版本 `0.2.0-stage2`、主类 `ui.Stage2Demo`。
- 当时实现了 `repository`（`LibraryRepository`、`LibraryData`、`InMemoryLibraryRepository`、`LibraryJsonCodec`、`JsonFileLibraryRepository`）、`service`（`LibraryService`、`SampleData`）、`Book.restoreBorrowState`/`User.resetBorrowedCount`，新增 31 个测试，总计 87 个通过；曾生成 `data/library.json` 与备份。
- 提交 `1f22f71`、`0e55771` 与对应文档提交，并曾推送 `main` 与旧 `stage2-storage` 标签。
- **2026-12-20 核对《实训2.doc》后确认该方案不符合本阶段任务书**（任务书要求数组与字符串、四个管理/菜单类，不要求持久化）。以上代码、测试、依赖、数据与旧标签内容均已废弃，相关文件已从工作树移除；保留此条仅为记录偏差与纠正过程。

## 2026-12-20 · 阶段 2 按《实训2.doc》重做、验证与交付

- **依据与纠偏**：用户上传 `实训2.doc` 并要求“按阶段执行，这是阶段二要求”。用 Word COM 提取正文到 `_work/stage2_raw.txt` 并归一化为 `_work/stage2_text.txt`（439 段、5 表、13 个内嵌对象）。任务书原文：实验内容“使用数组和字符串实现基础数据管理功能”；验收要求 `BookManager`、`UserManager`、`Menu`、`LibrarySystem`，至少 100 本图书/50 个用户，处理数组越界，字符串搜索与格式化输出，所有访问只能通过方法。
- **清理**：删除 `src/main/java/repository`、`service`、`ui/Stage2Demo.java` 及对应 4 个测试；移除 Gson/shade；删除旧 `data/`；`pom.xml` 保留 JUnit 5.11.4 与 compiler/surefire/jar，版本 `0.2.0-stage2`，主类 `app.LibrarySystem`，运行期零依赖。
- **`manager.BookManager`**（248 行）：私有 `Book[100]` + `bookCount`，构造时加入 9 本示例图书（B001–B009，覆盖四类）；实现添加/删除/按 ID 查找/可借列表/已借列表/按用户查询/借阅/归还/显示全部/格式化单本/统计/初始化示例；容量满、重复 ID、空值、未找到、已借出/未借出等情况均有防护；删除前移压缩无空洞；返回数组均为精确长度副本；应还日期排序。
- **`manager.UserManager`**（261 行）：私有 `User[50]` + `userCount`，构造时加入 6 个示例用户（L001 管理员、T001/T002 教师、S001/S002/S003 学生）；实现添加/删除/按 ID 查找/按姓名忽略大小写包含搜索（先 trim 并转小写）/按类型忽略大小写筛选/更新姓名（trim + 校验）/显示全部/格式化/统计/获取副本；保护当前管理员与仍有借阅的用户不被删除。
- **`ui.Menu`**（656 行）：构造注入 `BookManager`、`UserManager`，可注入 `Scanner`；主菜单未登录为登录/图书浏览/退出；管理员与普通用户角色菜单分流；普通用户可借阅、归还、查看我的借阅、登出；管理员可增删图书与用户、查看全部、系统统计、登出；输入 `nextLine().trim()`，数字非法重试，越界提示，EOF 哨兵 `Integer.MIN_VALUE` 优雅退出；业务失败返回中文提示；管理员不能借书。
- **`app.LibrarySystem`**（46 行）：组装两个管理器与菜单，`start()` 打印标题、加载数量、欢迎语并进入主菜单；`main` 直接启动。
- **模型适配**：`User` 新增 `setName(String)`（非空白校验）；`Book` 移除 `restoreBorrowState`，借阅者引用恢复普通字段；`Librarian` 仅注释更新，阶段 1 的借期、可借资格、罚款、计数同步规则未改，阶段 1 测试全部回归通过。
- **新增测试 62 个**：`BookManagerTest` 14、`UserManagerTest` 14、`MenuTest` 32、`LibrarySystemTest` 2。覆盖容量满/越界、增删查找、删除前移与空位复用、借还/应还日期/按用户查询、格式化与统计、姓名搜索与类型筛选、改名校验、删除保护、返回副本、角色菜单、无效输入重试、EOF 退出、管理员增删用户/图书等。
- **最终测试**：`mvn -B clean verify` → `Tests run: 118, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`（日志 `_work/stage2-guide-test.log`、`_work/stage2-guide-verify.log`）。
- **构建产物**：`target/library-0.2.0-stage2.jar` 37,555 字节，纯 JDK 可执行。
- **四组交互演示**（`_work/stage2-demo-*-input.txt` / `*-output.txt` / `*-error.txt`，全部 exit=0、stderr 为空）：
  1. 浏览：主菜单选 2，显示 9 本示例图书后退出；
  2. 学生借还：`S001` 登录 → 借 `B001` 成功并显示应还日期 → 查看我的借阅 → 归还成功 → 登出 → 退出；
  3. 管理员维护：`L001` 登录 → 系统统计 → 添加/删除图书 `B100` → 添加/删除用户 `S010` → 显示全部用户 → 用户统计 → 退出；
  4. 非法输入：`abc` 提示后重试、学生借参考书 `B004` 被拒、无效菜单 `9` 提示后正常退出。
- **文档**：重写 `README.md`（阶段 2 说明、成果、技术栈、结构、运行、控制台操作、mermaid 分层图、演示证据、118 测试表、阶段 1 规则、路线图、已知边界）；整篇重写 `docs/阶段2设计说明.md`；`docs/项目开发计划.md` 升为 v1.2（阶段 2 WBS 2-1..2-9 全 ✅，阶段 3 改为以实训 3 指导书为准）；重写 `docs/planning/task_plan.md`、`findings.md`、本文件。
- **Git 交付**：实现、测试、文档分别提交并推送 `main`；`stage2-storage` 附注标签强制更正到最终阶段 2 文档提交并推送；远端 `main` 与标签指向以 `git ls-remote` 核验（见最终交付说明）。

## 2026-12-20 · 阶段 2 轻量三层增强、验证与交付

- **触发与方案**：用户表示“需要”轻量三层。确认不恢复 JSON/Repository，也不推翻任务书对 `BookManager`/`UserManager` 直接持有数组的要求；新增 `service.LibraryService` 作为业务层，形成 `app/ui → service → manager → model`。`LibraryService` 只持有两个管理类并通过公有方法访问数据，不直接读写数组。
- **业务层**（`src/main/java/service/LibraryService.java`，267 行）：默认构造创建示例数据；注入构造对空依赖抛 `NullPointerException`。实现登录 `trim`/空值、借阅资格预检（拒绝 `null`、管理员、达到上限）、仅本人归还、删除当前操作人保护、系统统计组合，以及图书/用户维护、搜索筛选、格式化与统计的委托。
- **表现层重构**：`ui.Menu` 移除 `manager` 导入，字段/构造器只接受 `LibraryService`（可注入 `Scanner`），全部调用改为业务层；`app.LibrarySystem` 作为组合根在构造器内局部创建 `BookManager`、`UserManager`，再创建 `LibraryService` 与 `Menu`，字段只保留业务层与菜单。`MenuTest` 的 setUp/runMenu 同步改为注入业务层，原 32 个菜单用例保持通过。
- **新增测试 16 个**：`service.LibraryServiceTest` 13 个（默认/注入构造、空依赖、登录、借阅拒绝与上限、参考书角色限制、仅本人/重复归还、删除保护、维护委托、搜索“小红”、类型筛选学生 4/教师 2、改名、防御副本、格式化、展示与系统统计顺序）；`architecture.LayeringTest` 3 个（表现层不依赖 `manager` 包；业务层字段恰为两个管理类且无数组；管理类保留数组/计数/容量及关键方法）。
- **编译修正**：`LayeringTest` 初版只声明 `throws NoSuchFieldException`，调用 `getMethod` 触发“未报告的异常 java.lang.NoSuchMethodException”，补全 `throws NoSuchFieldException, NoSuchMethodException` 后通过。
- **最终测试**：`mvn -B clean verify` → `Tests run: 134, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`（`_work/stage3-test3.log`、`_work/stage3-verify.log`）。阶段 1 模型 56 + 阶段 2 新增 78（BookManager 14、UserManager 14、Menu 32、LibrarySystem 2、LibraryService 13、Layering 3）。
- **构建产物**：`target/library-0.2.0-stage2.jar` 39,585 字节，纯 JDK 可执行。
- **四组交互演示**：`_work/stage3-demo-{browse,student,admin,invalid}-output.txt` / `-error.txt` 全部 exit 0、stderr 为空。脚本首次用 PowerShell 5.1 的 `ArgumentList`/`StandardInputEncoding` 失败；改用 `$psi.Arguments` + 标准输入流后因 Java 默认 GBK 输出出现乱码；追加 `-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8` 重跑后中文正常：
  1. 浏览：显示 9 本示例图书后退出；
  2. 学生借还：`S001` 登录 → 借 `B001` 成功，应还日期 `2027-02-18` → 归还成功 → 登出退出；
  3. 管理员维护：`L001` 登录 → 系统统计（图书 9/可借 9/已借 0、用户 6）→ 添加/删除 `B100` → 添加/删除 `S010` → 用户统计 6 → 退出；
  4. 非法输入：`abc` 提示后重试 → `S001` 借参考书 `B004` 被拒 → 主菜单 `9` 提示无效后退出。
- **文档**：重写 `README.md`、`docs/阶段2设计说明.md`（三层架构、职责、API、134 测试、78 新增、39 KB JAR、新日志与演示证据）；`docs/项目开发计划.md` 升为 v1.3（WBS 新增轻量三层增强，验收与回归基线更新）；重写 `docs/planning/task_plan.md`，更新 `findings.md` 第 6 节与本文件。
- **Git 交付**：代码与测试提交 `752842a refactor(stage2): introduce lightweight service layer`；文档随后单独提交 `34e7fca docs: document stage 2 lightweight three-tier architecture`；本地 `stage2-storage` 附注标签已更新到最终文档提交。远端推送失败：`git push origin main` 经配置代理 `http://127.0.0.1:7897` 连接 GitHub，300 秒后报 `Connection timed out`；随后对 GitHub 的多次连通性重试均超时。本地工作树干净、提交与标签完整，`main` 领先 `origin/main` 2 个提交；待网络恢复后推送 `main` 并强制推送更新后的标签，再用 `git ls-remote` 核验。

## 下一步（待用户提供阶段指导书后开始）

- **实训 3**：先读取对应 `.doc` 指导书再实施，不提前假设为集合/泛型/续借/历史等具体内容。
- **后续阶段**：按各自指导书执行异常处理、并发、系统整合与报告；课程最终提交物另含 Word 课程设计报告与 5–8 分钟 MP4 演示视频（当前阶段未开始）。
