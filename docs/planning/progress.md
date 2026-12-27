# 进度日志

> 当前状态（2026-12-26）：**实训 4「异常处理与系统健壮性」已完成**——5 个自定义受检异常、统一 `LibraryException` 根类、数据层/业务层异常契约与表现层中文提示，保留轻量三层和阶段 3 的集合/泛型设计；148 个测试全部通过，版本 `0.4.0-stage4`。阶段 1–3 的规则与功能全部保持回归通过。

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
- **Git 交付**：代码与测试提交 `752842a refactor(stage2): introduce lightweight service layer`；文档随后单独提交 `34e7fca docs: document stage 2 lightweight three-tier architecture`。首次推送时配置代理 `http://127.0.0.1:7897` 连接 GitHub 超时；检查发现 `verge-mihomo` 进程已退出、端口无监听。重新启动 Clash Verge 恢复代理后，`git push origin main` 成功，`stage2-storage` 附注标签强制更新到最终文档提交并推送成功，`git ls-remote origin main refs/tags/stage2-storage` 核验远端与本地一致，工作树干净。

## 2026-12-20 · 阶段 3 集合优化与泛型应用：实现、验证与交付

- **依据**：用户上传 `实训3.doc` 并要求“按阶段进行，现在是阶段3”。用 Word COM 提取正文到 `_work/stage3_guide.txt`（889 行），另导出 3 张表文本逐条核对。要求：使用 `List` 存储、`Map` 编号索引、`Set` 排序去重（可选演示）、泛型容器与集合操作优化；未要求续借/借阅历史/持久化/异常/并发，不提前实现。
- **泛型容器**：新增 `src/main/java/util/GenericContainer.java`（泛型类 `GenericContainer<T>`）：`ArrayList<T>` 存储；名称 `null` 抛 NPE；`add` 拒绝 null、允许重复；`remove` 删除首个 equals 匹配；`size`、`getName`、`getElements` 快照。
- **`manager.BookManager`**：重写为 `List<Book> bookList`、`Map<String, Book> bookIdIndex`、`GenericContainer<Book> bookContainer`；三结构在增删时同步；保留 9 本示例图书、借还委托、删除保护、格式化与统计；查询改为 Stream 返回新 `List`，按用户查询仍按应还日期升序；统计输出“泛型容器中的图书数量”。
- **`manager.UserManager`**：重写为 `List<User> userList`、`Map<String, User> userIdIndex`、`GenericContainer<User> userContainer`；保留 6 个示例用户、改名校验、删除保护、格式化与统计；Stream 姓名模糊搜索（trim+小写+contains）与类型筛选；新增 `demonstrateTreeSet()`：`TreeSet<User>` + `Comparator.comparing(User::getName)` 排序去重，不改变原列表；统计输出“泛型容器中的用户数量”。
- **业务层**：`service.LibraryService` 查询方法签名改为 `List`，新增 `demonstrateUserTreeSet()` 委托；字段仍只持有两个管理类；登录、借阅资格、仅本人归还、删除当前操作人保护、统计组合保持。
- **表现层**：`ui.Menu` 查询改用 `List`；管理员用户管理新增 `5. TreeSet 姓名排序演示`；重复添加提示去除容量上限；统计文案更新；`app.LibrarySystem` 启动标题改为“简易图书馆管理系统实训3”。`pom.xml` 版本 `0.3.0-stage3`，主类 `app.LibrarySystem`，无新增依赖。`model` 行为不变，`Librarian` 仅注释更新。
- **测试**：`BookManagerTest` 14、`UserManagerTest` 15、`MenuTest` 33、`LibrarySystemTest` 2、`LibraryServiceTest` 14、`LayeringTest` 4、`GenericContainerTest` 5、model 56，共 **143 个**。新增/适配覆盖：三结构同步、可超旧容量 100/50、Map 查找、Stream 查询快照隔离、TreeSet 排序去重不改原列表、TreeSet 菜单入口、泛型容器不同元素类型、分层字段类型检查。
- **首轮失败与修正**：`mvn -B test` 首轮 142 个中 2 个失败（`LibrarySystemTest` 旧标题“实训2”；`BookManagerTest` 删除后可用数应为 7 而非 8），修正断言并新增 TreeSet 菜单测试后，最终 143 个全绿。
- **最终测试**：`mvn -B clean package` → `Tests run: 143, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`（`_work/stage3-package.log`）；`target/library-0.3.0-stage3.jar` 42,087 字节。
- **四组 JAR 演示**（`_work/stage3-demo-{browse,student,admin,invalid}-output.txt` / `-error.txt`，全部 exit 0、stderr 为空）：
  1. 浏览：显示 9 本图书后退出；
  2. 学生借还：`S001` 借 `B001` 成功，应还 `2027-02-18`，查看我的借阅，归还成功，再次查看为空，登出退出；
  3. 管理员维护：`L001` 添加/删除 `B100`，用户管理 `5` TreeSet 演示 6 人，添加/删除 `S010`，用户统计 7→6，系统统计容器图书 9/用户 6，登出退出；
  4. 非法输入：`abc` 提示重试、`9` 提示无效、`S999` 提示未找到，正常退出。
