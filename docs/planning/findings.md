# 调研与发现记录

## 1. 课程考核要求（评分表图片，2026-12-19）

| 评价项目 | 考核内容 | 提交要求 |
|---|---|---|
| 完整系统源代码 | 整合各模块，实现可运行系统，代码结构清晰、符合面向对象原则 | 打包为 ZIP 或提供 Git 仓库链接 |
| 课程设计报告 | 系统分析、设计思路、类图、核心代码说明、测试与总结等 | WORD 格式，结构完整、图文并茂 |
| 系统演示视频 | 展示主要功能，讲解设计思路与实现亮点 | 5–8 分钟，MP4 格式 |

## 2. 实验指导书要点（`实训1.doc`，Word COM 转 docx 后用 python-docx 提取）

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
|---|---|---|
| 教材 TEXTBOOK | 90 | 60 |
| 参考书 REFERENCE_BOOK | 30 | 不可借阅 |
| 小说 FICTION | 30 | 30 |
| 其他（含期刊、未指定） | 默认 60 | 默认 30 |

**罚款费率（元/天）**
| 分类 | 费率 |
|---|---|
| 教材 TEXTBOOK | 0.3 |
| 参考书 REFERENCE_BOOK | 1.0 |
| 小说 FICTION | 0.5 |
| 期刊 PERIODICAL | 0.8 |
| 未指定分类 | 0.5 |

- 逾期天数不足 1 天按 1 天计；未逾期返回 0。

## 3. 环境与仓库事实

- 工作目录 `D:\Oct-2\Desktop\图书管理系统`，原始仅有 `实训1.doc`。
- 远程仓库 `https://github.com/franescoothman-beep/Library-management-system.git`：2026-12-19 创建、public、默认分支 `main`、**空仓库**（API `size: 0`，无任何分支/提交）。
- 本机网络需经本地代理 `127.0.0.1:7897`（Clash Verge / mihomo）访问 GitHub 与 Maven Central；已在仓库级配置 `http.proxy` / `https.proxy`。
- Git 已保存 github.com 凭据（`git credential fill` 可用），全局身份 `small_yellow <2177638391@qq.com>`。
- 本机 JDK：`D:\java\jdk-21.0.10`（java / javac / jar 可用）；系统 PATH 无 mvn，但 IntelliJ IDEA 2026.1 自带 Maven 3.9.11：`D:\IntelliJ IDEA 2026.1\plugins\maven\lib\maven3\bin\mvn.cmd`。
- Maven Central、archive.apache.org 经代理可达（HTTP 200）。
- 可用工具：git 2.54、node、python（DSH 自带运行时，含 python-docx）、ffmpeg、pandoc、Microsoft Word（COM 可用）。

## 4. 阶段1 设计决策与优化点（已实现并通过测试核对）

- **规则内聚**：借阅天数、每日费率、可借分类判断全部收口到 `Book` 的私有方法；对外只暴露接口行为。
- **状态一致性**：`Book.borrow()` 成功后调用 `user.borrowItem()` 增加已借数；`Book.returnItem()` 通过内部保存的借阅者引用调用 `user.returnItem()` 减少已借数，避免调用方漏调导致数量失真。
- **封装**：`Date` 入参/出参均做防御性拷贝；`getManagedBooks()` 返回只读视图；`Librarian` 目录按 ID 去重。
- **金额精度**：罚款用 `BigDecimal` 计算并 `setScale(2, HALF_UP)`，避免浮点误差。
- **可测试性**：`Librarian.processFine(user, item)` 委托给带 `Date currentDate` 的重载，便于确定性测试。
- **校验**：必填文本字段（物品 ID、标题、用户 ID、姓名、学号/教师编号/工号）非空白；页数不得为负；不满足时抛 `IllegalArgumentException` 并给出中文字段说明。
- **展示**：`Book.getDetails()` 输出完整馆藏信息（含借阅状态、借阅者、借出日期、应还日期）；`BookCategory` 带中文显示名。
- **实现核对（2026-12-19）**：`mvn test` 共 56 个用例全部通过（BorrowRuleTest 15、LibrarianTest 11、LibraryItemTest 11、OverdueFineTest 10、UserTest 9）；`mvn clean package` 成功，`java -jar target\library-0.1.0-stage1.jar` 以 UTF-8 正常输出，固定日期演示罚款为 3.00 / 40.00 / 20.00 / 8.00 元，归还后同步计数与罚款归零均符合预期。
- **测试注意**：Maven 走本地代理已成功下载 JUnit 5.11.4 等依赖；在 PowerShell 中 `mvn`/`git push` 的进度与警告走 stderr，建议重定向到日志或设 `$ErrorActionPreference='Continue'` 后检查 `$LASTEXITCODE`。

## 5. 阶段2 架构、存储与实现发现（2026-12-19）

### 5.1 用户决策与架构

- 用户对分层问题明确回复：**“那就用轻量三层”**。据此采用 `ui → service → repository`，`model` 贯穿；不引入 Spring/MyBatis/数据库，不提前堆叠接口或框架。
- 依赖：Gson `2.11.0`（运行期）+ `maven-shade-plugin:3.6.0`（package 阶段打单一可执行 JAR，`mainClass=ui.Stage2Demo`，排除 `META-INF/*.SF/*.DSA/*.RSA`，`createDependencyReducedPom=false`）；JUnit `5.11.4` 仍仅 test 范围。
- 本机可用 Maven：`C:\Users\Oct-2\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd`（另有 IntelliJ 自带 3.9.11）；`java` 用 `D:\java\jdk-21.0.10\bin\java.exe`，`JAVA_HOME=D:\java\jdk-21.0.10`。系统 PATH 无 `mvn`，误猜的 `C:\Users\Administrator\.m2\apache-maven-3.9.9\...` 不存在。
- `Librarian.managedBooks` 保留为阶段 1 指导书兼容目录；系统馆藏统一由 `LibraryService` + `LibraryRepository` 管理，不随管理员对象持久化。

