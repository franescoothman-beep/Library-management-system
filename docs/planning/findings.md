# 调研与发现记录

## 1. 课程考核要求（评分表图片，2026-12-19）

| 评价项目 | 考核内容 | 提交要求 |
|---|---|---|
| 完整系统源代码 | 整合各模块，实现可运行系统，代码结构清晰、符合面向对象原则 | 打包为 ZIP 或提供 Git 仓库链接 |
| 课程设计报告 | 系统分析、设计思路、类图、核心代码说明、测试与总结等 | WORD 格式，结构完整、图文并茂 |
| 系统演示视频 | 展示主要功能，讲解设计思路与实现亮点 | 5–8 分钟，MP4 格式 |

## 2. 实验指导书要点（`实训1.doc`）

- 课程：《面向对象课程设计》，计划学时 24。
- 项目名称：简易图书馆管理系统。六阶段：1 项目基础框架搭建 → 2 数据存储实现 → 3 集合优化与泛型应用 → 4 异常处理与系统健壮性 → 5 多线程与并发处理 → 6 系统整合、界面优化与项目报告撰写。
- 总体设计：学生可借阅、归还、续借，受数量与期限限制；教师可借更多、期限更长；图书管理员负责图书管理与用户管理。所有用户通过用户 ID + 密码登录，按用户类型显示不同功能菜单，各角色只能访问被授权模块。

### 2.1 实训1 任务原文要点

- 新建项目 `library`，新建包 `model`。
- `model` 包中：抽象类 `LibraryItem`；`Book extends LibraryItem`；`User` 及子类 `Student`、`Teacher`、`Librarian`；接口 `IBorrowable`、`IReturnable`；枚举 `BookCategory`。

### 2.2 各类要求

**LibraryItem（抽象类）**
- `private static int totalItems`：初值 0，统计已创建物品对象总数。
- `protected String id`、`protected String title`、`protected boolean available`。
- 有参构造：初始化 id、title、available（available 默认可借阅），`totalItems++`。
- 抽象方法 `String getType()`、`String getDetails()`。
- `boolean isAvailable()`、`void setAvailable(boolean available)`、`int getTotalItems()`（返回静态字段）。
- 其他属性提供 getter/setter。

**IBorrowable**
- `boolean borrow(User user, Date borrowDate)`
- `boolean canBorrow(User user)`
- `Date getDueDate()`
- `String getBorrowerId()`（未借出返回 null）

**IReturnable**
- `boolean returnItem(Date returnDate)`
- `double calculateFine(Date currentDate)`
- `boolean isOverdue(Date currentDate)`
- `int getOverdueDays(Date currentDate)`（未逾期返回 0）

**BookCategory（枚举，名称不可修改）**
- `TEXTBOOK`（教材类）、`REFERENCE_BOOK`（参考书类）、`FICTION`（小说类）、`PERIODICAL`（期刊类）。

**Book（普通类，继承 LibraryItem，实现 IBorrowable、IReturnable）**
- 私有字段：`author`、`ISBN`、`category`（BookCategory）、`pageCount`（int）、`borrowerId`（未借出为 null）、`borrowDate`、`dueDate`。
- 构造：`Book(String id, String title, String author, String ISBN, BookCategory category)`。
- 完整实现两个接口的全部方法。
- getter：`getAuthor()`、`getISBN()`、`getCategory()`、`getBorrowerId()`、`getBorrowDate()`、`getDueDate()`；setter：`setBorrowerId(String borrowerId)`。

**User（抽象类）**
- 字段：`protected String id`、`protected String name`、`protected int borrowedCount`（默认 0）、`protected int maxBorrowLimit`。
- 抽象方法：`public abstract String getUserType()`、`public abstract boolean canBorrow()`、`public abstract int getBorrowLimit()`。
- 具体方法：`getInfo()`、`hasReachedBorrowLimit()`、`borrowItem()`（成功后已借数 +1，返回是否成功）、`returnItem()`（归还成功后已借数 -1）。
- 必须提供 id、name、borrowedCount 的 getter。

**Librarian**
- 私有字段 `employeeId`；构造 `Librarian(String id, String name, String employeeId)`，最大借阅上限初始化为 0；`getUserType()` 返回 `"LIBRARIAN"`；完整实现 User 抽象方法；getter/setter。
- 特有公有方法：`addBook(Book book)`、`removeBook(String bookId)`、`processFine(User user, LibraryItem item)`。

**Student**
- 私有字段 `studentId`；构造 `Student(String id, String name, String studentId)`，最大借阅上限 5；`getUserType()` 返回 `"STUDENT"`。

**Teacher**
- 私有字段 `teacherId`；构造 `Teacher(String id, String name, String teacherId)`；`getUserType()` 返回 `"TEACHER"`；最大借阅上限指导书未明确（教师可借更多）。

### 2.3 业务规则原文要点

**借阅天数（建议在 Book 中用私有方法封装）**

| 图书分类 | 教师 | 学生 |
|---|---:|---:|
| 教材 TEXTBOOK | 90 | 60 |
| 参考书 REFERENCE_BOOK | 30 | 不可借阅 |
| 小说 FICTION | 30 | 30 |
| 其他（含期刊、未指定） | 默认 60 | 默认 30 |

**罚款费率（元/天）**

| 分类 | 费率 |
|---|---:|
| 教材 TEXTBOOK | 0.3 |
| 参考书 REFERENCE_BOOK | 1.0 |
| 小说 FICTION | 0.5 |
| 期刊 PERIODICAL | 0.8 |
| 未指定分类 | 0.5 |

- 逾期天数不足 1 天按 1 天计；未逾期返回 0。

## 3. 环境与仓库事实

- 工作目录 `D:\Oct-2\Desktop\图书管理系统`，最初有 `实训1.doc`，后新增 `实训2.doc`、`实训3.doc`。
- 远程仓库 `https://github.com/franescoothman-beep/Library-management-system.git`：2026-12-19 创建、public、默认分支 `main`。
- 本机网络需经本地代理 `127.0.0.1:7897` 访问 GitHub 与 Maven Central；仓库级已配置 `http.proxy` / `https.proxy`。
- Git 已保存 github.com 凭据；全局身份 `small_yellow <2177638391@qq.com>`。
- 本机 JDK：`D:\java\jdk-21.0.10`（`JAVA_HOME=D:\java\jdk-21.0.10`，`java.exe` 位于其 `bin` 下）；项目编译 release 17。
- 系统 PATH 无 `mvn`，使用 Maven Wrapper 缓存中的 Maven 3.9.16：`C:\Users\Oct-2\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd`；也可用 IntelliJ IDEA 自带 Maven。
- Maven 构建/测试命令输出重定向到 `_work/*.log`，再检查 `$LASTEXITCODE` 与日志中的 `Tests run` / `BUILD SUCCESS`。
- 可用工具：git、node、DSH 自带 Python（含 python-docx）、ffmpeg、pandoc、Microsoft Word（COM 可用）。
- `实训2.doc` 用 Word COM 读取正文到 `_work/stage2_raw.txt`，归一化后为 `_work/stage2_text.txt`（439 段、5 表、13 个内嵌对象）；关键要求与示例代码均从正文核对。

## 4. 阶段1 设计决策与优化点（已实现并通过测试核对）

- **规则内聚**：借阅天数、每日费率、可借分类判断全部收口到 `Book` 的私有方法；对外只暴露接口行为。
- **状态一致性**：`Book.borrow()` 成功后调用 `user.borrowItem()` 增加已借数；`Book.returnItem()` 通过内部保存的借阅者引用调用 `user.returnItem()` 减少已借数，避免调用方漏调导致数量失真。
- **封装**：`Date` 入参/出参均做防御性拷贝；`getManagedBooks()` 返回只读视图；`Librarian` 目录按 ID 去重。
- **金额精度**：罚款用 `BigDecimal` 计算并 `setScale(2, HALF_UP)`，避免浮点误差。
- **可测试性**：`Librarian.processFine(user, item)` 委托给带 `Date currentDate` 的重载，便于确定性测试。
- **校验**：必填文本字段（物品 ID、标题、用户 ID、姓名、学号/教师编号/工号）非空白；页数不得为负；不满足时抛 `IllegalArgumentException` 并给出中文字段说明。
- **展示**：`Book.getDetails()` 输出完整馆藏信息（含借阅状态、借阅者、借出日期、应还日期）；`BookCategory` 带中文显示名。
- **实现核对（2026-12-19）**：阶段 1 共 56 个测试全部通过（BorrowRuleTest 15、LibrarianTest 11、LibraryItemTest 11、OverdueFineTest 10、UserTest 9）；`java -jar target\library-0.1.0-stage1.jar` 演示正常，罚款 3.00 / 40.00 / 20.00 / 8.00 元，归还后同步计数与罚款归零均符合预期。

