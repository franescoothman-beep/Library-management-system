# 简易图书馆管理系统（Library Management System）

Java 课程实训项目，按实验指导书分阶段迭代。目前已完成 **阶段 1（面向对象基础与领域模型）**、**阶段 2（实训 2：数据存储实现）**、**阶段 3（实训 3：集合优化与泛型应用）**、**阶段 4（实训 4：异常处理与系统健壮性）**、**阶段 5（实训 5：多线程与并发处理）** 和 **阶段 6（实训 6：系统整合、界面优化与项目报告撰写）**，当前版本为 `0.6.0-stage6`。

阶段 6 按《实训6.doc》完成系统整合、关键操作日志、图书搜索、信息修改、借阅历史查询与课程设计报告；演示视频按要求先暂停（仅有 `_work/video` 中的草稿素材，未合成最终 MP4），待用户确认后再继续。主系统继续采用用户确认的轻量三层架构，不引入 Spring、MyBatis、数据库或运行期第三方依赖，数据保存在内存中；日志使用纯 JDK 文件追加实现。

```text
app.LibrarySystem / ui.Menu  →  service.LibraryService  →  manager.BookManager / UserManager  →  model
                                      ↓                                  ↓
                              exception（自定义受检异常）          util.SystemLogger → logs/library.log
```

## 当前进度

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| 1 | 面向对象基础：图书、用户、借阅规则、罚款计算 | ✅ 已完成（`stage1-framework`） |
| 2 | 数据存储实现：固定容量数组、字符串处理、控制台菜单、轻量三层 | ✅ 已完成（`stage2-storage`） |
| 3 | 集合优化与泛型应用：`List`/`Map`/`TreeSet`、`GenericContainer<T>`、泛型化查询与统计 | ✅ 已完成（`stage3-collections`） |
| 4 | 异常处理与系统健壮性：自定义异常、统一契约、友好提示、异常路径测试 | ✅ 已完成（`stage4-exceptions`） |
| 5 | 多线程与并发：`BorrowThread`、`SafeBorrowThread`、`synchronized(book)` 对比演示 | ✅ 已完成（`stage5-concurrency`） |
| 6 | 系统整合、关键操作日志、搜索/修改/借阅历史、报告、答辩 FAQ | ✅ 代码与文档已完成并推送 `main`；⏳ 演示视频待用户确认后制作 |

## 阶段 6 交付概览

### 1. 系统集成与调试

- **主流程整合**：`app.LibrarySystem` 作为组合根创建 `BookManager`、`UserManager`，注入 `LibraryService` 与 `ui.Menu`；`Menu` 只调用业务层，`LibraryService` 只调用管理类公有方法，管理类继续维护 `List` + `Map` + `GenericContainer<T>` 的同步。阶段 3 的 `LayeringTest`、阶段 4 的异常契约和阶段 5 的并发演示均保留并回归通过。
- **入口与版本**：欢迎标题更新为“简易图书馆管理系统实训6”；`pom.xml` 版本升为 `0.6.0-stage6`，JAR 主类仍为 `app.LibrarySystem`。
- **兼容修复与界面补齐**：`LibrarySystemTest` 同步更新标题断言并验证访客菜单新增搜索入口；阶段 6 集成自测又补齐学生/教师菜单 `1. 浏览全部图书`，空关键词改为提示后重新输入，修改支持在任一步输入 `0` 取消、分类编号无效时提示重试；空编号登录与删除当前账户的日志归口到业务层，`SYSTEM` 退出日志由 `LibrarySystem.start()` 在主菜单返回后记录，`Menu` 不再直接写日志。新增 7 个测试后，阶段 5 的 155 个测试基线全部回归通过。
- **测试日志隔离**：Maven Surefire 通过系统属性把测试日志写入 `target/test-logs/library.log`，`target/`、`logs/` 均被忽略，不污染工作树。

### 2. 系统日志 `util.SystemLogger`