- **文档**：重写 `README.md`；新增 `docs/阶段3设计说明.md`；`docs/项目开发计划.md` 升为 v1.4（阶段 3 已完成 WBS、验收与证据）；重写 `docs/planning/task_plan.md`；更新 `docs/planning/findings.md` 第 7 节与本文件。
- **Git 交付**：审查 `git status` / `git diff --check` 后分两步提交——代码与测试 `9896c7b feat: implement stage 3 collections and generics`，文档单独提交 `docs: document stage 3 collections and generics`；推送 `main`，创建并推送附注标签 `stage3-collections` 指向最终文档提交，并用 `git ls-remote` 核验远端 `main` 与标签指向一致，工作树干净。

## 2026-12-26 · 阶段 4 异常处理与系统健壮性：实现、验证与交付

- **依据**：用户上传 `实训4.doc` 并要求“开始阶段4”。用 Word COM 提取正文到 `_work/stage4_guide.txt`，导出表格文本逐条核对。要求：至少 4 个自定义受检异常（统一 `LibraryException extends Exception`）、数据层/业务层按契约抛出、`Menu` 所有相关调用点捕获并输出友好中文提示且不打印堆栈、`assert` 可选；不提前实现日志框架/并发/持久化。
- **异常体系**：新增 `src/main/java/exception/` 5 个类。`LibraryException(String message)` 为受检根类；`BookNotFoundException(String bookId)` 消息 `未找到图书，图书ID：…`；`UserNotFoundException(String userId)` 消息 `未找到用户，用户ID：…`；`BookNotAvailableException(String bookId)` 消息 `图书不可借阅，图书ID：…`；`BorrowLimitExceededException(String userId, int limit)` 消息 `用户 … 已达到借阅上限 … 本`。均保留 `serialVersionUID`。
- **`manager.BookManager`**：`addBook` 对 `null`/重复编号抛 `LibraryException`；`findBookById` 对 `null`/不存在抛 `BookNotFoundException`；`deleteBook` 未找到抛异常、已借出返回 `false`；`borrowBook` 未找到抛异常，用户 `null` 返回 `false`，已借出/管理员/领域规则拒绝抛 `BookNotAvailableException`，达到上限抛 `BorrowLimitExceededException`；`returnBook` 未找到抛异常、未借出返回 `false`。异常检查先于集合修改，保持 List/Map/GenericContainer 同步。
- **`manager.UserManager`**：`addUser` 空/重复抛 `LibraryException`；`findUserById`/`deleteUser`/`updateUser` 未找到抛 `UserNotFoundException`；删除仍有借阅返回 `false`；`updateUser` 空白姓名返回 `false` 且不修改。保留阶段 3 的 Stream 查询、TreeSet 演示、防御副本。
- **`service.LibraryService`**：声明并传递异常；`login` 捕获 `UserNotFoundException` 返回 `null`（保持登录失败界面约定），是唯一有意转换异常的方法；`borrowBook` 对 `null`/管理员返回 `false` 后委托；`returnBook` 先查找图书（不存在抛异常），非本人返回 `false`；`deleteUser` 对 `null` 编号/操作人或删除自己返回 `false`；其余维护/查询按契约委托。字段仍只有两个管理类。
- **`ui.Menu`**：在登录/借阅/归还/添加/删除等业务调用入口捕获异常；常见异常输出既有友好短句（`借阅失败：未找到该图书！`、`借阅失败：该图书当前不可借阅，或您不满足借阅条件！`、`借阅失败：您已达到借阅上限，无法继续借阅！`、`归还失败：未找到该图书！`、`删除失败：未找到该图书！`、`删除失败：未找到该用户！`、`删除失败：该用户仍有未归还的图书，无法删除！` 等）；`添加失败：`+`e.getMessage()`（重复编号显示 `添加失败：图书编号已存在：B001`/`添加失败：用户编号已存在：S001`）；不打印堆栈。清理添加图书/用户菜单中已不可达的旧 `else`。`app.LibrarySystem` 标题改“实训4”；`pom.xml` 版本 `0.4.0-stage4`。
- **测试**：新增 `exception/ExceptionContractTest` 4 个（继承层次/受检、消息含编号、消息含用户与上限、基类捕获子类）；`BookManagerTest` 14→15（新增异常路径/状态不变）；`UserManagerTest` 15、`LibraryServiceTest` 14、`MenuTest` 33、`LibrarySystemTest` 2 改造异常断言；model 56、LayeringTest 4、GenericContainerTest 5 回归。`mvn -B clean test` → **148 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**（阶段 3 基线 143，净增 5）。`mvn -B clean verify` BUILD SUCCESS，`target/library-0.4.0-stage4.jar` **46,685 字节**。
- **演示**：`_work/demos/stage4-{student,admin,input-errors}-{input,output,error}.txt`，JDK 21 以 UTF-8 参数运行 JAR，三组均 exit 0、stderr 为空、输出无异常类名/栈帧。学生异常覆盖借不存在图书、借不可借参考书、5 本成功、第 6 本达到上限、归还不存在图书；管理员异常覆盖重复添加图书/用户、删除不存在对象、删除已借出图书、删除仍有借阅用户；输入错误覆盖 `abc` 重试、无效菜单 `9`、不存在用户 `X999`、空串/空白用户编号。
- **文档**：重写 `README.md`（阶段 4、`0.4.0-stage4`、148 测试、46,685 字节 JAR、异常体系与演示证据）；新增 `docs/阶段4设计说明.md`；`docs/项目开发计划.md` 升为 v1.5（阶段 4 已完成 WBS/验收）；重写 `docs/planning/task_plan.md`，更新 `findings.md` 第 8 节与本文件。
- **Git 交付**：`git diff --check` 通过；代码与测试提交 `c324a42 feat: implement stage 4 exception handling`；文档单独提交 `docs: document stage 4 exception handling`（即 `stage4-exceptions` 标签所指提交）；推送 `main` 并创建、推送 `stage4-exceptions` 附注标签，`git ls-remote` 核验远端 `main` 与标签解引用后的提交均为当前文档提交，工作树干净。最终回归 `mvn -B clean verify`：148 tests 全绿、JAR 46,685 字节（`_work/stage4-final-verify.log`）。