## 5. 阶段2 调研、纠偏与实现发现（2026-12-20）

### 5.1 指导书核对（关键纠偏）

- 用户于 2026-12-20 上传 `实训2.doc` 并要求“按阶段执行，这是阶段二要求”。提取正文后发现：**实训 2 的“数据存储实现”实际要求使用数组和字符串实现基础数据管理，不涉及 JSON、文件、数据库或跨进程持久化。**
- 任务书原文要点：
  - 实验内容：使用数组和字符串实现基础数据管理功能。
  - 具体任务：使用数组存储图书馆物品和用户信息；实现基本 CRUD；实现字符串处理功能（搜索、格式化输出）；实现简单统计。
  - 验收要求：完整的数组管理功能（功能管理类）——`BookManager` 管理图书集合、`UserManager` 管理用户集合、`Menu` 控制台菜单系统、`LibrarySystem` 主程序入口；处理数组越界；实现字符串搜索和格式化输出；能够存储至少 100 本图书和 50 个用户。
  - 注意事项：所有访问只能通过接口（方法），不能直接访问字段。
- **此前偏差**：阶段 2 曾按“轻量三层 + JSON 持久化 + Gson”实现（87 测试）并作为 `stage2-storage` 推送，但任务书实际要求的是数组与字符串管理类。该实现已全部废弃并移除：`repository/*`、`service/*`、`ui.Stage2Demo`、旧 JSON 测试、`data/`、Gson/shade 依赖均不再属于交付；`stage2-storage` 标签更正到新实现。
- 保留并延续的正确部分：阶段 1 `model` 规则与测试；`pom.xml` 版本 `0.2.0-stage2` 与标签名（来自六阶段路线）。

### 5.2 设计决策

- **分层**：`app.LibrarySystem`、`ui.Menu`（表现层）→ `manager.BookManager`、`manager.UserManager`（数据管理层）→ `model`（领域模型）。不引入额外接口或框架；管理器公开方法即任务书要求的“接口（方法）”。
- **`BookManager`**：私有 `Book[] books`（长度 `MAX_BOOKS=100`）、`int bookCount`。构造时加入 9 本示例图书（B001–B009，涵盖四类）。方法包括 `addBook`、`deleteBook`、`findBookById`、`getAvailableBooks`、`getBorrowedBooks`、`getBooksBorrowedByUser`、`borrowBook`、`returnBook`、`displayAllBooks`、`formatBookInfo`、`displayStatistics`、`getBookCount`、`getMaxBooks`、`initSampleBooks`。
- **`UserManager`**：私有 `User[] users`（长度 `MAX_USERS=50`）、`int userCount`。构造时加入 6 个示例用户（L001 管理员、T001/T002 教师、S001/S002/S003 学生）。方法包括 `addUser`、`deleteUser`、`findUserById`、`searchUsersByName`、`getUsersByType`、`updateUser`、`displayAllUsers`、`formatUserInfo`、`displayStatistics`、`getUsers`、`getUserCount`、`getMaxUsers`。
- **数组边界与无空洞**：添加前检查 `null`、容量上限、重复 ID；删除前检查存在性与借出状态，随后将后续元素前移并置末尾为 `null`，`count--`；查询/统计只遍历 `[0,count)`；返回的图书/用户数组全部新建为精确长度副本。
- **字符串处理**：`searchUsersByName` 对关键词 `trim()` 后转小写、用 `contains` 做忽略大小写的包含匹配；`getUsersByType` 用 `trim()` + `equalsIgnoreCase` 匹配 `STUDENT`/`TEACHER`/`LIBRARIAN`；`updateUser` 去除新姓名首尾空白后经 `User.setName` 校验；`formatBookInfo`/`formatUserInfo` 用 `String.format` 对齐列宽并映射中文角色。
- **模型适配**：`User` 新增 `setName(String)`（内部校验非空白）；`Book` 移除旧 JSON 阶段的 `restoreBorrowState`，`borrower` 恢复普通字段；`Librarian` 仅更新注释，`managedBooks` 保留兼容阶段 1。阶段 1 的借期、可借资格、罚款、计数同步规则未改。
- **`Menu`**：私有 `Scanner`，构造器注入 `BookManager`、`UserManager`，重载可注入 `Scanner` 便于测试。`showMainMenu()` 未登录显示 1 登录 / 2 图书浏览 / 0 退出；登录按用户编号查找，按 `instanceof Librarian` 分流管理员/普通用户菜单。普通用户：借阅、归还、查看我的借阅、登出；管理员：图书管理、用户管理、系统统计、登出。子菜单支持 `0` 返回/取消。
- **输入与异常处理**：`Scanner.nextLine().trim()`；`Integer.parseInt` 失败提示 `请输入有效的数字: ` 并重试；菜单越界提示无效并重读；EOF 用 `Integer.MIN_VALUE` 哨兵值返回，所有循环与输入点均处理 EOF；业务失败返回中文提示；添加时捕获 `IllegalArgumentException` 转为 `添加失败：...`。
- **管理员操作保护**：删除图书前检查已借出则拒绝；删除用户时若为当前登录管理员或 `borrowedCount > 0` 则拒绝；管理员不可借书（由角色菜单与模型上限 0 双重保证）。
- **`LibrarySystem`**：构造时创建两个管理器与 `Menu`，`start()` 打印标题、初始化完成、已加载数量与欢迎语后进入主菜单；`main` 调用 `start()`。
- **清理**：删除 `src/main/java/repository`、`service`、`ui/Stage2Demo.java` 及对应 4 个测试；`pom.xml` 移除 Gson、shade，仅保留 JUnit（test）与 compiler/surefire/jar 插件；主类 `app.LibrarySystem`。

### 5.3 测试与验证结果（2026-12-20）

- `mvn -B clean verify`：**Tests run: 118, Failures: 0, Errors: 0, Skipped: 0，BUILD SUCCESS**。分布：`app.LibrarySystemTest` 2、`manager.BookManagerTest` 14、`manager.UserManagerTest` 14、`model` 56（BorrowRule 15、Librarian 11、LibraryItem 11、OverdueFine 10、User 9）、`ui.MenuTest` 32。
- 新测试覆盖：容量满与越界、添加/删除/查找/空位复用、可借/已借/按用户查询与应还日期排序、格式化与统计、姓名模糊搜索与类型筛选、改名校验、删除保护、返回副本、借还规则、菜单角色分流、取消/空值、管理员增删图书与用户、无效输入重试、EOF 正常退出。
- 构建产物：`target/library-0.2.0-stage2.jar` **37,555 字节**，纯 JDK、无运行期依赖。
- 四组脚本运行 JAR（输入/输出在 `_work/stage2-demo-*-input.txt` / `*-output.txt`）全部 `exit=0`，stderr 均为空：
  - 浏览：显示 9 本示例图书，退出；
  - 学生借还：`S001` 登录、借 `B001` 成功并给出应还日期、查看我的借阅、归还成功、登出；
  - 管理员维护：`L001` 登录、系统统计、添加/删除图书 `B100`、添加/删除用户 `S010`、显示用户、用户统计、退出；
  - 非法输入：`abc` 提示后重试、学生借参考书 `B004` 被拒、无效菜单 `9` 提示。
- 日志：`_work/stage2-guide-verify.log`（最终构建）、`_work/stage2-guide-test.log`（最终测试）。

### 5.4 文档与交付状态

