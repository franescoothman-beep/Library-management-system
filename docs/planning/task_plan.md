# 任务计划（工作记忆）

## 总体目标

完成《简易图书馆管理系统》面向对象课程设计：按指导书六个实训阶段逐步迭代，每一阶段都做到可编译、可运行、可测试，并**分阶段提交、推送 GitHub、打里程碑标签**；最终按评分表提交：

1. 完整系统源代码（Git 仓库链接 / ZIP）
2. 课程设计报告（WORD，结构完整、图文并茂）
3. 系统演示视频（5–8 分钟，MP4）

## 当前阶段

**实训 4：异常处理与系统健壮性** —— ✅ 已完成（2026-12-26，版本 `0.4.0-stage4`，里程碑 `stage4-exceptions`，148 个测试通过）；下一步等待用户提供《实训5.doc》后开展多线程与并发处理。

> 阶段 4 任务书要求建立自定义异常体系并保证系统健壮性。最终架构保持轻量三层：`app/ui → service.LibraryService → manager.BookManager/UserManager → model`，并新增 `exception` 包（5 个受检异常）。数据层由固定数组升级为 `List` 主数据源 + `Map` 编号索引 + 自定义 `GenericContainer<T>`；`TreeSet` 作为可选排序去重演示接入管理员菜单。没有提前实现续借、借阅历史、持久化、日志框架或并发。

## 阶段清单

- [x] 阶段 0：任务分析、六阶段计划、仓库与工程初始化
- [x] 阶段 1：项目基础框架搭建（`model` 层：LibraryItem / Book / User 体系 / 接口 / 枚举 / 规则 / 测试 / 演示 / 文档；56 个测试）
- [x] 阶段 2：数据存储实现（数组与字符串：`BookManager`、`UserManager`、`LibraryService`、`Menu`、`LibrarySystem`；轻量三层；134 个测试通过）
- [x] 阶段 3：集合优化与泛型应用（`List`/`Map`/`TreeSet`、`GenericContainer<T>`、Stream 查询统计；143 个测试通过）
- [x] 阶段 4：异常处理与系统健壮性（5 个自定义受检异常、数据层/业务层异常契约、表现层中文提示；148 个测试通过）
- [ ] 阶段 5：多线程与并发处理（按后续《实训5》指导书执行）
- [ ] 阶段 6：系统整合、界面优化与项目报告撰写（按后续《实训6》指导书执行；Word 报告、5–8 分钟 MP4、`v1.0.0`）

## 已完成阶段摘要

### 阶段 1（`stage1-framework`）

- [x] 实现 `LibraryItem`、`BookCategory`、`IBorrowable`、`IReturnable`、`Book`、`User`、`Student`、`Teacher`、`Librarian`
- [x] 实现借期、借阅上限、逾期与 `BigDecimal` 罚款规则；`Book` 借还时同步 `User.borrowedCount`
- [x] 56 个模型测试通过；`Stage1Demo` 演示正常；README、阶段 1 设计说明、标签已交付

### 阶段 2（`stage2-storage`，数组与字符串 + 轻量三层）

- [x] 按《实训2.doc》实现 `BookManager`（`Book[100]`）、`UserManager`（`User[50]`）、`Menu`、`LibrarySystem`
- [x] 实现增删查改、字符串搜索/格式化、统计、借还、角色菜单、取消/空值/EOF 处理
- [x] 新增 `service.LibraryService` 作为业务层；`Menu`/`LibrarySystem` 不依赖 `manager` 包
- [x] 134 个测试全部通过；四组 JAR 演示 exit 0、stderr 为空；文档、提交、`main` 与标签已推送并核验

## 实训 3 子任务（按《实训3.doc》完成，2026-12-20）