- **统一格式**：`yyyy-MM-dd HH:mm:ss.SSS | 级别 | 动作 | 消息`，例如 `2026-12-27 14:12:39.108 | INFO | SYSTEM | 系统启动：已加载 9 本图书、6 个用户`。
- **级别与动作**：`info`/`warn`/`error` 三个级别；动作包含 `SYSTEM`、`LOGIN`、`LOGOUT`、`BORROW`、`RETURN`、`BOOK_ADD`、`BOOK_UPDATE`、`BOOK_DELETE`、`USER_ADD`、`USER_UPDATE`、`USER_DELETE`，覆盖登录/登出、借阅/归还成功与失败、图书与用户维护、启动与退出。
- **写入策略**：默认写入相对 JVM 工作目录的 `logs/library.log`，自动创建父目录，UTF-8 追加；通过 `-Dlibrary.log.file=...` 或 `SystemLogger.setLogFile(Path)` 重定向；`setEnabled(false)` 可关闭；`resetLogFile()` 恢复默认。
- **健壮性**：写入使用私有静态锁 `WRITE_LOCK` 串行化；消息中的 CR/LF 被替换为空格，保持“一行一事件”；写入失败只向标准错误输出简短提示，不抛异常、不中断借阅主流程。`BookManagerStage6Test.loggingFailureDoesNotBreakBorrowBusiness` 以不可写日志路径验证借阅/归还仍成功且历史完整。
- **职责边界**：日志是横切关注点，由 `LibraryService`（登录/登出、删除当前登录账户被拒的 WARN）、`BookManager`、`UserManager` 在业务结果确定后记录，`LibrarySystem.start()` 在进入主菜单前记启动、返回后记退出；`Menu` 不直接写日志（空编号登录也委托 `libraryService.login` 记 WARN）。日志不改变返回值、不参与领域规则，也不把日志文本作为业务判断依据；每个进程只写一条启动与一条退出记录。

### 3. 高级功能拓展（选做项全部实现）

- **图书搜索**：`BookManager.searchBooks(String keyword)` 对图书编号、书名、作者、ISBN、分类中文名做不区分大小写的包含匹配，返回保持馆藏顺序的新列表；`null`/空白关键词在服务层返回空列表。界面层对空关键词提示“搜索失败：关键词不能为空，请重新输入！”并留在搜索中重输，输入 `0` 取消，无匹配提示“未找到匹配的图书！”。访客、学生/教师、管理员菜单均可进入搜索。
- **图书信息修改**：`BookManager.updateBook(bookId, title, author, isbn, category)` 可修改书名、作者、ISBN、分类，不修改编号与借阅状态；书名为空/空白时返回 `false` 且不修改任何字段；分类传 `null` 保留原分类；图书不存在抛 `BookNotFoundException`。管理员在图书管理子菜单 `3` 进入，回车保留原值；在书名、作者、ISBN 或分类任一步输入 `0` 取消且不保存；分类编号无效提示并重试，有效输入一次保存。
- **借阅历史**：`model.BorrowRecord` 保存记录编号、图书编号与书名快照、用户编号与姓名快照、借出时间、应还时间、归还时间；构造与 getter 对 `Date` 做防御性拷贝；`markReturned(Date)` 只允许归还一次；状态区分“借阅中 / 借阅中（已逾期）/ 已归还 / 逾期归还”。借出成功追加记录，归还成功把该书最近一条未归还记录标记为归还；修改书名或删除用户不影响历史快照。
- **历史查询**：学生/教师菜单 `6` 查看“我的借阅历史”，管理员菜单 `5` 查看“全部借阅历史”；列表按记录编号倒序（最新在前），输出格式为“记录 #… | 用户 | 图书 | 借阅 | 应还 | 归还 | 状态”。

### 4. 项目报告、答辩材料与演示视频

- 课程设计报告（DOCX/PDF）：[`docs/课程设计报告.docx`](docs/课程设计报告.docx) · [`docs/课程设计报告.pdf`](docs/课程设计报告.pdf)
- 答辩常见问题：[`docs/答辩常见问题.md`](docs/答辩常见问题.md)
- 阶段 6 详细设计：[`docs/阶段6设计说明.md`](docs/阶段6设计说明.md)
- 演示视频：**按用户要求暂停**，尚未合成最终 MP4；`_work/video` 中只有分镜、截图渲染、讲解稿与草稿配音等中间素材（被 Git 忽略，不属于交付物），待用户确认后再继续制作。
- Git：`main` 已推送 GitHub；阶段 6 功能与测试提交 `f85b798`、报告/FAQ 与交付记录 `5390d47`，其后仅追加推送状态文档提交，远端与本地 `main` 一致（`git ls-remote origin refs/heads/main` 可查）。`stage6-final`、`v1.0.0` 标签待演示视频确认并最终定版后创建。