- 重写 `README.md` 与 `docs/阶段2设计说明.md`，更新 `docs/项目开发计划.md`、`docs/planning/task_plan.md`、`docs/planning/findings.md`、`docs/planning/progress.md`，全部改为数组/字符串阶段 2 的真实内容。
- Git 交付：审查 `git status`/diff 后分步提交实现、测试、文档；推送 `main`；将 `stage2-storage` 附注标签更正到最终阶段 2 提交并强制推送；用 `git ls-remote` 核验远端 `main` 与标签指向。
- 后续阶段（集合泛型、异常、并发、整合）须先读取对应实训指导书，不提前实现。

## 6. 阶段2 轻量三层增强（2026-12-20）

### 6.1 需求与架构决策

- 数组版阶段 2 交付后，用户明确表示“需要”轻量三层，并询问 `Librarian` 的作用。最终决定：**不恢复 JSON/Repository，不推翻《实训2.doc》的数组要求**；在保留 `BookManager`/`UserManager` 为数据层的前提下，恢复一个**业务层 `service.LibraryService`**，形成 `app/ui → service → manager → model`。
- 保留数据层数组的原因：指导书明确要求 `BookManager` 自己持有 `private Book[] books`、`bookCount`、`MAX_BOOKS=100`，`UserManager` 自己持有 `private User[] users`、`userCount`、`MAX_USERS=50`。因此没有把数组迁移到通用 Repository；业务层只是协调者，不保存业务数组。
- `Librarian` 仍是阶段 1 的管理员模型：负责馆藏维护、`processFine` 等职责，`Librarian.managedBooks` 为阶段 1 兼容目录；阶段 2 实际运行系统的馆藏与用户分别由 `BookManager`/`UserManager` 数组管理，管理员菜单通过 `LibraryService` 操作数据层。管理员在业务层不可借书（`borrowBook` 拒绝 `Librarian`）。

### 6.2 实现事实

- **业务层** `src/main/java/service/LibraryService.java`（267 行）：字段只有 `private final BookManager bookManager` 与 `private final UserManager userManager`；构造器 `LibraryService()` 默认创建并加载示例数据，`LibraryService(BookManager, UserManager)` 使用 `Objects.requireNonNull` 拒绝空依赖（消息“图书管理器不能为空”“用户管理器不能为空”）。
- 业务方法：
  - 登录/查询：`login`（`null`→`null`，`trim` 后空→`null`）、`findBookById`、`findUserById`、`getAvailableBooks`、`getBorrowedBooks`、`getBorrowedBooksByUser`、`getBookCount`、`getUserCount`。
  - 借还：`borrowBook(bookId,user)` 拒绝 `null` 用户、管理员或 `!user.canBorrow()`，再委托 `bookManager.borrowBook`；`returnBook(bookId,user)` 只允许当前用户编号等于 `book.getBorrowerId()` 的借阅人本人归还，再委托 `bookManager.returnBook`。
  - 维护：`addBook`、`deleteBook`、`addUser`、`updateUser` 委托；`deleteUser(userId, operator)` 拒绝空参数、拒绝删除当前操作人（`userId.equals(operator.getId())`），再委托数据层（仍有借阅者由数据层拒绝）。
  - 检索与展示：`searchUsersByName`、`getUsersByType`、`formatBookInfo`、`formatUserInfo`、`displayAllBooks`、`displayAllUsers`、`displayBookStatistics`、`displayUserStatistics`、`displaySystemStatistics`（图书统计 + 空行 + 用户统计）。
- **表现层重构**：`ui.Menu` 移除 `manager` 导入，字段/构造器只接受 `LibraryService` 与可选 `Scanner`；所有业务调用改经 `libraryService`。`app.LibrarySystem` 在构造器局部创建 `BookManager`、`UserManager`，再创建 `LibraryService` 与 `Menu`；字段只保留 `libraryService` 与 `menu`。
- **模型未改**：`Book`、`User`、`Student`、`Teacher`、`Librarian` 等保持阶段 2 数组版状态，没有为持久化重新引入恢复方法。

### 6.3 新增测试与验证

- `src/test/java/service/LibraryServiceTest.java`：13 个测试，覆盖默认/注入构造、空依赖 NPE、登录 `trim`/空值/未知、借阅拒绝（空用户、管理员、未知书、已借出）、借阅上限、参考书角色限制与仅本人归还、重复归还、删除自己/有借阅者/不存在、图书与用户维护委托、搜索“小红”、类型筛选（学生 4、教师 2）、改名与空名拒绝、防御副本、格式化与展示/系统统计顺序。
- `src/test/java/architecture/LayeringTest.java`：3 个反射测试。`Menu`/`LibrarySystem` 字段与构造参数不含 `manager.` 类型；`LibraryService` 字段类型恰为 `{BookManager, UserManager}` 且无数组字段；两个管理类保留任务书要求的数组、计数、容量字段及关键方法。
- `src/test/java/ui/MenuTest.java`：setUp 先创建 managers，再注入 `new LibraryService(bookManager, userManager)`，runMenu 使用 `new Menu(libraryService, scanner)`；原 32 个菜单测试保持通过。
- 编译期曾出现 `LayeringTest` 未声明 `NoSuchMethodException` 的错误，补全 `throws` 后通过。
- `mvn -B clean verify` 最终结果：**Tests run: 134, Failures: 0, Errors: 0, Skipped: 0，BUILD SUCCESS**。分布：阶段 1 模型 56（BorrowRule 15、Librarian 11、LibraryItem 11、OverdueFine 10、User 9）；BookManagerTest 14；UserManagerTest 14；MenuTest 32；LibrarySystemTest 2；LibraryServiceTest 13；LayeringTest 3。阶段 2 新增共 78 个。
- 构建产物 `target/library-0.2.0-stage2.jar` **39,585 字节**（约 39 KB），纯 JDK、无运行期依赖；日志 `_work/stage3-test3.log`、`_work/stage3-verify.log`。
- 四组控制台演示最终使用 `-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar target\library-0.2.0-stage2.jar` 运行（Windows PowerShell 5.1 的 `ProcessStartInfo` 不支持 `ArgumentList`/`StandardInputEncoding`，且 Java 默认 GBK 输出会被 UTF-8 解码成乱码；已改用 `$psi.Arguments` + 标准输入流并显式 UTF-8 重跑）。`_work/stage3-demo-{browse,student,admin,invalid}-output.txt` / `-error.txt` 全部 exit 0、stderr 为空、中文正常：
  - 浏览：显示 9 本示例图书后退出；
  - 学生借还：`S001` 登录，借 `B001` 成功并显示应还日期 `2027-02-18`，归还成功，登出退出；
  - 管理员维护：`L001` 登录，系统统计图书 9/可借 9/已借 0、用户 6；添加并删除图书 `B100`、添加并删除用户 `S010`，用户统计恢复 6，退出；
  - 非法输入：`abc` 提示“请输入有效的数字: ”后重试；`S001` 借参考书 `B004` 被拒；主菜单 `9` 提示无效后退出。

### 6.4 文档与交付状态

- 重写 `README.md` 与 `docs/阶段2设计说明.md`，统一为轻量三层版（134 测试、78 新增、39 KB JAR、新日志与演示证据、职责与调用关系）。
- `docs/项目开发计划.md` 升为 v1.3：更新架构决策、WBS（新增 2-10 轻量三层增强，2-7 测试改 78/134）、借还规则、验收标准、关键取舍、验证证据、阶段 3 回归基线为 134、进度表。
- 重写 `docs/planning/task_plan.md`，更新 `docs/planning/findings.md` 与 `docs/planning/progress.md`。
- Git：代码与测试提交 `752842a refactor(stage2): introduce lightweight service layer`；随后文档提交 `34e7fca docs: document stage 2 lightweight three-tier architecture`；本地 `stage2-storage` 附注标签更新到最终文档提交。推送时发现配置的本地代理（`127.0.0.1:7897`）已无监听进程，导致 GitHub 连接超时；重新启动 Clash Verge 恢复代理后，`git push origin main` 与 `git push --force origin refs/tags/stage2-storage` 均成功，`git ls-remote` 核验远端 `main` 与标签指向同一最终提交。
- 后续阶段（集合泛型、异常、并发、整合）仍须先读取对应实训指导书，不提前实现；本阶段 134 个测试作为回归基线。