- [x] 3-1 提取《实训3.doc》正文与表格，确认要求：`List`/`Map`/`Set`、泛型、集合优化；续借/借阅历史等未被要求，不提前实现
- [x] 3-2 新增 `util.GenericContainer<T>`：`add`/`remove`/`size`/`getName`/`getElements` 快照；名称 null 抛 NPE，元素 null 拒绝，允许重复，`remove` 删首个 equals 匹配
- [x] 3-3 重写 `manager.BookManager`：`List<Book> bookList` 主数据源、`HashMap<String, Book> bookIdIndex` 索引、`GenericContainer<Book> bookContainer`；三结构同步；9 本示例图书；Stream 可借/已借/按用户查询与应还日期升序；删除保护；统计输出容器数量
- [x] 3-4 重写 `manager.UserManager`：`List<User> userList`、`HashMap<String, User> userIdIndex`、`GenericContainer<User> userContainer`；6 个示例用户；Stream 姓名模糊搜索（trim+小写+contains）与类型筛选；改名校验；删除保护；`TreeSet` 按姓名排序去重演示且不改原列表
- [x] 3-5 迁移 `service.LibraryService`：字段仍只有两个管理类；查询返回 `List`；新增 `demonstrateUserTreeSet()`；原有登录、借阅资格、仅本人归还、删除当前操作人保护、统计组合保持
- [x] 3-6 迁移 `ui.Menu`、`app.LibrarySystem`：菜单改用 `List`；管理员用户管理新增 `5. TreeSet 姓名排序演示`；重复提示去除容量上限；统计改显示泛型容器数量；标题改为实训 3
- [x] 3-7 模型兼容：`Book`、`User`、`Student`、`Teacher` 行为不变；`Librarian` 注释更新；阶段 1 模型 56 个测试原样通过
- [x] 3-8 测试适配与扩充：`BookManagerTest` 14、`UserManagerTest` 15、`MenuTest` 33、`LibraryServiceTest` 14、`LayeringTest` 4、`LibrarySystemTest` 2、`GenericContainerTest` 5、model 56，共 **143 个**全部通过
- [x] 3-9 构建与演示：`mvn -B clean package` 成功，`target/library-0.3.0-stage3.jar` 42,087 字节；浏览、学生借还、管理员维护（含 TreeSet 演示）、非法输入四组 JAR 演示 exit 0、stderr 为空
- [x] 3-10 文档：重写 README，新增 `docs/阶段3设计说明.md`，更新 `docs/项目开发计划.md`（v1.4）、`findings.md`、`progress.md` 与本文件
- [x] 3-11 Git 交付：审查改动后代码与测试提交 `9896c7b`、文档单独提交；推送 `main`、创建并推送附注标签 `stage3-collections`、用 `git ls-remote` 核验远端一致

## 实训 4 子任务（按《实训4.doc》完成，2026-12-26）

