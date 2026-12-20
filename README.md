# 简易图书馆管理系统（Library Management System）

Java 课程实训项目，按实验指导书分阶段迭代。目前已完成 **阶段 1（面向对象基础与领域模型）**、**阶段 2（实训 2：数据存储实现）** 和 **阶段 3（实训 3：集合优化与泛型应用）**，当前版本为 `0.3.0-stage3`。

阶段 3 严格按《实训3.doc》将固定容量数组升级为**集合与泛型结构**：`BookManager`、`UserManager` 使用 `List` 保存数据、`Map` 按编号建立索引，并使用自定义泛型容器 `GenericContainer<T>`；同时保留阶段 2 的**轻量三层架构**：

```text
app.LibrarySystem / ui.Menu  →  service.LibraryService  →  manager.BookManager / UserManager  →  model
```

本阶段不引入 Spring、MyBatis、数据库或运行期第三方依赖，所有数据仍保存在内存中。

## 当前进度

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| 1 | 面向对象基础：图书、用户、借阅规则、罚款计算 | ✅ 已完成（`stage1-framework`） |
| 2 | 数据存储实现：固定容量数组、字符串处理、控制台菜单、轻量三层 | ✅ 已完成（`stage2-storage`） |
| 3 | 集合优化与泛型应用：`List`/`Map`/`TreeSet`、`GenericContainer<T>`、泛型化查询与统计 | ✅ 已完成（`stage3-collections`） |
| 4 | 异常处理与健壮性 | ⏳ 计划中 |
| 5 | 多线程与并发 | ⏳ 计划中 |
| 6 | 综合实训与系统整合 | ⏳ 计划中 |

## 阶段 3 功能概览

- **`List` 替代固定数组**：`BookManager` 内部用 `List<Book> bookList` 保存图书，`UserManager` 内部用 `List<User> userList` 保存用户；不再有 `MAX_BOOKS`/`MAX_USERS` 容量上限与数组计数。
- **`Map` 编号索引**：`bookIdIndex`、`userIdIndex` 以编号为键保存同一对象引用，`findBookById`、`findUserById` 为 O(1) 平均查找；添加、删除时同步维护列表、索引与泛型容器。
- **自定义泛型容器 `util.GenericContainer<T>`**：同一泛型类可实例化为 `GenericContainer<Book>`、`GenericContainer<User>` 等；提供 `add`、`remove`、`size`、`getName`、`getElements`（返回快照）。两个管理类分别持有 `bookContainer`、`userContainer` 并实时同步。
- **Stream 查询与防御副本**：`getAvailableBooks`、`getBorrowedBooks`、`getBooksBorrowedByUser`、`searchUsersByName`、`getUsersByType`、`getUsers` 均通过 Stream 生成新列表；外部修改返回的列表不会影响内部数据。按用户查询仍按应还日期升序。
- **`TreeSet` 可选演示**：`UserManager.demonstrateTreeSet()` 用 `TreeSet<User>` + 姓名比较器排序并去重，展示后不改变原始 `userList`；管理员可在“用户管理 → 5. TreeSet 姓名排序演示”直接体验。
- **保留业务规则**：借期、借阅上限、可借分类、逾期与罚款、仅本人归还、删除保护等规则与阶段 1/2 一致；`LibraryService` 只持有两个管理类，表现层不直接依赖 `manager`。
- **控制台菜单**：未登录、学生/教师、管理员菜单及图书管理、用户管理、系统统计流程保持可用；重复图书/用户提示不再包含“数量已达上限”，统计中改为显示“泛型容器中的图书数量/用户数量”。
- **自动化验证**：JUnit 5 共 **143 个测试**全部通过（阶段 2 基线 134 个，阶段 3 调整后净增 9 个）；`mvn -B clean package` 成功生成可执行 JAR；四组脚本化控制台流程（浏览、学生借还、管理员维护、非法输入）均正常退出。

## 快速开始

环境要求：JDK 17 及以上（本项目用 JDK 21 构建，编译 `release=17`）、Maven 3.9 及以上。