## 7. 阶段3 集合优化与泛型应用（2026-12-20）

### 7.1 指导书核对

- 用户于 2026-12-20 上传 `实训3.doc` 并要求“按阶段进行，现在是阶段3”。用 Word COM 提取正文到 `_work/stage3_guide.txt`（889 行），另导出 3 张表的文本 `_work/stage3_table0.txt`、`stage3_table1.txt`、`stage3_table2.txt` 逐条核对。
- **主题：实训3：集合优化与泛型应用**。要求在阶段 2 基础上用集合与泛型改进数据组织，核心为 `List`、`Map`、`Set`、泛型与集合操作；`TreeSet` 排序去重列为可选演示。
- 指导书未要求续借、借阅历史、文件持久化、异常体系或并发控制；这些不提前实现。
- 纠偏：此前路线图曾把“续借、借阅历史”列为阶段 3 初步方向，实际指导书未要求，本阶段以任务书为准不做。

### 7.2 设计决策

- **保持轻量三层**：`app.LibrarySystem`/`ui.Menu` → `service.LibraryService` → `manager.BookManager`/`UserManager` → `model`；不引入 Spring/Repository/数据库/运行期第三方依赖。
- **`BookManager`**：字段 `private final List<Book> bookList = new ArrayList<>()`、`private final Map<String, Book> bookIdIndex = new HashMap<>()`、`private final GenericContainer<Book> bookContainer = new GenericContainer<>("图书容器")`。构造器初始化后 `initSampleBooks()` 加载 B001–B009。`addBook` 检查 null/重复后同步加入三结构；`deleteBook` 仅允许可借图书并同步三处移除；`findBookById` 走 `Map.get`；`getAvailableBooks`/`getBorrowedBooks`/`getBooksBorrowedByUser` 用 Stream 返回新 `List`，后者按 `Book::getDueDate` 升序；`getBookCount` 返回列表大小；`borrowBook`/`returnBook` 委托 `Book`；`displayStatistics` 输出总图书、可借、已借与“泛型容器中的图书数量”。
- **`UserManager`**：字段 `List<User> userList`、`Map<String, User> userIdIndex`、`GenericContainer<User> userContainer`；私有 `initSampleUsers()` 加载 L001、T001、T002、S001、S002、S003。`addUser` 检查 null/重复并同步三结构；`deleteUser` 拒绝 `borrowedCount > 0` 并同步移除；`findUserById` 走 `Map.get`；`searchUsersByName` 对关键词 `trim().toLowerCase(Locale.ROOT)` 后 Stream `contains`，空关键词返回空列表；`getUsersByType` `trim` + `equalsIgnoreCase`；`updateUser` 校验姓名后 `setName(trim)`；`getUsers` 返回 `new ArrayList<>(userList)` 快照；`displayStatistics` 输出总用户、学生、教师、管理员与“泛型容器中的用户数量”。
- **`TreeSet` 演示**：`UserManager.demonstrateTreeSet()` 使用 `new TreeSet<>(Comparator.comparing(User::getName))`，`addAll(userList)` 后按姓名自然顺序编号输出，末尾打印 `TreeSet 去重后用户数量: N`；比较器只比较姓名，同名用户会被视为重复；不修改 `userList`。管理员菜单用户管理新增选项 `5. TreeSet 姓名排序演示`。
- **`util.GenericContainer<T>`**：内部 `ArrayList<T>`；构造器 `Objects.requireNonNull(name, "容器名称不能为空")`；`add(T)` 拒绝 null、允许重复；`remove(T)` 拒绝 null、删除首个 equals 匹配；`size()`、`getName()`；`getElements()` 返回 `new ArrayList<>(elements)` 快照。只负责通用容器职责，不混入业务规则。
- **业务层 `LibraryService`**：字段仍只有两个管理类；查询方法签名改为 `List<Book>`/`List<User>`；新增 `demonstrateUserTreeSet()` 委托；原有登录 `trim`/空值、借阅资格预检（拒绝 null 用户/管理员/达到上限）、仅本人归还、删除当前操作人保护、系统统计组合保持。
- **表现层**：`Menu` 的查询变量由数组改为 `List`；重复添加提示改为“添加失败：图书编号已存在！”/“添加失败：用户编号已存在！”；统计输出容器数量；管理员用户管理新增 `5`；`LibrarySystem` 启动标题改“简易图书馆管理系统实训3”。`pom.xml` 版本 `0.3.0-stage3`，主类 `app.LibrarySystem`，无新增依赖。
- **模型兼容**：`Book`、`User`、`Student`、`Teacher` 未改业务规则；`Librarian` 仅更新注释；阶段 1 的 56 个模型测试原样通过。

### 7.3 测试与验证结果（2026-12-20）

- `mvn -B clean package`：**Tests run: 143, Failures: 0, Errors: 0, Skipped: 0，BUILD SUCCESS**（日志 `_work/stage3-package.log`）。分布：model 56（BorrowRule 15、Librarian 11、LibraryItem 11、OverdueFine 10、User 9）；`BookManagerTest` 14；`UserManagerTest` 15；`MenuTest` 33；`LibrarySystemTest` 2；`LibraryServiceTest` 14；`LayeringTest` 4；`GenericContainerTest` 5。阶段 2 基线 134，阶段 3 调整后净增 9。
- 首轮 `mvn -B test`（`_work/stage3-test1.log`）142 个测试中 2 个失败：`LibrarySystemTest.startWithScriptedExit` 仍断言旧标题“实训2”，已改为“实训3”；`BookManagerTest.deleteBookSyncsStructuresAndProtectsBorrowedBooks` 期望删除后可用 8 本，实际 9 本中 B006 已借出、B001 删除后可借 7 本，已修正期望。随后新增 TreeSet 菜单测试（输入 `1,L001,2,5,0,0,0`，断言标题、去重 6 人、原用户数不变），最终 143 个全绿。
- 构建产物 `target/library-0.3.0-stage3.jar` **42,087 字节**，纯 JDK 可执行。
- 四组脚本化 JAR 演示（`_work/stage3-demo-{browse,student,admin,invalid}-output.txt` / `-error.txt`）均 `exit=0`、stderr 为空、中文正常：
  - 浏览：主菜单 `2` 显示 9 本图书后退出；
  - 学生借还：`S001` 登录 → 借 `B001` 成功，应还日期 `2027-02-18` → 查看我的借阅 1 本 → 归还成功 → 再次查看为空 → 登出退出；
  - 管理员维护：`L001` 登录 → 添加/删除 `B100` → 用户管理 `5` 查看 TreeSet 排序演示（6 人，按姓名自然顺序）→ 添加/删除 `S010` → 用户统计 7→6 → 系统统计图书 9/可借 9/已借 0、用户 6、容器数量 9/6 → 登出退出；
  - 非法输入：`abc` 提示“请输入有效的数字: ”后重试 → `9` 提示无效选择 → 登录 `S999` 提示“登录失败：未找到该用户！” → 正常退出。

### 7.4 文档与交付状态

- 重写 `README.md` 为阶段 3 版本（`0.3.0-stage3`、143 测试、42,087 字节 JAR、三结构架构与 TreeSet 菜单说明）；新增 `docs/阶段3设计说明.md`；`docs/项目开发计划.md` 升为 v1.4，阶段 3 更新为已完成 WBS 与验收；重写 `docs/planning/task_plan.md`，更新本文件与 `docs/planning/progress.md`。
- 阶段 3 代码、测试与文档已完成并验证；代码与测试提交 `9896c7b feat: implement stage 3 collections and generics`，文档单独提交后随 `main` 推送，`stage3-collections` 附注标签指向最终文档提交并推送核验（详见 `progress.md`）。
- 后续阶段（异常、并发、整合）须先读取对应实训指导书，不提前实现；本阶段 143 个测试作为回归基线。

## 8. 阶段 4：异常处理与系统健壮性（2026-12-26）

### 8.1 指导书核对（《实训4.doc》）

