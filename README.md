# 简易图书馆管理系统（Library Management System）

Java 课程实训项目，按实验指导书分阶段迭代。目前已完成 **阶段 1（面向对象基础与领域模型）**、**阶段 2（实训 2：数据存储实现）**、**阶段 3（实训 3：集合优化与泛型应用）**、**阶段 4（实训 4：异常处理与系统健壮性）** 和 **阶段 5（实训 5：多线程与并发处理）**，当前版本为 `0.5.0-stage5`。

阶段 5 按《实训5.doc》新增独立的多线程对比演示：`BorrowThread` 故意把“检查可借”和“修改状态”分开，3 个线程可同时宣布借阅成功；`SafeBorrowThread` 以共享 `Book` 实例为锁，在 `synchronized (book)` 内完成“检查 + 修改”，保证同一本图书只有一个线程借阅成功。`ThreadSafetyComparison` 作为独立入口依次运行两组测试并输出问题说明、解决方案与对比结论。原有轻量三层架构、异常体系、集合与业务规则保持不变：

```text
app.LibrarySystem / ui.Menu  →  service.LibraryService  →  manager.BookManager / UserManager  →  model
                                      ↓
                              exception（自定义受检异常）
```

本阶段仍不引入 Spring、MyBatis、数据库或运行期第三方依赖，数据保存在内存中。

## 当前进度

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| 1 | 面向对象基础：图书、用户、借阅规则、罚款计算 | ✅ 已完成（`stage1-framework`） |
| 2 | 数据存储实现：固定容量数组、字符串处理、控制台菜单、轻量三层 | ✅ 已完成（`stage2-storage`） |
| 3 | 集合优化与泛型应用：`List`/`Map`/`TreeSet`、`GenericContainer<T>`、泛型化查询与统计 | ✅ 已完成（`stage3-collections`） |
| 4 | 异常处理与系统健壮性：自定义异常、统一契约、友好提示、异常路径测试 | ✅ 已完成（`stage4-exceptions`） |
| 5 | 多线程与并发：`BorrowThread`、`SafeBorrowThread`、`synchronized(book)` 对比演示 | ✅ 已完成（`stage5-concurrency`） |
| 6 | 综合实训与系统整合 | ⏳ 计划中 |

## 阶段 5 功能概览

- **线程不安全的 `thread.BorrowThread`**：继承 `Thread`，构造方法为 `BorrowThread(String name, Book book, User user)`；`run()` 先随机休眠 0–100 ms，输出开始借阅提示，检查 `book.isAvailable()`，再休眠 400 ms 模拟业务处理，最后修改图书状态与用户借阅数量并输出成功/失败。检查与修改分离，且成功后不重新检查图书状态，因此多个线程可能同时判定“可借”并各自输出“借阅成功”。
- **线程安全的 `thread.SafeBorrowThread`**：构造参数与 `BorrowThread` 完全一致；`run()` 在 `synchronized (book)` 内检查 `book.isAvailable()` 并调用完整的 `book.borrow(user, new Date())`，锁覆盖“状态检查 + 状态修改”。3 个线程同时借同一本书时恰好 1 个成功，其余输出失败。
- **独立对比入口 `thread.ThreadSafetyComparison`**：`main` 依次运行“测试1: 存在线程安全问题的借阅”和“测试2: 使用synchronized的线程安全借阅”。每组创建 3 个线程同时借同一本新书；先 `join` 等待第一组全部结束，再间隔 1000 ms 启动第二组；输出成功人数、图书是否在馆、各用户已借数量、问题说明、解决方案说明和对比结论。
- **演示路径说明**：不安全实现为教学演示，故意不调用带完整校验的 `Book.borrow`，只写入 `available`、`borrowerId` 与用户借阅数量，以便稳定复现“多人同时成功”；它不是业务系统使用的借阅路径。安全实现则调用 `Book.borrow` 完成借阅人、日期、应还日期与数量的完整写入。
- **不改变原有系统调用链**：阶段 5 新增 `thread` 包为独立演示入口，`app.LibrarySystem → ui.Menu → service.LibraryService → manager.* → model` 的主流程与阶段 4 保持一致；入口欢迎标题更新为“简易图书馆管理系统实训5”。
- **自动化验证**：JUnit 5 共 **155 个测试**全部通过（阶段 4 基线 148 个，阶段 5 净增 7 个）；`mvn -B clean verify` 成功生成 `target/library-0.5.0-stage5.jar`（53,449 字节）；独立并发对比入口连续运行 3 次，均为“不安全成功 3 人、安全成功 1 人”，退出码 0、stderr 为空。