```powershell
# 在项目根目录执行
mvn -B clean package

# 运行控制台系统（Windows 终端如出现编码问题，可附加 UTF-8 参数）
java -Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8 -jar target/library-0.3.0-stage3.jar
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
- 借阅、归还、添加、删除等流程输入 `0` 可取消；各层对空值和不存在编号返回失败，不抛出未处理异常。

## 项目结构

```text
Library-management-system/
├── pom.xml
├── README.md
├── docs/
│   ├── 阶段1设计说明.md
│   ├── 阶段2设计说明.md
│   ├── 阶段3设计说明.md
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
│   │   ├── ui/Menu.java                  # 表现层：菜单、输入输出
│   │   ├── service/LibraryService.java   # 业务层：跨实体用例协调
│   │   ├── manager/
│   │   │   ├── BookManager.java          # 数据层：List + Map + GenericContainer<Book>
│   │   │   └── UserManager.java          # 数据层：List + Map + GenericContainer<User> + TreeSet 演示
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
│       ├── app/LibrarySystemTest.java          # 2 个
│       ├── architecture/LayeringTest.java      # 4 个
│       ├── manager/BookManagerTest.java        # 14 个
│       ├── manager/UserManagerTest.java        # 15 个
│       ├── model/                              # 5 个测试类，共 56 个
│       ├── service/LibraryServiceTest.java     # 14 个
│       ├── ui/MenuTest.java                    # 33 个
│       └── util/GenericContainerTest.java      # 5 个
└── target/                                     # Maven 构建产物（不提交）
```

## 轻量三层架构

```mermaid
flowchart LR
    APP["app.LibrarySystem<br/>组合根"] --> UI["ui.Menu<br/>表现层"]
    APP --> SVC["service.LibraryService<br/>业务层"]
    UI --> SVC
    SVC --> BM["manager.BookManager<br/>List · Map · GenericContainer&lt;Book&gt;"]
    SVC --> UM["manager.UserManager<br/>List · Map · GenericContainer&lt;User&gt;"]
    BM --> GC["util.GenericContainer&lt;T&gt;"]
    UM --> GC
    BM --> MODEL["model.*<br/>实体与领域规则"]
    UM --> MODEL