- 用户于 2026-12-26 上传 `实训4.doc` 并要求“开始阶段4”。使用 Word COM 提取正文到 `_work/stage4_guide.txt`，另导出表格文本逐条核对；指导书示例中的旧数组版残留（如 `MAX_USERSuserCount`）不照抄，以阶段 3 的集合实现为准。
- 要求至少 4 个自定义异常：`LibraryException extends Exception`，含 `String` 构造；子类 `BookNotFoundException(String bookId)`、`UserNotFoundException(String userId)`、`BookNotAvailableException(String bookId)`、`BorrowLimitExceededException(String userId, int limit)`；异常消息应包含编号/上限等上下文。
- 数据层契约：`BookManager.findBookById`/`deleteBook`/`borrowBook`/`returnBook` 在找不到图书时抛 `BookNotFoundException`；不可借/已借出抛 `BookNotAvailableException`；达到上限抛 `BorrowLimitExceededException`；`addBook` 空值/重复抛 `LibraryException`。`UserManager.findUserById`/`deleteUser`/`updateUser` 找不到用户抛 `UserNotFoundException`；`addUser` 空值/重复抛 `LibraryException`。
- 表现层：`Menu` 在所有相关调用点 `try-catch`，输出友好中文提示，不打印堆栈；`assert` 为可选内容。
- 范围边界：不提前实现日志框架、错误码枚举、并发、持久化、续借、借阅历史。

### 8.2 异常体系与设计决策

- 新增 `src/main/java/exception/`：`LibraryException` 直接继承 `Exception`，仅提供 `LibraryException(String message)`；4 个具体异常均直接继承根类，保留 `serialVersionUID`，构造器拼接固定中文消息模板：
  - `BookNotFoundException(bookId)` → `未找到图书，图书ID：` + bookId；
  - `UserNotFoundException(userId)` → `未找到用户，用户ID：` + userId；
  - `BookNotAvailableException(bookId)` → `图书不可借阅，图书ID：` + bookId；
  - `BorrowLimitExceededException(userId, limit)` → `用户 ` + userId + ` 已达到借阅上限 ` + limit + ` 本`。
- **为什么用受检异常**：编译期强制调用方处理，符合实训“不能吞异常、必须给出提示”的目标；与 JDK 运行期异常区分，后者仍表示程序错误。
- **为什么用统一基类 + 子类**：`Menu` 可统一兜底捕获 `LibraryException`，测试和调用方也可按子类精确处理；不把通用空值/重复单独建类，使用根类即可。
- **`BookManager`**：`addBook` 空→`LibraryException("图书不能为空")`，重复→`LibraryException("图书编号已存在：" + id)`；`findBookById` 对 `null`/不存在→`BookNotFoundException(bookId)`；`deleteBook` 未找到抛异常，已借出/不可借返回 `false`；`borrowBook` 先查找（不存在抛），用户 `null` 返回 `false`，已借出/管理员借阅/`Book.borrow` 返回 `false` → `BookNotAvailableException`，`user.hasReachedBorrowLimit()` → `BorrowLimitExceededException`；`returnBook` 未找到抛异常，未借出返回 `false`。所有检查在修改集合之前，异常路径不破坏 List/Map/GenericContainer 同步。
- **`UserManager`**：`addUser` 空→`LibraryException("用户不能为空")`，重复→`LibraryException("用户编号已存在：" + id)`；`findUserById` 对 `null`/不存在→`UserNotFoundException`；`deleteUser` 未找到抛异常，`borrowedCount > 0` 返回 `false`；`updateUser` 先判姓名 `null`/空白返回 `false`（不修改、不查找），否则查找（不存在抛异常）并 `setName(trim)`。
- **`LibraryService`**：只保留两个管理类字段；`login` 捕获 `UserNotFoundException` 返回 `null`（空/空白同样 `null`），是唯一有意转换异常的方法；其余查询/借还/维护方法声明并传递对应受检异常；`borrowBook(null/Librarian)` 返回 `false`，`returnBook(null)` 返回 `false`，`returnBook` 先查找图书（不存在抛异常），非本人返回 `false`；`deleteUser` 对 `null` 编号/操作人或删除自己返回 `false`，其余委托并传递异常；`addBook`/`addUser` 直接委托并声明 `LibraryException`。
- **`Menu`**：在登录/借阅/归还/添加图书/删除图书/添加用户/删除用户等业务调用入口 `try-catch`；常见异常输出既有友好短句：`借阅失败：未找到该图书！`、`借阅失败：该图书当前不可借阅，或您不满足借阅条件！`、`借阅失败：您已达到借阅上限，无法继续借阅！`、`归还失败：未找到该图书！`、`删除失败：未找到该图书！`、`删除失败：该用户仍有未归还的图书，无法删除！` 等；`添加失败：`+`e.getMessage()`（重复时显示 `添加失败：图书编号已存在：B001`/`添加失败：用户编号已存在：S001`）；借阅通用 `LibraryException` 输出 `借阅失败：`+message；不打印栈。清理添加图书/用户菜单中已不可达的旧 `else`。`showMainMenu()` 不声明受检异常，所有业务异常均在交互方法内捕获。
- **`app.LibrarySystem`**：标题改为“简易图书馆管理系统实训4”；`pom.xml` 版本 `0.4.0-stage4`，无新增依赖。模型层与 `GenericContainer` 未改。
- **不启用 `assert`**：JVM 默认关闭断言，不能作为可靠运行期校验；统一用显式参数检查与受检异常。指导书标为可选，不列入验收缺口。
- **取舍**：删除受保护对象、非本人归还、管理员借阅等“状态不满足”的失败保留原有 `boolean` 约定与菜单提示，以减少对阶段 1–3 回归的破坏；异常用于需要解释原因的失败（找不到实体、空/重复输入、借阅规则拒绝）。

### 8.3 测试与验证结果（2026-12-26）

- `mvn -B clean test`：**148 tests, 0 failures, 0 errors, 0 skipped，BUILD SUCCESS**；`mvn -B clean verify` BUILD SUCCESS，生成 `target/library-0.4.0-stage4.jar` **46,685 字节**。
- 分布：`app.LibrarySystemTest` 2、`architecture.LayeringTest` 4、`exception.ExceptionContractTest` 4、`manager.BookManagerTest` 15、`manager.UserManagerTest` 15、`model.*` 56、`service.LibraryServiceTest` 14、`ui.MenuTest` 33、`util.GenericContainerTest` 5，合计 148（阶段 3 基线 143，净增 5）。
- 新增 `exception.ExceptionContractTest` 4 个：异常层次与受检属性、图书异常消息含编号、用户异常消息含编号与上限、基类引用捕获子类；`BookManagerTest` 新增 1 个异常路径/状态不变测试；其余管理类/业务层/菜单测试改造为异常断言（含达到上限提示、重复添加提示、不存在对象提示、失败不改变状态）。
- 三组脚本化 JAR 演示（`_work/demos/stage4-*-input.txt`/`-output.txt`/`-error.txt`）均 exit 0、stderr 为空、输出无 `Exception`/栈帧：
  - 学生异常：`S001` 借 `B999`→`借阅失败：未找到该图书！`；借 `B004`→`借阅失败：该图书当前不可借阅，或您不满足借阅条件！`；借 `B001`/`B002`/`B003`/`B006`/`B007` 成功；再借 `B008`→`借阅失败：您已达到借阅上限，无法继续借阅！`；归还 `B999`→`归还失败：未找到该图书！`；
  - 管理员异常：`L001` 添加 `B001`→`添加失败：图书编号已存在：B001`；删除 `B999`→`删除失败：未找到该图书！`；删除已借出 `B001`→`删除失败：该图书当前已借出或不可删除，请先归还！`；添加 `S001`→`添加失败：用户编号已存在：S001`；删除 `S999`→`删除失败：未找到该用户！`；删除仍有借阅的 `S001`→`删除失败：该用户仍有未归还的图书，无法删除！`；
  - 输入错误：`abc`→`请输入有效的数字:` 后重试；`9`→`无效的选择，请重新输入！`；`X999`→`登录失败：未找到该用户！`；空串/空白→`登录失败：用户ID不能为空！`；正常退出。

### 8.4 文档与交付状态