### 5. 自动化验证

- `mvn -B clean verify` → **188 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**（阶段 5 基线 155，净增 33）。
- `target/library-0.6.0-stage6.jar` **64,967 字节**，纯 JDK 可执行 JAR。
- 四组真实进程演示（访客、管理员、异常输入、界面校验）均退出码 0、stderr 为空、UTF-8 输出无乱码；日志分别生成 21、26、18、22 行并包含预期事件；阶段 5 并发对比入口连续运行 3 次结果稳定。

## 快速开始

环境要求：JDK 17 及以上（本项目用 JDK 21 构建，编译 `release=17`）、Maven 3.9 及以上。

```powershell
# 在项目根目录执行
mvn -B clean verify

# 运行控制台系统（Windows 终端如出现编码问题，可附加 UTF-8 参数）
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar target/library-0.6.0-stage6.jar

# 重定向日志文件
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -Dlibrary.log.file=logs/demo.log -jar target/library-0.6.0-stage6.jar

# 运行阶段 5 独立并发对比入口（不作为 JAR 主入口）
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp target/library-0.6.0-stage6.jar thread.ThreadSafetyComparison
```

启动后输出欢迎信息和主菜单。可用下列编号直接登录体验：

| 角色 | 编号 | 姓名 |
| --- | --- | --- |
| 学生 | `S001` | 王小明 |
| 学生 | `S002` | 李小红 |
| 学生 | `S003` | 赵小刚 |
| 教师 | `T001` | 张教授 |
| 教师 | `T002` | 李教授 |
| 管理员 | `L001` | 管理员 |

> 按各阶段指导书范围，本项目按用户编号登录，不校验密码；数据不持久化，进程退出后内存数据清空；日志文件会追加保留。

### 菜单导览

- **未登录**：`1` 登录、`2` 浏览全部图书、`3` 图书搜索、`0` 退出系统。
- **学生 / 教师**：`1` 浏览全部图书、`2` 借阅图书、`3` 归还图书、`4` 查看我的借阅、`5` 图书搜索、`6` 我的借阅历史、`0` 登出。
- **管理员**：`1` 图书管理、`2` 用户管理、`3` 系统统计、`4` 图书搜索、`5` 全部借阅历史、`0` 登出。
  - 图书管理：`1` 添加图书、`2` 删除图书、`3` 修改图书信息、`4` 显示全部图书、`0` 返回上级。
  - 用户管理：`1` 添加用户、`2` 删除用户、`3` 显示所有用户、`4` 用户统计、`5` TreeSet 姓名排序演示、`0` 返回上级。
- 借阅、归还、添加、删除、搜索等流程输入 `0` 可取消；修改流程在编号、书名、作者、ISBN、分类任一步输入 `0` 都取消且不保存，分类编号无效会提示重试；搜索空关键词提示后重新输入；输入非数字会提示重试，`EOF` 会安全退出。
- 找不到图书/用户、重复编号、图书不可借、达到借阅上限等错误会显示中文失败原因；已借出图书、有未还图书的用户、当前登录账户的删除保护仍然有效。

## 项目结构

```text
Library-management-system/
├── pom.xml
├── README.md
├── docs/
│   ├── 阶段1设计说明.md … 阶段6设计说明.md
│   ├── 项目开发计划.md
│   ├── 课程设计报告.docx / 课程设计报告.pdf
│   ├── 答辩常见问题.md
│   ├── report_assets/                  # 报告图表、真实运行截图
│   └── planning/{task_plan,findings,progress}.md
├── src/
│   ├── main/java/
│   │   ├── app/
│   │   │   ├── LibrarySystem.java        # 主程序入口（可执行 JAR 入口）
│   │   │   └── Stage1Demo.java           # 阶段 1 模型演示
│   │   ├── ui/Menu.java                  # 表现层：菜单、输入输出、异常提示
│   │   ├── service/LibraryService.java   # 业务层：跨实体用例协调与异常预检
│   │   ├── manager/
│   │   │   ├── BookManager.java          # 数据层：馆藏、借还、搜索、修改、历史
│   │   │   └── UserManager.java          # 数据层：用户 CRUD、查询、TreeSet 演示
│   │   ├── exception/                    # 5 个自定义受检异常
│   │   ├── thread/                       # 阶段 5 并发对比演示（独立入口）
│   │   ├── util/
│   │   │   ├── GenericContainer.java     # 自定义泛型容器
│   │   │   └── SystemLogger.java         # 阶段 6 轻量文件日志
│   │   └── model/
│   │       ├── LibraryItem.java / Book.java / BookCategory.java
│   │       ├── IBorrowable.java / IReturnable.java
│   │       ├── BorrowRecord.java         # 阶段 6 借阅历史记录
│   │       └── User.java / Student.java / Teacher.java / Librarian.java
│   └── test/java/                        # 188 个 JUnit 5 测试
└── target/                               # Maven 构建产物（不提交）
```