- [x] 4-1 完整提取《实训4.doc》正文、表格与示例代码，核对 4 个具体异常类名/构造器、数据层 throws 契约、Menu 全调用点捕获与不打印堆栈、`assert` 为可选
- [x] 4-2 新增 `exception` 包：`LibraryException(String message)` 受检根类；`BookNotFoundException(String bookId)` 消息“未找到图书，图书ID：…”，`UserNotFoundException(String userId)` 消息“未找到用户，用户ID：…”，`BookNotAvailableException(String bookId)` 消息“图书不可借阅，图书ID：…”，`BorrowLimitExceededException(String userId, int limit)` 消息“用户 … 已达到借阅上限 … 本”
- [x] 4-3 重写 `manager.BookManager` 异常契约：`addBook` 空/重复抛 `LibraryException`；`findBookById` 未找到（含 null）抛 `BookNotFoundException`；`deleteBook` 未找到抛异常、已借出返回 `false`；`borrowBook` 未找到/不可借或管理员/达上限分别抛对应异常，用户 null 返回 `false`；`returnBook` 未找到抛异常、未借出返回 `false`；异常路径不修改 List/Map/GenericContainer
- [x] 4-4 重写 `manager.UserManager` 异常契约：`addUser` 空/重复抛 `LibraryException`；`findUserById`/`deleteUser`/`updateUser` 未找到抛 `UserNotFoundException`；删除仍有借阅返回 `false`；空白姓名返回 `false` 且不改名
- [x] 4-5 迁移 `service.LibraryService`、`ui.Menu`、`app.LibrarySystem`：业务层声明并传递异常，`login` 捕获 `UserNotFoundException` 返回 `null`；Menu 在借阅/归还/添加/删除/登录等入口捕获并显示中文提示（常见异常友好短句，通用异常拼接 message），不打印堆栈；删除旧不可达 else；标题更新“实训4”
- [x] 4-6 测试适配与扩充：`ExceptionContractTest` 新增 4 个；`BookManagerTest` 14→15（新增异常路径/状态不变测试）；`UserManagerTest` 15、`LibraryServiceTest` 14、`MenuTest` 33、`LibrarySystemTest` 2 改造异常断言；model 56、Layering 4、GenericContainer 5 回归；共 **148 个**通过
- [x] 4-7 构建与演示：`mvn -B clean verify` BUILD SUCCESS，`target/library-0.4.0-stage4.jar` 46,685 字节；学生异常、管理员异常、输入错误三组 JAR 演示 exit 0、stderr 为空、无异常栈；证据在 `_work/demos/`
- [x] 4-8 文档：重写 README，新增 `docs/阶段4设计说明.md`，更新 `docs/项目开发计划.md`（v1.5）、`findings.md`、`progress.md` 与本文件
- [x] 4-9 Git 交付：审查改动，代码/测试提交 `c324a42`，文档单独提交；推送 `main`，创建并推送附注标签 `stage4-exceptions`，用 `git ls-remote` 核验远端 `main` 与标签解引用后的提交一致

## 关键决策

- 仓库位于 `Library-management-system/`；`main` 始终可运行，每阶段完成后推送并打标签。
- 包名严格使用指导书要求的顶层包 `model`；阶段 2 新增 `manager`、`service`、`ui`、`app`；阶段 3 新增 `util`。
- 教师最大借阅量指导书未给出，取 **10**（高于学生的 5）；期刊借期按角色默认（教师 60 天、学生 30 天）；未指定分类按角色默认，罚款 0.5 元/天。
- 罚款金额用 `BigDecimal` 计算并保留两位小数（`HALF_UP`）；`Date` 对外防御性拷贝；借阅/归还由 `Book` 同步维护 `User.borrowedCount`。
- `Librarian` 保留阶段 1 的内存目录 `managedBooks` 以兼容原指导书与回归测试；系统馆藏由 `BookManager` 统一管理。
- **阶段 2 严格按《实训2.doc》**：使用固定容量数组（图书 100、用户 50）与字符串处理，数据只存在内存；轻量三层为 `app/ui → service → manager → model`。
- **阶段 3 严格按《实训3.doc》**：`BookManager`/`UserManager` 以 `List` 为主数据源、`Map` 为编号索引、`GenericContainer<T>` 为可选泛型容器；不再有固定容量与数组计数；保留轻量三层，不引入 Spring/Repository/数据库。
- 集合字段全部 `private final`；`List`/`Map`/`GenericContainer` 保存同一批对象引用，增删同步维护；查询返回新 `List`，不暴露内部集合。
- `TreeSet` 只用于演示排序去重：`Comparator.comparing(User::getName)`，同名会被视为重复；不替换主列表、不改变原顺序。
- **阶段 4 严格按《实训4.doc》**：5 个自定义受检异常，根类 `LibraryException extends Exception`；数据层/业务层用 `throws` 声明；表现层集中捕获并给出中文提示，不打印栈；不引入日志框架/错误码枚举/全局处理器。
- 异常用于“需要原因的失败”：找不到实体、空对象/重复编号、借阅规则拒绝；状态型失败（删除受保护对象、非本人归还、管理员借阅等）保留 `boolean` 约定以兼容阶段 1–3。
- `login` 是唯一把 `UserNotFoundException` 转为 `null` 的业务方法，保持“登录失败：未找到该用户！”的既有交互；其他操作异常均向上传递到 Menu 提示。
- `assert` 可选未启用：JVM 默认关闭断言，不能作为可靠运行期校验；统一用显式参数检查与异常。
- 阶段 4 不提前加锁/持久化/续借/借阅历史/日志框架，留待后续指导书。