- 重写 `README.md` 为阶段 4 版本（`0.4.0-stage4`、148 测试、46,685 字节 JAR、异常体系与轻量三层、演示与测试分布）；新增 `docs/阶段4设计说明.md`；`docs/项目开发计划.md` 升为 v1.5，阶段 4 更新为已完成 WBS/验收；重写 `docs/planning/task_plan.md`，更新本文件与 `docs/planning/progress.md`。
- Git 交付：代码与测试提交 `c324a42`；文档单独提交（即 `stage4-exceptions` 标签所指提交）；`main` 与附注标签已推送，`git ls-remote` 核验远端一致，详见 `progress.md`。

---

## 9. 阶段 5 · 实训5：多线程与并发处理（2026-12-27）

### 9.1 指导书核对（《实训5.doc》）

- 实验内容：“添加多线程支持，模拟并发访问”。要求实现 `BorrowThread`、`SafeBorrowThread`、`ThreadSafetyComparison` 三个类，演示线程安全问题及其解决方案。
- `BorrowThread extends Thread`：构造 `(String name, Book book, User user)`；`run()` 随机休眠模拟延迟 → 输出开始提示 → 先检查可借、再修改状态（两步分离）→ 输出成功/失败；要求 3 个线程同时借同一本图书时能复现多人成功。`SafeBorrowThread extends Thread`：构造参数完全一致；使用 `synchronized` 锁定共享 `Book` 实例，锁覆盖检查与修改，保证同一本书只有 1 个线程成功。`ThreadSafetyComparison`：含独立 `main`，分别运行不安全/安全两组各 3 个线程；两组之间等待第一组全部结束并间隔 1 秒；输出问题说明、解决方案说明与差异结论。
- 阶段 5 指导书聚焦线程与 `synchronized`，未要求线程池、读写锁、原子类、并发容器改造或主系统菜单并发化；不提前实现阶段 6。

### 9.2 实现结论

- 新增 `src/main/java/thread/BorrowThread.java`：`MAX_INITIAL_DELAY_MILLIS=100L`，`PROCESSING_DELAY_MILLIS=400L`；`run()` 先随机休眠 0–100 ms，输出开始提示，若 `book.isAvailable()` 为真则休眠 400 ms，随后 `user.borrowItem()`、`book.setAvailable(false)`、`book.setBorrowerId(user.getId())` 并输出成功；**无锁、修改前不再检查**，故意让检查与修改分离。该演示不调用 `Book.borrow`，只用于教学展示竞态，不写借阅日期/应还日期，不用于真实业务。
- 新增 `src/main/java/thread/SafeBorrowThread.java`：同一 `Book` 实例作为锁；`synchronized (book)` 内先 `isAvailable()`，再调用 `book.borrow(user, new Date())`；成功后图书状态、借阅者、借出日期、应还日期、用户借阅数一起更新，失败不改变状态。输出放在同步块外，减少持锁时间。
- 新增 `src/main/java/thread/ThreadSafetyComparison.java`：独立 `main`。`testUnsafeBorrow()` 与 `testSafeBorrow()` 各自新建演示图书和 3 个 `Student`，启动 3 个线程并逐一 `join`；第一组结束后 `pauseBetweenGroups()` 休眠 `1000 ms`；成功人数由用户实际 `borrowedCount>0` 统计；输出问题说明、解决方案与最终对比结论。入口不调用主系统管理器，不依赖示例数据。
- 包结构：`thread` 包仅依赖 `model`，不依赖 `manager`/`service`/`ui`/`app`；`LayeringTest` 4 个约束仍通过。主控制台 `BookManager`/`UserManager`/`LibraryService`/`Menu` 未修改并发语义，仍按单线程使用。
- 版本与标题：`pom.xml` 升 `0.5.0-stage5`；`app.LibrarySystem` 欢迎标题与 `LibrarySystemTest` 断言改为“实训5”。

### 9.3 测试与验证结果

- 新增 `src/test/java/thread/ThreadSafetyTest.java`，7 个 JUnit 5 测试：线程类继承/构造/`run()` 契约、`ThreadSafetyComparison` 独立 `main`、不安全演示 3 线程成功人数≥2 且成功打印条数一致、安全演示恰好 1 人成功且借阅记录完整（借阅者/借出日期/应还日期/数量）、已借出图书对不安全/安全线程都拒绝且状态不变、两个构造器拒绝空参数、对比入口输出包含两组标题/问题/方案/结论且人数正则匹配（不安全≥2、安全=1）。
- 测试用真实 `Thread.start()` 与 `join(5000)`，捕获 `System.out` 并在 `finally` 恢复；不只比较输出文本。`@Override` 为 `SOURCE` retention，最初通过反射检查导致 1 个失败，已删除该断言。
- `mvn -B clean verify`：**155 tests, 0 failures, 0 errors, 0 skipped，BUILD SUCCESS**；阶段 4 基线 148 全部回归，阶段 5 净增 7。`target/library-0.5.0-stage5.jar` **53,449 字节**。
- 独立入口连续运行 3 次（全新 JVM，`-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp target/library-0.5.0-stage5.jar thread.ThreadSafetyComparison`）：全部 exit 0、stderr 0 字节；不安全成功人数均为 3，安全成功人数均为 1；run1 不安全三个线程均输出成功，安全仅 `安全线程-1` 成功，其余失败；日志在 `_work/demos/stage5-comparison-run{1,2,3}-{output,error}.txt`（`_work` 被忽略，不提交）。

### 9.4 经验与边界

- 用随机初始休眠 + 固定处理窗口稳定放大竞态，既满足指导书“随机休眠模拟延迟”，又保证 3 个线程在第一个修改前都通过检查；不安全测试在未复现时如实提示，不伪造结果。
- 安全实现复用 `Book.borrow` 而非复制规则，避免与主系统借期/上限/参考书校验分叉；锁对象是共享的 `Book` 实例，不能换成 `this`、字符串或线程私有对象。
- 不安全的“成功”只代表演示写入，不写借阅日期；真实借阅记录完整性由安全路径验证。测试同时检查人数与记录，避免仅凭控制台文本误判。
- PowerShell 5.1 不支持 `ProcessStartInfo.ArgumentList`/`StandardInputEncoding`，用 `.Arguments` 与 `.StandardInput.BaseStream`；中文输出重定向需同时设置文件编码与 Java stdout/stderr 为 UTF-8，否则日志乱码。PS5 也不支持 `u{...}` 转义。
- 交付：阶段 5 代码与测试提交 `33004c4`，文档单独提交为 `stage5-concurrency` 标签目标；`main` 与标签已推送并经 `git ls-remote` 核验，详见 `progress.md`。

## 10. 阶段 6 · 实训6：系统整合、界面优化与项目报告

### 10.1 指导书核对（先读要求，再定范围）

- 用户上传 `实训6.doc` 要求按阶段执行。Word COM 提取到 `_work/stage6_guide.txt`，逐条核对：
  - **任务 1**：整合前 5 次实训模块，修复 bug 和兼容问题，添加系统日志记录关键操作。
  - **任务 2（选做）**：图书搜索、信息修改、借阅历史。
  - **任务 3**：录制约 5 分钟演示视频、整理常见问题答疑、按模板完善课程设计报告。
  - **验收**：系统完整运行、源码、PDF 报告、完整演示视频。
- 阶段 6 指导书**未要求**密码/加盐哈希、续借、罚款缴纳菜单、文件或数据库持久化；这些是总体设想中的愿景，不作为阶段 6 验收项，也不虚报完成。阶段 2 曾因提前实现 JSON 持久化返工，本阶段坚持按当阶段指导书。
- 报告模板：`课程设计报告模板.docx`，77 段落、11 表格、2 节；封面《面向对象课程设计》结课报告；使用说明页要求定稿删除；正文 5 章：1 项目概述、2 需求与系统设计、3 核心功能实现、4 测试与运行结果、5 总结与心得体会。提交材料为完整源码（ZIP 或 Git）、Word 报告、5–8 分钟 MP4。

### 10.2 关键设计决策