## 轻量三层架构

```mermaid
flowchart LR
    APP["app.LibrarySystem<br/>组合根"] --> UI["ui.Menu<br/>表现层：捕获异常并提示"]
    APP --> SVC["service.LibraryService<br/>业务层：协调与预检"]
    UI --> SVC
    SVC --> BM["manager.BookManager<br/>List · Map · GenericContainer&lt;Book&gt;<br/>借阅历史 · 搜索 · 修改"]
    SVC --> UM["manager.UserManager<br/>List · Map · GenericContainer&lt;User&gt;"]
    BM --> GC["util.GenericContainer&lt;T&gt;"]
    UM --> GC
    BM --> MODEL["model.*<br/>实体与领域规则"]
    UM --> MODEL
    BM --> BR["model.BorrowRecord<br/>借阅历史快照"]
    BM --> LOG["util.SystemLogger<br/>logs/library.log"]
    UM --> LOG
    SVC --> LOG
    BM --> EX["exception.*<br/>自定义受检异常"]
    UM --> EX
    SVC --> EX
    TH["thread.ThreadSafetyComparison<br/>独立并发演示入口"] -.-> MODEL
```

| 层 | 类 | 职责 |
| --- | --- | --- |
| 表现层 | `ui.Menu`、`app.LibrarySystem` | 显示菜单、读取输入、调用业务层、输出结果；捕获 `LibraryException` 转为中文提示；不直接访问管理器内部集合，也不直接调用 `BookManager`/`UserManager` |
| 业务层 | `service.LibraryService` | 登录/登出、借阅人资格判断、借还协调、删除保护、搜索与历史查询委托、统计汇总、日志协调；只通过管理类公有方法访问数据 |
| 数据层 | `manager.BookManager`、`manager.UserManager` | 持有 `List`、`Map` 索引与泛型容器，负责增删查改、借还状态更新、搜索筛选、历史记录、格式化与统计；找不到实体或规则不允许时抛出明确异常并记录日志 |
| 异常体系 | `exception.*` | 根类 `LibraryException` 统一受检异常语义；具体异常携带图书编号、用户编号或借阅上限，供业务层和表现层精确提示 |
| 日志工具 | `util.SystemLogger` | 纯 JDK 追加日志；统一格式、自动建目录、UTF-8、写入串行化、换行脱敏、失败降级 |
| 并发演示 | `thread.*` | 独立于主菜单运行：演示同一本图书被 3 个线程并发借阅时的竞态与 `synchronized(book)` 解决方案；不修改主业务调用链 |
| 通用工具 | `util.GenericContainer<T>` | 泛型容器，封装有序可重复元素的添加、删除、计数、命名与快照读取 |
| 模型层 | `model.*` | 借期、借阅上限、是否可借、逾期天数与罚款计算等领域规则；`BorrowRecord` 保存借阅历史快照 |

**为什么这样分层**：延续用户确认的轻量三层，不引入 Spring/Repository/数据库；错误识别放在数据层与业务层，错误呈现放在表现层，模型层只保留领域规则；日志通过 `SystemLogger` 在业务结果确定后记录，不改变返回值与状态。`LibrarySystem` 作为组合根在构造器内创建两个管理类，再注入业务层与菜单。阶段 5 的并发对比是独立教学入口，放在 `thread` 包中直接组合 `Book` 与 `User`，避免演示用的不安全写操作混入主业务调用链。

详细设计见 [阶段 6 设计说明](docs/阶段6设计说明.md)，此前阶段见 [阶段 5 设计说明](docs/阶段5设计说明.md)。