## 快速开始

环境要求：JDK 17 及以上（本项目用 JDK 21 构建，编译 `release=17`）、Maven 3.9 及以上。

```powershell
# 在项目根目录执行
mvn -B clean package

# 运行控制台系统（Windows 终端如出现编码问题，可附加 UTF-8 参数）
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar target/library-0.5.0-stage5.jar

# 运行阶段 5 独立并发对比入口（不作为 JAR 主入口，使用 -cp 指定类）
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -cp target/library-0.5.0-stage5.jar thread.ThreadSafetyComparison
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

> 本阶段仍按指导书只按用户编号登录，不校验密码；数据不持久化。

### 菜单导览

- **未登录**：`1` 登录、`2` 浏览全部图书、`0` 退出系统。
- **学生 / 教师**：`2` 借阅图书、`3` 归还图书、`4` 我的借阅、`0` 登出。
- **管理员**：`1` 图书管理、`2` 用户管理、`3` 系统统计、`0` 登出。
  - 图书管理：`1` 添加图书、`2` 删除图书、`0` 返回上级。
  - 用户管理：`1` 添加用户、`2` 删除用户、`3` 显示所有用户、`4` 用户统计、`5` TreeSet 姓名排序演示、`0` 返回上级。
- 借阅、归还、添加、删除等流程输入 `0` 可取消；输入非数字会提示重试，`EOF` 会安全退出。
- 找不到图书/用户、重复编号、图书不可借、达到借阅上限等错误会显示中文失败原因；已借出图书、有未还图书的用户、当前登录账户的删除保护仍然有效。

## 项目结构

```text
Library-management-system/
├── pom.xml
├── README.md
├── docs/
│   ├── 阶段1设计说明.md
│   ├── 阶段2设计说明.md
│   ├── 阶段3设计说明.md
│   ├── 阶段4设计说明.md
│   ├── 阶段5设计说明.md
│   ├── 项目开发计划.md
│   └── planning/
│       ├── task_plan.md
│       ├── findings.md
│       └── progress.md
├── src/
│   ├── main/java/
│   │   ├── app/
│   │   │   ├── LibrarySystem.java        # 主程序入口（可执行 JAR 入口）
│   │   │   └── Stage1Demo.java           # 阶段 1 模型演示
│   │   ├── ui/Menu.java                  # 表现层：菜单、输入输出、异常提示
│   │   ├── service/LibraryService.java   # 业务层：跨实体用例协调与异常预检
│   │   ├── manager/
│   │   │   ├── BookManager.java          # 数据层：List + Map + GenericContainer<Book>
│   │   │   └── UserManager.java          # 数据层：List + Map + GenericContainer<User> + TreeSet 演示
│   │   ├── exception/
│   │   │   ├── LibraryException.java             # 受检异常根类
│   │   │   ├── BookNotFoundException.java        # 图书不存在
│   │   │   ├── UserNotFoundException.java        # 用户不存在
│   │   │   ├── BookNotAvailableException.java    # 图书不可借/已借出
│   │   │   └── BorrowLimitExceededException.java # 达到借阅上限
│   │   ├── thread/
│   │   │   ├── BorrowThread.java              # 线程不安全借阅演示
│   │   │   ├── SafeBorrowThread.java          # synchronized(book) 线程安全借阅
│   │   │   └── ThreadSafetyComparison.java    # 独立对比入口（main）
│   │   ├── util/GenericContainer.java    # 自定义泛型容器
│   │   └── model/
│   │       ├── LibraryItem.java          # 抽象馆藏物品
│   │       ├── Book.java                 # 图书实体与借阅/罚款规则
│   │       ├── BookCategory.java         # 图书分类枚举
│   │       ├── IBorrowable.java          # 可借阅接口
│   │       ├── IReturnable.java          # 可归还接口
│   │       ├── User.java                 # 用户抽象类
│   │       ├── Student.java              # 学生
│   │       ├── Teacher.java              # 教师
│   │       └── Librarian.java            # 图书管理员
│   └── test/java/
│       ├── app/LibrarySystemTest.java            # 2 个
│       ├── architecture/LayeringTest.java        # 4 个
│       ├── exception/ExceptionContractTest.java  # 4 个
│       ├── manager/BookManagerTest.java          # 15 个
│       ├── manager/UserManagerTest.java          # 15 个
│       ├── model/                                # 5 个测试类，共 56 个
│       ├── service/LibraryServiceTest.java       # 14 个
│       ├── thread/ThreadSafetyTest.java          # 7 个
│       ├── ui/MenuTest.java                      # 33 个
│       └── util/GenericContainerTest.java        # 5 个
└── target/                                       # Maven 构建产物（不提交）
```

## 轻量三层架构

```mermaid
flowchart LR
    APP["app.LibrarySystem<br/>组合根"] --> UI["ui.Menu<br/>表现层：捕获异常并提示"]
    APP --> SVC["service.LibraryService<br/>业务层：协调与预检"]
    UI --> SVC
    SVC --> BM["manager.BookManager<br/>List · Map · GenericContainer&lt;Book&gt;"]
    SVC --> UM["manager.UserManager<br/>List · Map · GenericContainer&lt;User&gt;"]
    BM --> GC["util.GenericContainer&lt;T&gt;"]
    UM --> GC
    BM --> MODEL["model.*<br/>实体与领域规则"]
    UM --> MODEL
    BM --> EX["exception.*<br/>自定义受检异常"]
    UM --> EX
    SVC --> EX
    TH["thread.ThreadSafetyComparison<br/>独立并发演示入口"] -.-> MODEL
    TH -.-> THREADS["thread.BorrowThread / SafeBorrowThread"]