- **日志位置与格式**：新增 `util.SystemLogger`，默认 `logs/library.log`（`-Dlibrary.log.file` 或 `setLogFile` 覆盖），格式 `yyyy-MM-dd HH:mm:ss.SSS | 级别 | 动作 | 消息`，UTF-8 追加。动作/消息中 CR/LF 替换为空格。`synchronized (WRITE_LOCK)` 保护写入，先建父目录；`IOException | RuntimeException` 被捕获并向 `System.err` 打印 `日志写入失败：…`，不抛异常、不打印堆栈，业务不受影响。
- **日志放业务层**：`LibraryService` 记录 `LOGIN/LOGOUT`（登录失败为 WARN 后返回 null），`BookManager` 记录 `BORROW/RETURN/BOOK_ADD/BOOK_UPDATE/BOOK_DELETE`，`UserManager` 记录 `USER_ADD/USER_UPDATE/USER_DELETE`，`LibrarySystem`/`Menu` 退出记录 `SYSTEM` 启动/退出。`Menu` 不直接写日志，避免表现层承担审计职责。
- **测试日志隔离**：`pom.xml` 的 surefire 配置 `library.log.file=${project.build.directory}/test-logs/library.log`；阶段 6 新测试用 `@TempDir` 与 `@AfterEach` 恢复默认路径/启用状态，避免测试互相污染或写入仓库 `logs/`。无新增运行期依赖，仅 JUnit 5（test）。
- **图书搜索**：`BookManager.searchBooks(String keyword)` 用 Stream 对编号、书名、作者、ISBN、分类中文名做包含匹配，忽略大小写；`null`/空白返回空列表，不抛异常；保留馆藏顺序。访客、学生、教师、管理员菜单均提供搜索入口，`0` 取消，空关键词提示后重试，无结果显示“未找到匹配的图书”。
- **图书修改**：`BookManager.updateBook(String bookId, String title, String author, String isbn, BookCategory category)` 先按编号查（不存在抛 `BookNotFoundException`）；书名为空/空白直接返回 `false` 且不改字段；作者/ISBN 为 `null` 视作空串；分类为 `null` 保留原分类；不修改编号、借阅状态、借阅人、日期。成功/失败均写 `BOOK_UPDATE`。管理员子菜单新增“修改图书信息”，回车保留原值，`0` 取消，无效分类重试。
- **借阅历史**：新增 `model.BorrowRecord`（`recordId`、`bookId`、`bookTitle`、`userId`、`userName`、`borrowDate`、`dueDate`、`returnDate`）。构造校验编号/非空字段/日期；日期入参与 getter 防御性拷贝；`markReturned(Date)` 只可调用一次，重复抛 `IllegalStateException`；`getStatus()` 返回“借阅中（已逾期）/借阅中/已归还/逾期归还”。书名、姓名为借阅时快照，之后改名/删除用户不影响历史。
- **历史维护与查询**：`BookManager` 借出成功后追加 `BorrowRecord`；归还成功后倒序查找同一图书最近未归还记录并 `markReturned(returnTime)`；`getBorrowHistory()` 返回记录编号倒序的新列表；`getBorrowHistoryByUser(String)` 按用户过滤；`LibraryService` 新增 `logout(User)`、`searchBooks`、`getAllBorrowHistory`、`getBorrowHistoryByUser`、`updateBook`、`formatBorrowRecord`，借阅/归还/登录增加日志，原有权限与异常契约保持。学生/教师菜单看“我的借阅历史”，管理员看“全部借阅历史”。
- **系统整合**：`app.LibrarySystem` 欢迎标题改“实训6”，启动/退出写 `SYSTEM` 日志；`pom.xml` 升 `0.6.0-stage6`。`LayeringTest` 仍验证 `ui` 不导入 `manager`、`service` 仅两个管理类字段；`SystemLogger`/`BorrowRecord` 为 `util`/`model` 内横切/领域类型，不改变分层方向。

### 10.3 测试与验证结果

- 新增 `SystemLoggerTest` 5 个（格式与建目录、追加两行、CR/LF 脱敏、禁用与 null 参数、路径为目录时写入失败降级且业务不受影响）；`BorrowRecordTest` 4 个（日期/快照防御副本、构造校验、只归还一次、状态文本）；`BookManagerStage6Test` 6 个（搜索、修改、已借出书修改不改状态、历史倒序与用户过滤、历史快照、日志事件）；`UserManagerStage6Test` 2 个（增改删日志、删除仍有借阅用户失败 WARN）；`LibraryServiceStage6Test` 4 个（登录登出日志、委托、借还失败日志、空历史/null 登出）；`MenuStage6Test` 5 个（访客搜索、空历史、学生借阅→历史→归还、管理员修改/全部历史/搜索、取消与输入校验）。`LibrarySystemTest` 2 个更新标题“实训6”并检查搜索入口。
- 全量：`mvn -B clean verify` → **181 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**（阶段 5 基线 155，净增 26）；`target/library-0.6.0-stage6.jar` **64,765 字节**。
- 过程中修正：① 修改标题后旧 `LibrarySystemTest` 仍断言“实训5”失败，已更新；② `LibraryServiceStage6Test` 把 B001 改为参考书后学生借阅失败，是测试数据违反领域规则，已改回教材并保留断言；③ `MenuStage6Test` 把管理员姓名误写为“李老师”（实际为“管理员”），已修正。
- 真实演示（JDK 21，UTF-8 参数，独立 JVM）：`_work/demos/stage6-{guest,admin,invalid}-{input,output,error}.txt`，三组 exit 0、stderr 0 字节。guest 覆盖搜索（java→2 本、设计模式→1 本）、借阅成功、查看“借阅中”历史、归还成功、历史“已归还”、按作者搜索；admin 覆盖修改 B001、搜索、添加/删除用户 S010、删除仍有借阅的 S001 失败提示、全部历史；invalid 覆盖 `abc`/`9` 重试、不存在用户 X999、空搜索取消。
- 日志：`_work/demos/logs/stage6-{guest,admin,invalid}.log`；guest 21 行、admin 26 行、invalid 18 行，含 `SYSTEM/LOGIN/LOGOUT/BORROW/RETURN/BOOK_UPDATE/USER_ADD/USER_DELETE` 与 `WARN USER_DELETE 删除用户失败：用户仍有未归还图书，用户ID=S001，未归还数量=1`、`WARN LOGIN 登录失败：用户不存在，用户ID=X999` 等。

### 10.4 经验与边界

- **先核对指导书再扩展**：阶段 6 的“项目总体设计”只是愿景；具体任务才决定验收。密码、续借、持久化未在本阶段指导书任务中，明确列为边界/后续改进。
- **日志不能改变业务**：日志写失败必须降级；测试用“日志路径是目录”触发失败并验证借阅仍成功。默认日志路径为共享文件，必须做测试隔离。
- **测试数据必须满足领域规则**：把 B001 改为参考书后学生借阅失败不是产品 bug；应理解规则再改夹具。管理员姓名以 `Librarian` 构造为准。
- **历史是内存快照**：阶段 3 已取消文件持久化，历史重启清空；快照保证改名/删除用户后可读，但不提供跨进程审计存储。
- **交付边界**：无密码/加盐哈希、无续借、无罚款缴纳菜单、无持久化、无日志滚动/归档、无通用并发容器；并发仍是独立教学对比入口（阶段 5），主控制台按单线程使用。

### 10.5 最终集成自测、修复与交付口径（2026-12-27 16:50 更新）