## 2026-12-27 · 阶段 5 多线程与并发处理：实现、验证与交付

- **依据**：用户上传《实训5.doc》并按阶段执行。Word COM 提取正文到 `_work/stage5_guide.txt`，清理控制字符后保存 `_work/stage5_guide_clean.txt`，核对要求：`BorrowThread`（继承 `Thread`，构造 `(String,Book,User)`，随机休眠，检查与修改分离，3 线程可同时成功）、`SafeBorrowThread`（同构造，`synchronized` 锁定共享 `Book` 实例，锁覆盖检查与修改，仅 1 个线程成功）、`ThreadSafetyComparison`（独立 `main`，两组各 3 线程，第一组全部结束后间隔 1 秒再启动第二组，输出问题说明/解决方案/差异结论）。
- **实现范围**：新增 `src/main/java/thread/` 三个类，仅依赖 `model`；`BookManager`/`UserManager`/`LibraryService`/`Menu` 未改造成并发容器，主控制台仍按单线程使用。`pom.xml` 升 `0.5.0-stage5`；`app.LibrarySystem` 欢迎标题与 `app.LibrarySystemTest` 断言改“实训5”。
- **`thread.BorrowThread`**：字段 `private final Book book; private final User user;`；`MAX_INITIAL_DELAY_MILLIS=100L`、`PROCESSING_DELAY_MILLIS=400L`；`run()` 用 `ThreadLocalRandom` 随机休眠 0–100 ms，输出 `<线程名> 开始借阅《书名》...`，若 `book.isAvailable()` 为真则休眠 400 ms，再 `user.borrowItem()`、`book.setAvailable(false)`、`book.setBorrowerId(user.getId())` 并输出成功；失败输出已借出或达到上限；**无锁、修改前不复查**。为稳定复现竞态，教学演示不调用会重新校验的 `Book.borrow`，不写借阅日期，不用于真实业务；中断时恢复中断标志并输出被中断。
- **`thread.SafeBorrowThread`**：同一 `Book` 实例为锁；`synchronized (book) { if (book.isAvailable()) success = book.borrow(user, new Date()); else success = false; }`；输出在同步块外。成功时由 `Book.borrow` 完整更新借阅者、借出日期、应还日期、图书状态与用户借阅数；失败不改变状态。复用现有借阅规则，不复制上限/参考书/借期逻辑。
- **`thread.ThreadSafetyComparison`**：独立 `main`；`THREAD_COUNT=3`、`GROUP_PAUSE_MILLIS=1000L`；`testUnsafeBorrow()` 与 `testSafeBorrow()` 各新建演示图书和 3 个 `Student`，逐个 `start()`/`join()`，统计实际 `borrowedCount>0` 的用户数；第一组结束后休眠 1000 ms；输出两组标题、成功人数、是否在馆、各用户借阅数/实际借阅者、问题说明、解决方案与最终对比结论。不安全演示书名“并发借阅演示图书（不安全）”，安全演示“并发借阅演示图书（安全）”。
- **测试**：新增 `src/test/java/thread/ThreadSafetyTest.java` 7 个：线程类继承/构造/`run()` 契约、`ThreadSafetyComparison` 独立 `main`、不安全演示 3 线程成功人数≥2 且成功输出条数一致、安全演示恰好 1 人成功且借阅记录完整、已借出图书对两类线程都拒绝且状态不变、两个构造器拒绝空参数、对比入口输出包含标题/问题/方案/结论且人数正则匹配。首次 `mvn -B clean test` 为 155 个中 1 个失败（反射检查 `@Override`，该注解为 SOURCE retention 运行期不可见），删除该断言后全绿。最终 `mvn -B clean verify`：**155 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**；`target/library-0.5.0-stage5.jar` **53,449 字节**（阶段 4 基线 148，净增 7）。
- **演示**：独立入口 `java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp target/library-0.5.0-stage5.jar thread.ThreadSafetyComparison` 连续运行 3 次（全新 JVM）；全部 exit 0、stderr 0 字节；每次不安全成功人数 **3**、安全成功人数 **1**。run1 中三个不安全线程均输出成功；三个安全线程仅 `安全线程-1` 成功，其余失败；安全实际借阅者 `S-S1`，各用户数量 `S-S1=1, S-S2=0, S-S3=0`。日志：`_work/demos/stage5-comparison-run{1,2,3}-{output,error}.txt`（`_work` 被忽略）。
- **文档**：`README.md` 更新为阶段 5（155 测试、53,449 字节、对比演示命令与 3 次结果、并发边界）；新增 `docs/阶段5设计说明.md`；`docs/项目开发计划.md` 升 v1.6，阶段 5 WBS/验收/进度表已完成；重写 `docs/planning/task_plan.md`，追加 `findings.md` 第 9 节并更新本文件。
- **Git 交付**：最终 `mvn -B clean verify` 155 tests 全绿、JAR 53,449 字节（`_work/stage5-final-verify.log`），`git diff --check` 通过。代码与测试提交 `33004c4 feat: implement stage 5 multithreading and concurrency`；文档单独提交（即 `stage5-concurrency` 附注标签所指提交）。推送 `main`，创建并推送 `stage5-concurrency` 标签，`git ls-remote` 核验远端 `main` 与标签解引用后的提交均与本地最终文档提交一致，工作树干净。