## 阶段 6 验证结果

验证环境：Windows、OpenJDK 21（编译 `release=17`）、Maven 3.9。

```text
mvn -B clean verify
Tests run: 188, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
target/library-0.6.0-stage6.jar  （64,967 字节，纯 JDK）
```

真实进程演示（`_work/demos/stage6-*`，不提交）：

| 演示 | 主要操作 | 结果 |
| --- | --- | --- |
| `guest` | 搜索“Java”→借 B001→查看我的借阅→归还→再查历史→搜索“三体” | 搜索命中 2 本；借阅/归还成功；历史状态由“借阅中”变“已归还”；exit 0、stderr 空 |
| `admin` | 学生 S001 借 B002 → 管理员登录 → 修改 B001 书名 → 搜索“设计模式” → 添加用户 S010 → 删除仍有借阅的 S001（拒绝）→ 删除 S010（成功） | 修改、搜索、添加、删除保护均符合预期；exit 0、stderr 空 |
| `invalid` | 主菜单 `abc`、无效菜单 `9`、登录 `X999`、搜索取消 `0` | 提示“请输入有效的数字”“无效的选择，请重新输入！”“登录失败：未找到该用户！”“已取消搜索。”；不崩溃，exit 0、stderr 空 |
| `ui` | 学生 `S001` 浏览全部图书 → 搜索空关键词后输入“设计模式” → 管理员 `L001` 修改 B001 时在作者步骤输入 `0` 取消 → 修改 B006 新书名《三体（典藏版）》回车保留其余字段 → 分类先输入 `9` 无效后重试 `3` 成功 → 删除 B999 不存在 | 学生浏览 9 本；空关键词提示重输并命中；取消后 B001 保持原名；B006 只改书名并写 `BOOK_UPDATE`；无效分类不写日志，重试成功后保存为小说类；exit 0、stderr 空 |

四组日志分别写入 `_work/demos/logs/stage6-{guest,admin,invalid,ui}.log`，包含 `SYSTEM`、`LOGIN`、`BORROW`、`RETURN`、`LOGOUT`、`BOOK_UPDATE`、`USER_ADD`、`USER_DELETE` 等事件；管理员日志中的 `WARN USER_DELETE` 记录删除仍有未归还图书用户的拒绝原因；每个进程只有一条 `SYSTEM` 启动与一条退出日志（由 `LibrarySystem.start()` 记录）。演示输入、输出与日志均在忽略的 `_work/demos` 中，可重跑 `_work/run_stage6_demos.ps1` 复现（若执行策略拦截脚本，可把其中的函数粘贴到 PowerShell 会话运行）。

测试分布：

| 测试类 | 数量 | 覆盖重点 |
| --- | --- | --- |
| `model` 包（6 个测试类） | 60 | 阶段 1 领域规则 56 + `BorrowRecordTest` 4 |
| `manager.BookManagerTest` | 15 | 三结构同步、增删查、查询过滤排序、借还、统计、异常契约 |
| `manager.BookManagerStage6Test` | 7 | 多字段搜索、修改校验、改已借出书、历史过滤、历史快照、关键日志、日志路径不可写时借还仍成功 |
| `manager.UserManagerTest` | 15 | 三结构同步、CRUD、姓名搜索、类型筛选、删除保护、TreeSet、异常契约 |
| `manager.UserManagerStage6Test` | 2 | 用户增改删日志、删除仍有借阅用户的 WARN 日志 |
| `exception.ExceptionContractTest` | 4 | 异常继承、受检属性、消息、基类捕获 |
| `service.LibraryServiceTest` | 14 | 登录规范化、借阅资格与上限、仅本人归还、删除保护、查询副本、统计、异常契约 |
| `service.LibraryServiceStage6Test` | 4 | 登录/登出日志、搜索/修改/历史委托、失败日志、空历史与 null 登出 |
| `ui.MenuTest` | 33 | 阶段 2–5 菜单/角色流程、异常提示、EOF/非数字重试 |
| `ui.MenuStage6Test` | 10 | 访客搜索、学生空历史、借还历史状态、管理员修改/全部历史/搜索、取消与输入校验、学生/教师浏览全部图书、空关键词重输、修改分步取消、无效分类重试、界面不直接写日志 |
| `app.LibrarySystemTest` | 3 | 入口初始化、实训6 标题与搜索入口、入口启动/退出日志与日志不可写时仍可运行 |
| `thread.ThreadSafetyTest` | 7 | 线程契约、竞态复现、安全借阅唯一成功、对比入口 |
| `architecture.LayeringTest` | 4 | 表现层不依赖 `manager`；业务层只依赖两个管理类；集合与泛型约束 |
| `util.GenericContainerTest` | 5 | 泛型容器增删、重复、空值、快照、类型 |
| `util.SystemLoggerTest` | 5 | 格式/自动建目录、追加、换行脱敏、开关/null、写入失败降级 |
| **合计** | **188** | 阶段 5 基线 155；阶段 6 净增 33 |