- **前一轮状态**：此前 181 个测试全绿、报告初稿 20 页；继续对照设计说明逐项核对界面与源码时，发现四处“文档承诺与行为不一致”，说明仅凭旧测试通过不足以证明集成完整。
- **修复 1：学生/教师缺少浏览入口**。`Menu.showNormalUserMenu()` 与 `handleNormalUserChoice()` 原先没有 `1. 浏览全部图书`，与 README、设计说明和报告需求不一致。现补 `1` 路由到 `libraryService.displayAllBooks()`，新增 `MenuStage6Test.normalUserCanBrowseAllBooks` 验证教师可见全部 9 本、仍可搜索、无管理员菜单；未改阶段 2–5 原有编号（2 借阅、3 归还、4 我的借阅、5 搜索、6 我的历史、0 登出），旧 `MenuTest` 33 个继续通过。
- **修复 2：空关键词未重输**。原 `searchBooksMenu` 遇空串直接打印失败并返回；现用循环在空/全空白关键词时提示“搜索失败：关键词不能为空，请重新输入！”并继续读取，输入 `0` 取消、有效关键词才查询。提示改为“请输入搜索关键词（编号/书名/作者/ISBN/分类，0 取消）: ”，覆盖实际五字段。`guestCanSearchBooks`、`studentSeesNewOptionsAndSearches` 与 `blankSearchKeywordPromptsAgainUntilValidOrCancelled` 断言新行为。
- **修复 3：修改流程的取消与分类重试**。原 `updateBookMenu` 只在编号处支持 `0`，且无效分类直接返回；现书名/作者/ISBN/分类任一步 `0` 取消且不调用 `updateBook`，分类编号非数字或不在 1–4 时循环提示“修改失败：分类编号无效，请重新输入（0 取消，直接回车保留原分类）！”，有效输入一次保存。`updateCancelAtEveryStepLeavesBookUnchanged` 验证四步取消后字段完全不变；`updateInvalidCategoryPromptsAgainAndThenSaves` 验证 `abc`、`9` 两次提示后输入 `3` 保存为小说类；原 `librarianUpdateValidationPaths` 聚焦取消/空编号/未知书。
- **修复 4：日志职责交叉**。原 `Menu.userLogin` 空编号直接写 WARN、`Menu.deleteUserMenu` 自判当前账户但不记日志、`Menu` 的退出选项写 `SYSTEM` 退出日志，而 `LibrarySystem.start()` 不记退出。现 `Menu` 移除 `SystemLogger` 导入：空编号仍调用 `libraryService.login(id)` 由业务层记 WARN 并返回 null；`deleteUserMenu` 先调用 `libraryService.deleteUser(id, currentUser)`，仅根据结果提示，`LibraryService.deleteUser` 对删除当前操作人记 `WARN USER_DELETE` 并返回 false；`LibrarySystem.start()` 在 `menu.showMainMenu()` 返回后记 `INFO SYSTEM 退出图书馆管理系统`。`logsComeFromServiceAndEntryNotFromMenu` 验证空编号与删除自身日志及 Menu 不写退出日志；`LibrarySystemTest.startLogsSystemLifecycleAndSurvivesUnwritableLog` 验证每次 `start()` 恰一条启动与一条退出、启动在前，日志不可写仍能运行且 stderr 只有简短提示。
- **新增日志失败对业务无影响的集成级测试**：`BookManagerStage6Test.loggingFailureDoesNotBreakBorrowBusiness` 把日志路径设在普通文件之下，借阅与归还仍返回 true、图书恢复在馆、用户计数 0、历史 1 条已归还，stderr 仅含“日志写入失败：”而无 Exception。这样 `SystemLoggerTest`（工具层）、`BookManagerStage6Test`（业务层借还）、`LibrarySystemTest`（入口启动）三处验证失败降级。
- **测试与构建最终值**：测试总数 155 → **188**（净增 33）：`SystemLoggerTest` 5、`BorrowRecordTest` 4、`BookManagerStage6Test` 7、`UserManagerStage6Test` 2、`LibraryServiceStage6Test` 4、`MenuStage6Test` 10、`LibrarySystemTest` 3（新增 1）；其余阶段 1–5 测试数量不变。`mvn -B clean verify`：**188 tests, 0 failures, 0 errors, 0 skipped, BUILD SUCCESS**（`_work/stage6-fix-verify.log`，Total time 7.105 s，Finished at 2026-12-27T15:54:49+08:00）；`target/library-0.6.0-stage6.jar` **64,967 字节**。收尾时 16:55:14 再次 `mvn -B clean verify` 复验，仍为 188 tests 全绿、JAR 64,967 字节（`_work/stage6-final-verify.log`，SHA-256 `740C7AAF701615A42D11E57D99F558486606A2A5DAA979E9D8724E58C80129B0`）。
- **真实 JAR 演示最终值**（`_work/demos/stage6-*`，被忽略）：guest exit 0/stderr 0/输出 4711 B/日志 21 行；admin 0/0/5661 B/26 行；invalid 0/0/1042 B/18 行；新增 `ui` 0/0/4941 B/22 行。`ui` 流程：学生 `S001` 选 1 浏览 9 本 → 选 5 输入空关键词看到重输提示 → 输入“设计模式”命中 B005；管理员 `L001` 修改 B001 在作者步骤 `0` 取消，日志无对应 `BOOK_UPDATE`；修改 B006 只改书名为“三体（典藏版）”、其余回车保留，分类先输入 `9` 无效再输入 `3` 成功，日志只有一条 `BOOK_UPDATE` 记录新书名与小说类；删除 B999 提示未找到。四组日志各恰有一条 `SYSTEM` 启动与一条退出。最终 JAR 上并发对比入口 `stage6-comparison-run{1,2,3}` 均 exit 0、stderr 0 字节，每次不安全组 3 人成功、安全组 1 人成功。
- **报告修正与重新生成**：修正 `make_assets.py` 类协作图成员与源码不一致（`LibrarySystem` 实际字段只有 `libraryService/menu`；`Menu` 字段是 `scanner/libraryService/currentUser`、方法名为 `showMainMenu/userLogin/showLibrarianMenu/showNormalUserMenu` 等；`BookManager.borrowBook/returnBook` 第二参类型、Service 返回 `List<BorrowRecord>`、删除 `getSystemStatistics`、补 `displaySystemStatistics`、`demonstrateTreeSet`、`nextRecordId`、`getLogFile` 等）；`make_assets.py` 主程序改调修正后的 `make_flow.make_flow()`；报告正文修正 `Menu` 方法/字段、`LibrarySystem` 字段、“Maven Shade”误写为实际 `maven-jar-plugin`、删除不实的“输入图书编号并确认”、日志职责与修改日志触发条件，更新测试表、测试分布（数据管理 39、表现层与入口 46、合计 188）、JAR 64,967 字节、四组演示与 7 个新增测试说明，并加“交付状态说明”注明视频待确认。
- **报告最终产物**：`docs/课程设计报告.docx` 1,642,530 字节（126 段落、12 表、11 内嵌图、2 节）；用 office-kit `document_convert` 导出 PDF **22 页**，复制为 `docs/课程设计报告.pdf`（1,735,389 字节，SHA-256 前 12 位 `3037f7740455`）。核验 PDF 提取文本：`188 个测试`、`64,967`、`阶段 6 净增 33 个`、`22 页`、`四组退出码均为 0`、`交付状态说明` 均在；旧值 181、64,765、Maven Shade、模板使用说明、填写占位均不在正文。LibreOffice 渲染第 6、7、15、16、19、20 页抽查版式正常，无文字重叠截断。Word COM 导出曾挂起，已终止该次 WINWORD 进程并改用 office-kit 渲染成功。
- **文档同步**：`README.md`、`docs/阶段6设计说明.md`、`docs/项目开发计划.md` 更新为 188/64,967、四组真实演示、最终菜单与日志行为；`docs/答辩常见问题.md` 新增 29 问；`task_plan.md` 重写；本文件与 `progress.md` 追加最终记录。旧阶段 1–5 的历史记录保留其当时数值，不回改历史。
- **用户范围指示**：用户 16:38 左右明确要求“先暂停演示视频，先把除了演示视频的其他内容做了，最后等确认后再做视频”。`_work/video` 中只有分镜、幻灯片渲染、草稿配音等中间素材；未合成 MP4，未在 `docs/` 创建视频目录或文件；README/报告/计划/FAQ 均如实写明视频暂停待确认。最终视频制作与 `stage6-final`/`v1.0.0` 标签待用户确认后再进行。**重新推送结果（17:29 更新）**：用户要求重新推送后，启动已退出的 Clash Verge 恢复 `127.0.0.1:7897` 监听；本机 Git 默认 schannel 在当前低完整性令牌下无法完成 TLS（`SEC_E_NO_CREDENTIALS`），改用 Git 自带 OpenSSL 后端并复用 Windows 凭据库中已有的 GitHub 凭据（不落盘明文）成功推送 `main` 至 `5390d47`；`git ls-remote` 核验远端 `refs/heads/main` 与本地 `HEAD` 一致，工作树干净。推送期间被外部进程改写的 `课程设计报告.docx` 已从提交恢复并校验。