## 下一步（待用户提供阶段指导书后开始）

- **实训 6**：先读取用户上传的《实训6》指导书再执行综合实训与系统整合，不提前假设具体内容；本阶段 **155 个测试**作为回归基线。
- **后续交付**：按指导书完成剩余阶段与报告；课程最终提交物另含 Word 课程设计报告与 5–8 分钟 MP4 演示视频（当前阶段未开始）。

## 2026-12-27 · 阶段 6 最终整合自测、修复、报告与交付状态（16:50 更新）

- **背景**：此前已完成首轮阶段 6 实现（181 个测试全绿、报告初稿 20 页），但继续按设计说明逐项对照源码时发现四处文档承诺未落地：学生/教师菜单缺少 `1. 浏览全部图书`；搜索空关键词直接返回未重输；修改仅编号处可取消且无效分类直接返回；空编号登录 WARN 与退出 SYSTEM 日志由 `Menu` 直接写，和“Menu 不直接写日志”矛盾。
- **修复**：
  - `ui.Menu`：普通用户菜单新增 `1. 浏览全部图书` 并路由到 `libraryService.displayAllBooks()`；搜索改为循环，空/全空白关键词提示“搜索失败：关键词不能为空，请重新输入！”后重输，`0` 取消，提示改为“编号/书名/作者/ISBN/分类，0 取消”；修改在书名/作者/ISBN/分类任一步 `0` 取消且不保存，分类非数字或越界循环提示“分类编号无效，请重新输入（0 取消，直接回车保留原分类）！”直至有效、回车保留或 `0` 取消；移除 `SystemLogger` 导入，空编号登录调用 `libraryService.login(id)` 由业务层记 WARN，删除用户先调 `libraryService.deleteUser(id, currentUser)` 再按结果提示。
  - `service.LibraryService.deleteUser`：删除当前操作人时记录 `WARN USER_DELETE`（不能删除当前登录的管理员账户，含用户ID）并返回 false。
  - `app.LibrarySystem.start()`：在 `menu.showMainMenu()` 返回后记录 `INFO SYSTEM 退出图书馆管理系统`；每次 `start()` 恰好一条启动与一条退出。