## 异常体系与处理约定（阶段 4 保持）

| 异常 | 触发场景 | 典型消息 |
| --- | --- | --- |
| `LibraryException` | 通用参数/业务失败；`addBook`、`addUser` 的空对象或重复编号 | `图书编号不能为空`、`图书编号已存在：B001`、`用户编号已存在：S001` |
| `BookNotFoundException` | 按编号查不到图书；删除/借阅/归还/修改不存在图书 | `未找到图书，图书ID：B999` |
| `UserNotFoundException` | 按编号查不到用户；删除/更新不存在用户 | `未找到用户，用户ID：S999` |
| `BookNotAvailableException` | 图书已借出，或用户不满足可借条件（如学生借参考书） | `图书不可借阅，图书ID：B001` |
| `BorrowLimitExceededException` | 用户达到最大借阅数 | `用户 S001 已达到借阅上限 5 本` |

- 所有自定义异常都继承 `LibraryException`（进而继承 `Exception`），属于**受检异常**，编译器强制调用方处理。
- 业务层与数据层不吞异常（仅 `login` 将不存在的用户转换为 `null` 登录失败）；表现层捕获后按操作输出“登录失败：…”“借阅失败：…”“归还失败：…”“添加失败：…”“删除失败：…”等中文提示，不把堆栈暴露给最终用户。
- 阶段 6 新增日志只记录事件，不改变异常传播与返回值；日志写入失败也不会影响业务。删除当前登录账户的拒绝由 `LibraryService.deleteUser` 写 `WARN USER_DELETE`；界面只在业务返回 false 后显示对应提示。
- `assert` 是可选校验方式；本项目未启用 JVM 断言，统一采用显式参数检查和异常。

## 业务规则（阶段 1 已实现，阶段 2–6 保持）

### 借阅权限与期限

| 用户类型 | 可借分类与借期（天） | 最大借阅数 |
| --- | --- | --- |
| 学生 | 教材 60；小说 30；期刊 30；参考书不可借 | 5 |
| 教师 | 教材 90；参考书 30；小说 30；期刊 60 | 10 |
| 图书管理员 | 不借阅（上限 0） | 0 |

分类为 `null` 时按基础借期 60 天（学生）/ 30 天（教师）处理。借阅时 `Book` 记录借阅人、借出日期与应还日期，并同步用户的已借数量。

### 逾期与罚款

- 逾期天数 = 当前日期晚于应还日期的天数；不足一天按一天计，向上取整。
- 未借出、已归还或借阅人为空时不产生逾期与罚款。
- 日费率：教材 0.3、参考书 1.0、小说 0.5、期刊 0.8、未分类 0.5（元/天）。
- 罚款使用 `BigDecimal` 计算，`HALF_UP` 保留两位小数。

### 其他约束

- 图书编号、用户编号不可重复；编号为空、重复或对象为 `null` 时添加抛出 `LibraryException`；集合结构不设置数量上限。
- 已借出的图书不可删除；仍有未归还图书的用户不可删除；管理员不能删除当前登录账户。
- 列表、索引与泛型容器在增删时保持同步；按编号查询走 `Map`；查询结果以新 `List` 返回，外部修改快照不影响内部存储。
- 归还只允许借阅人本人操作；已归还或未借出的图书再次归还返回 `false`；不存在的图书按异常契约处理。
- 达到借阅上限的借阅请求抛出 `BorrowLimitExceededException`，不改变图书状态与用户计数。
- 借阅历史记录只追加、不删除；归还时只更新对应未归还记录；历史列表返回新列表，记录对象为馆藏内部快照对象（阶段 6 范围；如需防篡改可进一步做深拷贝）。
- 阶段 6 未修改借阅、归还、罚款、上限等规则；安全并发演示 `SafeBorrowThread` 仍在锁内调用 `Book.borrow`，执行同一套规则。