### 5.2 JSON 持久化决策

- `schemaVersion=1`；根字段 `schemaVersion/savedAt/books/users`；UTF-8、Gson pretty printing + disableHtmlEscaping（中文不转义）；`data/` 已加入 `.gitignore`。
- 图书：`id/title/author/isbn/category/pageCount/available`，借出时加 `borrowerId/borrowDate/dueDate`；在馆省略借阅字段；`available` 在 `borrowerId` 非空时由 `restoreBorrowState` 重算为 `false`，否则保留文件值。
- 用户：`type/id/name` + `studentId|teacherId|employeeId`；未知类型拒绝；`category` 允许 `null`（阶段1默认规则），未知非空分类拒绝。
- 日期用 `DateTimeFormatter.ISO_OFFSET_DATE_TIME` + `ZoneId.systemDefault()`，本机输出 `+08:00`；非法格式报错。
- `borrowedCount` 不落盘，由 service 加载时重建；`Book.borrower` 运行期引用同样不直接序列化，加载时绑定。
- DTO 为 `LibraryJsonCodec` 私有静态类，字段使用 String/int/boolean 简单类型；`books`/`users` 缺失按空列表读取；`schemaVersion` 不匹配、非法 JSON、缺失必填字段、负数页数等抛 `IllegalArgumentException`。
- 用户计数重建必须由 service 显式 `resetBorrowedCount()`，不能依赖 codec 恰好不写计数；已新增 `StubRepository` 直接返回带陈旧计数的 `LibraryData` 验证。

### 5.3 文件可靠性决策

- `JsonFileLibraryRepository`：`load/save` 均 `synchronized`；保存 = encode → 同目录 `Files.createTempFile("library-", ".tmp")` → 写 UTF-8 → 主文件存在则 `Files.copy(main → .bak, REPLACE_EXISTING)` → `Files.move(tmp → main, ATOMIC_MOVE, REPLACE_EXISTING)`，`AtomicMoveNotSupportedException` 回退普通 `REPLACE_EXISTING` → `finally deleteIfExists(tmp)`。
- 加载：主文件不存在且无备份 → `LibraryData.empty()`；主文件缺失/损坏且备份有效 → `decode(backup)` 后 `writeAtomically(json, false)` 修复主文件（不覆盖备份）；主文件损坏且无备份/备份也损坏 → `IllegalStateException`，主文件原始错误用 `addSuppressed` 保留。
- 保存 I/O 错误包装为 `IllegalStateException("保存馆藏数据文件失败：…")`。
- 阶段2只有单份 `.bak`；业务级并发锁未加（阶段5）；shade 构建出现 Gson/error_prone 依赖的重复资源/类 WARNING，但 `BUILD SUCCESS` 且 JAR 运行正常。

### 5.4 服务一致性决策

- `LibraryService` 构造 `Objects.requireNonNull(repository,"仓储不能为空")`；内部 `ArrayList<Book>`/`ArrayList<User>` 线性查找（阶段3换 Map）。
- 加载顺序：先用户（拒绝 null、重复 ID、重置计数）→ 再图书（拒绝 null、重复 ID；借出者不存在抛错；`restoreBorrowState`；`borrower.borrowItem()` 失败即超上限抛错）。
- 公开 API：`getBooks/getUsers` 只读视图、`isEmpty`、`findBookById/findUserById` Optional、`addBook/addUser/removeBook/removeUser/borrowBook/returnBook/calculateFine`；业务失败返回 false，非法新增参数抛 `IllegalArgumentException`。
- 规则仍归 model：service 只做参数/存在性检查并调用 `book.borrow/returnItem`；`Book` 内部同步 `User.borrowedCount`，service 不重复调整。
- 每个成功变更立即 `repository.save(new LibraryData(books, users))`；`persistOrRollback` 捕获 `RuntimeException` 执行逆操作回滚并重抛。回滚：add→remove；remove→原索引 add；borrow→`book.returnItem(borrowDate)`；return→`book.restoreBorrowState(保存的 borrowerId/dates/borrower)` + `borrower.borrowItem()`。
- `SampleData.initializeIfEmpty` 仅在空馆藏写入 3 用户/4 图书，不覆盖已有数据。

### 5.5 验证结果（2026-12-19）

- `mvn -B clean test`：`Tests run: 87, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`（模型 61：LibraryItem 11、User 9、BorrowRule 15、OverdueFine 10、Librarian 11、BorrowStateRestore 5；仓储 14：JsonFile 8、Codec 6；服务 12）。
- `mvn -B clean verify`：同上全绿；`target/library-0.2.0-stage2.jar` 358343 字节、`original-...jar` 43094 字节。
- 新目录 `_work/stage2-fresh-data` 运行 JAR：`FRESH_EXIT=0`，首次写入种子，借阅/重启恢复/罚款 3.00 与 40.00/归还/再次重启计数归零全部符合预期。
- 已有 `data/` 运行 JAR 两次（`stage2-demo-2.log`、`stage2-demo-3.log`）：均 exit 0，输出“检测到已有数据：已从数据文件恢复馆藏。”，演示结束归还在馆；未重复追加种子。运行后 `data/library.json` 1289 字节、`.bak` 1413 字节（随 savedAt 略变）。
- 说明：演示程序只演示阶段2读写流程，不是完整交互菜单；README 已如实说明。