- **测试新增/调整**：`BookManagerStage6Test` 6→7（日志不可写时借阅/归还仍成功、历史完整）；`MenuStage6Test` 5→10（学生/教师浏览全部、空关键词重输至命中/取消、四步取消不改数据、无效分类重试后保存、界面不直接写日志）；`LibrarySystemTest` 2→3（入口启动/退出日志与日志不可写仍可运行）；总计 155→**188**（净增 33）。首轮新测试曾出现 3 个失败：旧测试输入顺序把“0”当成空搜索后的下一个菜单项（已按新语义调整输入）；退出日志断言误留在 Menu 测试（已移入口测试）；删除自身 WARN 未出现是因为 Menu 原先提前 return（已改为统一调用业务层）。修正后全绿。
- **最终构建**：`mvn -B clean verify` → **188 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**；`target/library-0.6.0-stage6.jar` **64,967 字节**（`_work/stage6-fix-verify.log`，Finished 15:54:49，Total time 7.105 s）。测试日志隔离在 `target/test-logs/library.log`，新测试用 `@TempDir`。
- **最终真实演示**（`_work/demos/stage6-*`，被忽略）：guest exit 0/stderr 0 B/日志 21 行；admin 0/0/26 行；invalid 0/0/18 行；新增 ui 0/0/22 行（学生浏览 9 本、空关键词提示后重输命中、管理员 B001 在作者步骤 0 取消不改数据、B006 只改书名并在分类无效 9 重试 3 后保存为小说类、删除 B999 提示未找到）。四组日志各仅一条启动与一条退出；取消/无效分类不写 `BOOK_UPDATE`。`_work/run_stage6_demos.ps1` 保存复现函数（脚本执行策略可能拦截，可粘贴函数体运行）。
- **并发回归**：最终 JAR 上重跑 `thread.ThreadSafetyComparison` 3 次，均 exit 0、stderr 0 字节；每次不安全组 3 人成功、安全组 1 人成功（`_work/demos/stage6-comparison-run{1,2,3}-*`）。
- **报告**：`make_assets.py` 类协作图按源码修正（LibrarySystem 字段、Menu 成员、BookManager/Service 签名、UserManager 方法、SystemLogger getter）；`make_assets.py` 主程序改调 `make_flow.make_flow()`；`make_report.py` 修正 Menu/LibrarySystem 字段、maven-jar-plugin、删除图书无需确认、日志职责、修改日志触发条件、测试表/分布（39/46/合计 188）、64,967 字节、四组演示、新增 7 测试说明并增加“交付状态说明”。生成 `docs/课程设计报告.docx` 1,642,530 字节；office-kit `document_convert` 导出 `docs/课程设计报告.pdf` **22 页**、1,735,389 字节（SHA-256 前 12 位 `3037f7740455`）；PDF 文本核验含 188、64,967、净增 33、22 页、四组退出码 0、交付状态说明，不含旧值 181/64,765/Maven Shade/模板说明/填写占位；抽查第 6、7、15、16、19、20 页渲染正常。Word COM 导出曾挂起，已终止本次 WINWORD 并改用 office-kit。
- **文档**：新增 `docs/答辩常见问题.md`（29 问）；更新 `README.md`、`docs/阶段6设计说明.md`、`docs/项目开发计划.md`（v1.8）、`docs/planning/task_plan.md`、`docs/planning/findings.md` 第 10.5 节与本文件，统一为 188 测试、64,967 字节、四组真实演示、最终菜单与日志行为，并如实标注视频暂停状态。
- **演示视频**：用户明确要求先暂停视频、先完成其他内容、等确认后再做。`_work/video` 仅有分镜、截图渲染、讲解稿与草稿配音等被忽略的中间素材，**未合成最终 MP4、未写入 `docs/演示视频/`、未提交**；README/报告/计划/FAQ 已注明“演示视频按用户要求暂停，待确认后再继续”。
- **最终复验与本地提交**：收尾时再次执行 `mvn -B clean verify`（`_work/stage6-final-verify.log`，Finished 2026-12-27T16:55:14+08:00，Total time 7.707 s）：**188 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**；重新生成的 `target/library-0.6.0-stage6.jar` 64,967 字节，SHA-256 `740C7AAF701615A42D11E57D99F558486606A2A5DAA979E9D8724E58C80129B0`。`git diff --check` 通过；代码/测试与文档、报告、素材分别在本地提交（哈希见最终交付总结；`git log --oneline -3` 可查）。此前 `git ls-remote origin` 因当前环境配置代理 `127.0.0.1:7897` 无监听而失败；本地提交后再次 `git push origin main` 仍失败（退出码 128，报错 `schannel: AcquireCredentialsHandle failed: SEC_E_NO_CREDENTIALS`）。用户随后指示“重新推送”：检查发现 Clash Verge 未运行、`127.0.0.1:7897` 无监听；启动 `D:\Clash Verge\clash-verge.exe` 后代理端口恢复监听，TLS 隧道可建立（`curl` 显示 `HTTP/1.1 200 Connection established`），但本机 Git 默认 `http.sslBackend=schannel` 在当前低完整性令牌下握手失败。改用 Git 自带的 OpenSSL 后端 `git -c http.sslBackend=openssl`，并通过 `_work/askpass.cmd`（仅从已存的 Windows 凭据 `git:https://github.com` 读取，不写入仓库、不输出密钥）提供凭据，执行 `git push origin main` **成功**（退出码 0）：`aeea32c..5390d47  main -> main`；`git -c http.sslBackend=openssl ls-remote origin refs/heads/main` 返回 `5390d47e05dcaec0b4284a97029bf251092e82bb refs/heads/main`，与本地 `HEAD` 一致，`git status --short --branch` 为 `## main...origin/main`、工作树干净。推送过程中 17:22 曾发现已提交的 `docs/课程设计报告.docx` 被后台进程改写为 1,137,245 字节（非本次提交内容），已用 `git restore --worktree -- docs/课程设计报告.docx` 从 `HEAD` 恢复为提交的 1,642,530 字节版本，核对 blob 哈希一致、python-docx 可正常读取（126 段落/12 表/11 图）。`stage6-final`、`v1.0.0` 标签仍暂缓到用户确认视频与最终定版后创建推送；演示视频继续暂停。
- **推送状态文档同步（17:35 左右）**：将上述推送与核验记录同步到 README、设计说明、计划与进度后提交 `7f5cd9f docs(stage6): record successful push and verification` 并再次推送 `origin main` 成功（`5390d47..7f5cd9f`）；此后仅修正文档中“远端最新提交”的表述并补充本说明，未再改动功能、测试、报告或交付物内容；最终远端 `refs/heads/main` 与本地 `HEAD` 一致、工作树干净，具体 tip 以 `git ls-remote` 为准。