## 示例数据

启动时 `BookManager` 加载 9 本示例图书，`UserManager` 加载 6 个示例用户（管理员 1、教师 2、学生 3）。

| 图书编号 | 书名 | 作者 | ISBN | 分类 |
| --- | --- | --- | --- | --- |
| B001 | Java编程思想 | Bruce Eckel | 978-7-111-21382-6 | 教材 |
| B002 | 算法导论 | Erich Gamma | 978-7-111-07575-2 | 教材 |
| B003 | 代码大全 | Steve McConnell | 978-7-111-18777-6 | 教材 |
| B004 | JavaEE | Steve McConnell | 978-7-111-15847-2 | 参考 |
| B005 | 设计模式 | Erich Gamma | 978-7-111-12575-8 | 参考 |
| B006 | 三体 | 刘慈欣 | 978-7-5366-9293-0 | 小说 |
| B007 | 兄弟 | 余华 | 978-7-5063-8649-8 | 小说 |
| B008 | 计算机科学 | 计算机科学杂志社 | 1002-137X | 期刊 |
| B009 | 昭通学院学报 | 昭通学院出版社 | 1005-1805 | 期刊 |

示例用户：`L001` 管理员、`T001` 张教授、`T002` 李教授、`S001` 王小明、`S002` 李小红、`S003` 赵小刚。

## 设计边界与后续改进

- **内存存储**：按任务书使用集合与泛型，进程退出后业务数据不保留，不提供文件/数据库持久化；日志是审计文本，不作为业务数据重新加载。
- **登录与权限**：按各阶段指导书范围，使用用户编号直接登录并按角色分流，不含密码/哈希凭据；菜单层隔离角色入口，但非加密认证系统。
- **续借与罚款缴纳**：阶段 1–6 指导书未要求续借流程或罚款缴纳菜单；罚款计算能力保留在模型中，未接入收费流程。
- **集合效率**：按编号查找为 `Map` O(1) 平均；可借/已借/按用户/按姓名/按类型/关键词搜索为 Stream 线性过滤 O(n)；历史按编号排序 O(h log h)；TreeSet 演示排序去重 O(n log n)。
- **并发边界**：阶段 5 新增独立的并发对比演示；`SafeBorrowThread` 使用共享 `Book` 对象作为锁。主控制台系统的 `BookManager`/`UserManager`/`LibraryService`/`Menu` 仍按单线程交互使用，未改造成支持任意并发调用的通用并发容器；不安全演示仅用于课堂观察竞态，不进入业务调用链。`SystemLogger` 的写入锁只保护日志文件，不代表业务数据并发安全。
- **日志边界**：轻量文本日志，无滚动/归档/结构化 JSON/集中采集；默认无限追加，部署时可按需清理；日志异常降级到 stderr。
- **历史边界**：`BorrowRecord` 只保存借阅快照，历史随内存清空；未提供历史导出、分页或按日期区间筛选。
- **兼容保留**：`Librarian.managedBooks` 为阶段 1 指导书兼容目录，系统馆藏由 `BookManager` 统一管理；阶段 1 的 56 个模型测试继续通过。
- **终端编码**：源码与文档为 UTF-8；在非 UTF-8 终端运行时可显式指定 `file.encoding`/`stdout.encoding`/`stderr.encoding`。

## 相关文档

- [阶段 1 设计说明](docs/阶段1设计说明.md)
- [阶段 2 设计说明](docs/阶段2设计说明.md)
- [阶段 3 设计说明](docs/阶段3设计说明.md)
- [阶段 4 设计说明](docs/阶段4设计说明.md)
- [阶段 5 设计说明](docs/阶段5设计说明.md)
- [阶段 6 设计说明](docs/阶段6设计说明.md)
- [课程设计报告（PDF）](docs/课程设计报告.pdf)
- [答辩常见问题](docs/答辩常见问题.md)
- [项目开发计划](docs/项目开发计划.md)
- [任务计划](docs/planning/task_plan.md) · [调研记录](docs/planning/findings.md) · [进度记录](docs/planning/progress.md)