## 遇到的错误与纠正

| 错误 / 偏差 | 处理 |
|---|---|
| **阶段 2 初次实现误读任务书**：按“轻量三层 + JSON 持久化”完成并推送（87 测试），与《实训2.doc》要求的数组、字符串、四个类不符 | 用户上传《实训2.doc》并要求按阶段执行后，完整提取正文与示例；删除旧 `repository`/`service`/`Stage2Demo` 及旧测试、Gson/shade、`data/`，按指导书重写管理类、菜单与测试；重写文档，更正 `stage2-storage` 标签 |
| 数组版完成后，用户确认需要恢复轻量三层 | 不恢复 JSON/Repository；保留管理类数组，新增 `LibraryService` 业务层，表现层只依赖业务层；补业务层与分层反射测试，更新文档与标签 |
| `LayeringTest` 编译错误：`未报告的异常 java.lang.NoSuchMethodException` | 测试方法 `throws` 补上 `NoSuchMethodException`，重跑通过 |
| Windows PowerShell 5.1 启动演示脚本报 `ArgumentList`/`StandardInputEncoding` 不存在 | 改用 `$psi.Arguments` 与标准输入流写字节；Java 默认 GBK 输出导致乱码后，追加 `-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8` 重跑，输出正常 |
| 阶段 3 首轮 `mvn -B test`：142 个测试中 2 个断言失败 | ① `LibrarySystemTest` 旧标题期望“实训2”，实际已改“实训3”，更新断言；② `BookManagerTest.deleteBookSyncsStructuresAndProtectsBorrowedBooks` 期望可借 8 本，实际删除 B001 且 B006 已借出后为 7 本，更新断言；重跑 143 个全部通过 |
| 阶段 3 菜单新增 TreeSet 入口后需同步验证 | 新增 `MenuTest.adminTreeSetDemoFromUserManagement`（输入 `1,L001,2,5,0,0,0`），断言标题、去重人数 6、原用户数不变；`MenuTest` 33 个通过 |
| `git diff --check` 报告设计说明行尾空格 | 去除 Markdown 硬换行尾随空格后重新检查通过 |
| `Format-Hex -Count` 参数不存在（Windows PowerShell 5.1） | 改用 `[System.IO.File]::ReadAllBytes` 读取文件头 |
| 阶段 1 的 Word COM 转换/中文路径处理问题 | 使用 python-docx 解析已转换 docx；阶段 2/3 用 Word COM 提取 `.doc` 文本到 `_work/` |
| 系统 PATH 无 `mvn` | 使用 `C:\Users\Oct-2\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd`；日志写入 `_work/` 并检查退出码 |
| 阶段 2 推送时本地代理无监听导致超时 | 重新启动 Clash Verge 恢复 `127.0.0.1:7897` 代理后推送并核验成功 |
| 阶段 4 指导书示例仍含旧数组版容量/计数残留（如 `MAX_USERSuserCount`） | 以阶段 3 的集合实现为准，不照抄示例错误；按任务书要求实现异常类与契约，保留集合/泛型设计 |
| 阶段 4 测试改造涉及受检异常 | 为受影响测试方法补 `throws Exception`，编译通过；`LayeringTest` 无需改动已撤销其 throws 变更 |
| PowerShell 中 `rg` 命令不存在 | 改用内置 `grep` 工具或 PowerShell `Select-String`，不影响代码与测试 |

## 后续阶段待办（滚动更新）

- 每个阶段开始前：先完整提取对应指导书并逐条列出验收点，再更新本计划、`findings.md` 与 `progress.md`，不要凭阶段名称推测内容。
- 阶段 5：等待《实训5.doc》，按指导书开展多线程与并发处理；本阶段 **148 个测试**作为回归基线。
- 阶段 6：整合、界面优化、Word 报告、5–8 分钟 MP4、`v1.0.0` 与 ZIP 发布。