```

| 层 | 类 | 职责 |
| --- | --- | --- |
| 表现层 | `ui.Menu`、`app.LibrarySystem` | 显示菜单、读取输入、调用业务层、输出结果；不直接访问管理器内部集合，也不直接调用 `BookManager`/`UserManager` |
| 业务层 | `service.LibraryService` | 登录编号规范化、借阅人资格判断、借还协调、删除当前账户/有借阅用户的保护、查询与统计汇总、TreeSet 演示委托；只通过管理类公有方法访问数据 |
| 数据层 | `manager.BookManager`、`manager.UserManager` | 持有 `List`、`Map` 索引与泛型容器，负责增删查改、借还状态更新、Stream 搜索筛选、排序、格式化与统计；不再持有数组和固定容量 |
| 通用工具 | `util.GenericContainer<T>` | 泛型容器，封装有序可重复元素的添加、删除、计数、命名与快照读取，演示泛型复用与类型安全 |
| 模型层 | `model.*` | 借期、借阅上限、是否可借、逾期天数与罚款计算等领域规则；`User.setName` 提供改名入口 |

**为什么这样分层**：延续用户确认的轻量三层，不引入 Spring/Repository/数据库；《实训3.doc》要求用集合与泛型优化数据组织，因此管理类自己持有 `List`/`Map` 并引入 `GenericContainer<T>`。业务层只做跨实体协调与权限预检，不直接操作集合字段；`LibrarySystem` 作为组合根在构造器内创建两个管理类，再注入业务层与菜单。

详细设计见 [阶段 3 设计说明](docs/阶段3设计说明.md)。

## 阶段 3 验证结果

验证环境：Windows、OpenJDK 21（编译 `release=17`）、Maven 3.9。

```text
mvn -B clean package
Tests run: 143, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
target/library-0.3.0-stage3.jar  （42,087 字节，约 42 KB，纯 JDK）
```

四组脚本化控制台流程（输入由标准输入重定向，输出与错误分别捕获）均正常退出、stderr 为空：

| 流程 | 覆盖内容 | 结果 |
| --- | --- | --- |
| 浏览 | 未登录查看全部 9 本图书、退出 | ✅ |
| 学生借还 | `S001` 登录 → 借 `B001`（应还日期 `2027-02-18`）→ 查看我的借阅 → 归还 → 登出 | ✅ |
| 管理员维护 | `L001` 登录 → 添加/删除图书 `B100` → 用户管理 `5` 查看 TreeSet 姓名排序演示 → 添加/删除用户 `S010` → 用户统计 7→6 → 系统统计 → 退出 | ✅ |
| 非法输入 | 主菜单输入 `abc` 提示后重试；菜单输入 `9` 提示无效；登录不存在用户 `S999` 提示未找到；正常退出 | ✅ |

测试分布：

| 测试类 | 数量 | 覆盖重点 |
| --- | --- | --- |
| `model` 包（5 个测试类） | 56 | 阶段 1 领域规则回归 |
| `manager.BookManagerTest` | 14 | 三结构同步、可超旧容量 100、添加/删除/查找、可借/已借/按用户过滤排序、借还、格式化、统计 |
| `manager.UserManagerTest` | 15 | 三结构同步、可超旧容量 50、CRUD、姓名模糊搜索、按类型筛选、删除保护、TreeSet 排序去重 |
| `ui.MenuTest` | 33 | 主菜单/角色菜单、登录、借还、取消与空值、管理员增删图书/用户、统计、TreeSet 演示、无效输入重试、EOF 退出 |
| `app.LibrarySystemTest` | 2 | 入口初始化与启动输出/菜单衔接 |
| `service.LibraryServiceTest` | 14 | 默认/注入构造、登录规范化、借阅资格与上限、仅本人归还、删除保护、List 查询副本、展示统计、TreeSet 委托 |
| `architecture.LayeringTest` | 4 | 表现层不依赖 `manager`；业务层只依赖两个管理类；管理类使用 `List`/`Map`/`GenericContainer` 且无数组字段；关键方法存在 |
| `util.GenericContainerTest` | 5 | 泛型实例化、增删、重复元素、空值拒绝、快照隔离、不同元素类型 |
| **合计** | **143** | 阶段 2 基线 134；阶段 3 调整后净增 9 |

> 说明：测试覆盖菜单交互与业务分支，但未做真实终端手工录屏；控制台演示由脚本重定向标准输入完成。

## 业务规则（阶段 1 已实现，阶段 2/3 保持）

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

- 图书编号、用户编号不可重复；编号为空、重复或对象为 `null` 时添加返回 `false`；集合结构不再设置数量上限。
- 已借出的图书不可删除；仍有未归还图书的用户不可删除；管理员不能删除当前登录账户。
- 列表、索引与泛型容器在增删时保持同步；按编号查询走 `Map`；查询结果以新 `List` 返回，外部修改快照不影响内部存储。
- 归还只允许借阅人本人操作；已归还或未借出的图书再次归还返回 `false`。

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
- **单线程**：未加锁，不支持并发访问。
- **异常风格**：沿用阶段 1 的 JDK 内置异常与返回 `boolean`/`null`/空列表的失败约定，未引入自定义异常体系。
- **功能边界**：暂无密码登录、续借、借阅历史、罚款缴纳菜单；后续按指导书迭代。
- **兼容保留**：`Librarian.managedBooks` 为阶段 1 指导书兼容目录，阶段 3 系统馆藏由 `BookManager` 集合统一管理；阶段 1 的 56 个模型测试继续通过。
- **终端编码**：源码与文档为 UTF-8；在非 UTF-8 终端运行时可显式指定 `file.encoding`/`stdout.encoding`/`stderr.encoding`。

## 相关文档

- [阶段 1 设计说明](docs/阶段1设计说明.md)
- [阶段 2 设计说明](docs/阶段2设计说明.md)
- [阶段 3 设计说明](docs/阶段3设计说明.md)
- [项目开发计划](docs/项目开发计划.md)
- [任务计划](docs/planning/task_plan.md) · [调研记录](docs/planning/findings.md) · [进度记录](docs/planning/progress.md)