```

| 层 | 类 | 职责 |
| --- | --- | --- |
| 表现层 | `ui.Menu`、`app.LibrarySystem` | 显示菜单、读取输入、调用业务层、输出结果；捕获 `LibraryException` 转为中文提示；不直接访问管理器内部集合，也不直接调用 `BookManager`/`UserManager` |
| 业务层 | `service.LibraryService` | 登录编号规范化、借阅人资格判断、借还协调、删除当前账户/有借阅用户的保护、查询与统计汇总、TreeSet 演示委托；只通过管理类公有方法访问数据，预检失败抛出业务异常 |
| 数据层 | `manager.BookManager`、`manager.UserManager` | 持有 `List`、`Map` 索引与泛型容器，负责增删查改、借还状态更新、Stream 搜索筛选、排序、格式化与统计；找不到实体或规则不允许时抛出明确异常 |
| 异常体系 | `exception.*` | 根类 `LibraryException` 统一受检异常语义；具体异常携带图书编号、用户编号或借阅上限，供业务层和表现层精确提示 |
| 并发演示 | `thread.BorrowThread`、`thread.SafeBorrowThread`、`thread.ThreadSafetyComparison` | 独立于主菜单运行：演示同一本图书被 3 个线程并发借阅时的竞态与 `synchronized(book)` 解决方案；直接使用 `model.Book`、`model.User`，不修改 `manager`/`service`/`ui` 的调用链 |
| 通用工具 | `util.GenericContainer<T>` | 泛型容器，封装有序可重复元素的添加、删除、计数、命名与快照读取，演示泛型复用与类型安全 |
| 模型层 | `model.*` | 借期、借阅上限、是否可借、逾期天数与罚款计算等领域规则；`User.setName` 提供改名入口 |

**为什么这样分层**：延续用户确认的轻量三层，不引入 Spring/Repository/数据库；《实训4.doc》要求建立自定义异常、在各调用点处理并给出友好提示，因此把“错误识别”放在数据层与业务层，把“错误呈现”统一放在表现层，模型层只保留领域规则。`LibrarySystem` 作为组合根在构造器内创建两个管理类，再注入业务层与菜单。阶段 5 的并发对比是独立教学入口，放在 `thread` 包中直接组合 `Book` 与 `User`，避免把演示用的不安全写操作混入主业务调用链。

详细设计见 [阶段 5 设计说明](docs/阶段5设计说明.md)，此前阶段见 [阶段 4 设计说明](docs/阶段4设计说明.md)。

## 阶段 5 验证结果

验证环境：Windows、OpenJDK 21（编译 `release=17`）、Maven 3.9。

```text
mvn -B clean verify
Tests run: 155, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
target/library-0.5.0-stage5.jar  （53,449 字节，约 53 KB，纯 JDK）
```

独立并发对比入口连续运行 3 次（每次启动全新 JVM，使用同一 JAR 的 `thread.ThreadSafetyComparison` 主类），结果一致：

| 运行 | 不安全测试成功人数 | 安全测试成功人数 | 退出码 | stderr |
| --- | --- | --- | --- | --- |
| 第 1 次 | 3 | 1 | 0 | 空 |
| 第 2 次 | 3 | 1 | 0 | 空 |
| 第 3 次 | 3 | 1 | 0 | 空 |

每次输出都包含：3 个“不安全线程”开始借阅后全部输出成功；3 个“安全线程”开始借阅后仅 1 个输出成功、2 个输出失败；随后分别给出问题说明、解决方案说明与最终对比结论。运行命令与日志位置见 [阶段 5 设计说明](docs/阶段5设计说明.md)。

测试分布：

| 测试类 | 数量 | 覆盖重点 |
| --- | --- | --- |
| `model` 包（5 个测试类） | 56 | 阶段 1 领域规则回归 |
| `manager.BookManagerTest` | 15 | 三结构同步、增删查、查询过滤排序、借还、统计、异常契约 |
| `manager.UserManagerTest` | 15 | 三结构同步、CRUD、姓名搜索、类型筛选、删除保护、TreeSet 排序去重、异常契约 |
| `exception.ExceptionContractTest` | 4 | 异常继承关系、受检属性、消息包含编号/上限、基类捕获子类 |
| `ui.MenuTest` | 33 | 菜单/角色流程、登录、借还、取消与空值、管理员增删、统计、TreeSet、无效输入重试、异常提示 |
| `app.LibrarySystemTest` | 2 | 入口初始化、实训5 标题与菜单衔接 |
| `service.LibraryServiceTest` | 14 | 默认/注入构造、登录规范化、借阅资格与上限、仅本人归还、删除保护、查询副本、统计、TreeSet 委托、异常契约 |
| `thread.ThreadSafetyTest` | 7 | 线程类继承与构造签名、独立 `main`、不安全竞态复现（成功人数≥2）、安全借阅恰好 1 人成功且借阅记录完整、已借出图书时两类线程均失败且不修改状态、空参数拒绝、对比入口输出两组结果与结论 |
| `architecture.LayeringTest` | 4 | 表现层不依赖 `manager`；业务层只依赖两个管理类；管理类使用 `List`/`Map`/`GenericContainer` 且无数组字段；关键方法存在 |
| `util.GenericContainerTest` | 5 | 泛型实例化、增删、重复元素、空值拒绝、快照隔离、不同元素类型 |
| **合计** | **155** | 阶段 4 基线 148；阶段 5 净增 7 |

> 说明：并发测试启动真实线程并 `join` 等待结束，使用捕获的标准输出验证成功/失败信息；演示输出由独立进程捕获。未做真实终端手工录屏。

## 异常体系与处理约定（阶段 4 保持）

| 异常 | 触发场景 | 典型消息 |
| --- | --- | --- |
| `LibraryException` | 通用参数/业务失败；`addBook`、`addUser` 的空对象或重复编号 | `图书编号不能为空`、`图书编号已存在：B001`、`用户编号已存在：S001` |
| `BookNotFoundException` | 按编号查不到图书；删除/借阅/归还不存在图书 | `未找到图书，图书ID：B999`、`未找到图书，图书ID：null` |
| `UserNotFoundException` | 按编号查不到用户；删除/更新不存在用户 | `未找到用户，用户ID：S999`、`未找到用户，用户ID：null` |
| `BookNotAvailableException` | 图书已借出，或用户不满足可借条件（如学生借参考书） | `图书不可借阅，图书ID：B001` |
| `BorrowLimitExceededException` | 用户达到最大借阅数 | `用户 S001 已达到借阅上限 5 本` |

- 所有自定义异常都继承 `LibraryException`（进而继承 `Exception`），属于**受检异常**，编译器强制调用方处理。
- 业务层与数据层不吞异常（仅 `login` 将不存在的用户转换为 `null` 登录失败）；表现层捕获后按操作输出“登录失败：…”“借阅失败：…”“归还失败：…”“添加失败：…”“删除失败：…”，不把堆栈暴露给最终用户。
- `assert` 是可选校验方式；本项目未启用 JVM 断言（默认关闭，不能作为可靠运行期校验），统一采用显式参数检查和异常。
- 空值、重复、越界编号等异常路径均有测试覆盖；`Menu` 的 EOF/非数字输入处理保持阶段 2/3 行为。

## 业务规则（阶段 1 已实现，阶段 2/3/4/5 保持）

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
- 阶段 5 未修改上述规则；安全并发演示 `SafeBorrowThread` 在锁内调用 `Book.borrow`，仍执行同一套资格、借期与数量规则。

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

## 设计边界与后续阶段

- **内存存储**：本阶段按任务书使用集合与泛型，进程退出后数据不保留，不提供文件/数据库持久化。
- **集合效率**：按编号查找为 `Map` O(1) 平均；可借/已借/按用户/按姓名/按类型查询为 Stream 线性过滤 O(n)；TreeSet 演示排序去重 O(n log n)。
- **并发边界**：阶段 5 新增独立的并发对比演示；`SafeBorrowThread` 使用共享 `Book` 对象作为锁，保证同一本书的并发借阅只有一个线程成功。主控制台系统的 `BookManager`/`UserManager`/`LibraryService`/`Menu` 仍按单线程交互使用，未改造成支持任意并发调用的通用并发容器；不安全演示仅用于课堂观察竞态，不进入业务调用链。
- **异常风格**：阶段 4 引入 5 个自定义受检异常，数据层/业务层显式抛出，表现层统一中文提示；未引入日志框架、错误码枚举或全局异常处理器。
- **功能边界**：暂无密码登录、续借、借阅历史、罚款缴纳菜单；后续按指导书迭代。
- **兼容保留**：`Librarian.managedBooks` 为阶段 1 指导书兼容目录，阶段 4 系统馆藏由 `BookManager` 集合统一管理；阶段 1 的 56 个模型测试继续通过。
- **终端编码**：源码与文档为 UTF-8；在非 UTF-8 终端运行时可显式指定 `file.encoding`/`stdout.encoding`/`stderr.encoding`。

## 相关文档

- [阶段 1 设计说明](docs/阶段1设计说明.md)
- [阶段 2 设计说明](docs/阶段2设计说明.md)
- [阶段 3 设计说明](docs/阶段3设计说明.md)
- [阶段 4 设计说明](docs/阶段4设计说明.md)
- [阶段 5 设计说明](docs/阶段5设计说明.md)
- [项目开发计划](docs/项目开发计划.md)
- [任务计划](docs/planning/task_plan.md) · [调研记录](docs/planning/findings.md) · [进度记录](docs/planning/progress.md)
