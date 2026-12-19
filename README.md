# 简易图书馆管理系统（Library Management System）

> 面向对象课程设计 · 实训 1「项目基础框架搭建」· 阶段 1 已完成

本项目按照实验指导书的六个阶段逐步迭代开发：从面向对象领域模型出发，依次加入数据持久化、集合与泛型优化、异常处理、多线程并发，最终整合为带登录与角色菜单的完整系统。

当前仓库完成 **阶段 1：基础框架搭建**，提供可编译、可测试、可运行的核心领域模型 `model`。

## 阶段 1 成果一览

- **完整的 `model` 包**：`LibraryItem`、`Book`、`User`、`Student`、`Teacher`、`Librarian`、`IBorrowable`、`IReturnable`、`BookCategory`，包名与类名严格遵循指导书。
- **面向对象特性全覆盖**：抽象类与抽象方法、继承与 `super` 复用、接口与多实现、运行时多态、枚举、封装与访问控制。
- **内聚的借还规则**：借期按「用户身份 × 图书分类」计算；学生不可借参考书；学生上限 5 本、教师上限 10 本、管理员不可借。
- **逾期与罚款**：逾期不足 1 天按 1 天计；按分类日费率计算，`BigDecimal` 保留两位小数（`HALF_UP`）。
- **状态一致性**：借阅/归还自动同步用户的 `borrowedCount`；`Date` 防御性拷贝；管理员馆藏列表只读且按 ID 去重。
- **质量保障**：JUnit 5 共 **56 个测试**，覆盖借期、资格、上限、归还、逾期边界、罚款精度、馆藏管理；`Stage1Demo` 一键演示全部规则。

## 技术栈

| 项目 | 选型 |
|---|---|
| 语言 | Java 17（`maven.compiler.release=17`，本机使用 JDK 21 构建） |
| 构建 | Maven 3.9+（`pom.xml`，未提交 Maven Wrapper） |
| 测试 | JUnit Jupiter 5.11.4 |
| 依赖 | 运行期零第三方依赖，仅测试范围引入 JUnit |
| 版本 | `0.1.0-stage1`（里程碑标签 `stage1-framework`） |

## 项目结构

```text
Library-management-system/
├── pom.xml
├── README.md
├── docs/
│   ├── 项目开发计划.md          # 六阶段开发计划与考核要求对照
│   ├── 阶段1设计说明.md         # 阶段1需求分析、类设计、核心代码与测试说明
│   ├── diagrams/               # 后续阶段图表
│   └── planning/               # 工作记忆：task_plan / findings / progress
└── src/
    ├── main/java/
    │   ├── app/
    │   │   └── Stage1Demo.java  # 阶段1固定日期演示程序（可执行 JAR 入口）
    │   └── model/
    │       ├── LibraryItem.java # 抽象基类：公共属性、对象计数、抽象展示方法
    │       ├── Book.java        # 图书：借阅/归还/逾期/罚款规则
    │       ├── BookCategory.java# 枚举：TEXTBOOK / REFERENCE_BOOK / FICTION / PERIODICAL
    │       ├── IBorrowable.java # 可借阅接口
    │       ├── IReturnable.java # 可归还接口
    │       ├── User.java        # 抽象用户：限额、借阅数量维护
    │       ├── Student.java     # 学生：上限 5
    │       ├── Teacher.java     # 教师：上限 10
    │       └── Librarian.java   # 管理员：上限 0，馆藏维护与罚款处理
    └── test/java/model/
        ├── LibraryItemTest.java # 11 个：公共属性、多态、对象计数、详细信息
        ├── UserTest.java        # 9 个：三类用户限额与借阅数量边界
        ├── BorrowRuleTest.java  # 15 个：借期矩阵、资格、上限、归还与防御性拷贝
        ├── OverdueFineTest.java # 10 个：逾期边界、各分类费率、未借出/已归还
        └── LibrarianTest.java   # 11 个：馆藏增删查、只读视图、罚款处理
```

## 快速开始

环境要求：JDK 17 及以上、Maven 3.9 及以上。以下命令在仓库根目录执行。

```powershell
# 1. 运行全部单元测试（56 个）
mvn test

# 2. 打包（自动执行测试）并生成可执行 JAR
mvn clean package

# 3. 运行阶段 1 演示程序（Windows PowerShell / CMD）
java -jar target\library-0.1.0-stage1.jar
```

也可以直接用 IntelliJ IDEA 打开仓库根目录的 `pom.xml`，运行 `app.Stage1Demo.main`。演示程序内部显式使用 UTF-8 输出，并使用固定日期（借阅日 `2026-03-01 10:00`、模拟当前日期 `2026-05-10 10:00`），每次运行结果一致。

## 类关系概览

```mermaid
classDiagram
    class LibraryItem {
        <<abstract>>
        -static int totalItems
        #String id
        #String title
        #boolean available
        +getType() String
        +getDetails() String
        +isAvailable() boolean
        +getTotalItems() int
    }
    class IBorrowable {
        <<interface>>
        +borrow(user, borrowDate) boolean
        +canBorrow(user) boolean
        +getDueDate() Date
        +getBorrowerId() String
    }
    class IReturnable {
        <<interface>>
        +returnItem(returnDate) boolean
        +calculateFine(currentDate) double
        +isOverdue(currentDate) boolean
        +getOverdueDays(currentDate) int
    }
    class Book {
        -String author
        -String ISBN
        -BookCategory category
        -int pageCount
        -String borrowerId
        -Date borrowDate
        -Date dueDate
    }
    class BookCategory {
        <<enumeration>>
        TEXTBOOK
        REFERENCE_BOOK
        FICTION
        PERIODICAL
    }
    class User {
        <<abstract>>
        #String id
        #String name
        #int borrowedCount
        #int maxBorrowLimit
        +getUserType() String
        +canBorrow() boolean
        +getBorrowLimit() int
        +getInfo() String
        +borrowItem() boolean
        +returnItem() void
    }
    class Student
    class Teacher
    class Librarian {
        -String employeeId
        +addBook(book) void
        +removeBook(bookId) void
        +processFine(user, item) double
    }
    LibraryItem <|-- Book
    IBorrowable <|.. Book
    IReturnable <|.. Book
    Book ..> BookCategory
    Book ..> User : borrowerId
    User <|-- Student
    User <|-- Teacher
    User <|-- Librarian
    Librarian o-- Book : managedBooks
```

更详细的设计说明、关键流程与核心代码解读见 [阶段 1 设计说明](docs/阶段1设计说明.md)。

## 业务规则

### 借期（天）

| 图书分类 | 教师 | 学生 |
|---|---:|---:|
| 教材 `TEXTBOOK` | 90 | 60 |
| 参考书 `REFERENCE_BOOK` | 30 | 不可借阅 |
| 小说 `FICTION` | 30 | 30 |
| 期刊 `PERIODICAL` | 60 | 30 |
| 未指定 `null` | 60 | 30 |

> 指导书仅给出前四类规则；期刊及未指定分类统一按「角色默认借期」处理（教师 60 天、学生 30 天），如需调整只需修改 `Book#calculateBorrowDays` 一处。

### 用户借阅上限

| 用户类型 | `getUserType()` | 上限 | 说明 |
|---|---|---:|---|
| `Student` | `STUDENT` | 5 | 不可借参考书 |
| `Teacher` | `TEACHER` | 10 | 可借所有分类，借期更长 |
| `Librarian` | `LIBRARIAN` | 0 | 不可借阅；负责馆藏维护与罚款处理 |

> 指导书未给出教师的具体上限，本设计取 10（高于学生的 5），并在 `Teacher.MAX_BORROW_LIMIT` 中常量化。

### 逾期与罚款

- 应还日期的同一时刻之前（含应还时刻）不逾期；超过应还日期即逾期，不足 1 天按 1 天计，整天按整天计（向上取整）。
- 未借出、已归还或 `currentDate == null` 时，逾期天数为 0、`isOverdue` 为 `false`、罚款为 `0.0`。
- 罚款 = 逾期天数 × 日费率，使用 `BigDecimal` 计算并 `HALF_UP` 保留两位小数。

| 分类 | 日费率（元/天） |
|---|---:|
| 教材 `TEXTBOOK` | 0.3 |
| 参考书 `REFERENCE_BOOK` | 1.0 |
| 小说 `FICTION` | 0.5 |
| 期刊 `PERIODICAL` | 0.8 |
| 未指定 `null` | 0.5 |

## 演示输出节选

`Stage1Demo` 依次展示：用户与图书创建 → 多态调用 → 借阅资格与借期 → 上限拦截 → 逾期罚款 → 归还同步 → 管理员馆藏维护。

```text
[3.1] 学生张三借教材《Java编程思想》（教材·学生借期 60 天）
  borrow(...) = true，应还日期：2026-04-30 10:00，学生已借：1/5

[3.2] 学生张三尝试借参考书《算法导论》（学生不可借参考书）
  canBorrow(student) = false，borrow(...) = false，图书仍在馆可借：true，学生已借仍为：1

[3.3] 教师李老师借参考书《算法导论》（参考书·教师借期 30 天）
  borrow(...) = true，应还日期：2026-03-31 10:00，教师已借：1/10

[4] 模拟当前日期 2026-05-10 10:00 的逾期罚款：
  B001《Java编程思想》[教材类]：逾期天数=10，罚款=3.00 元
  B002《算法导论》[参考书类]：逾期天数=40，罚款=40.00 元
  B003《三体》[小说类]：逾期天数=40，罚款=20.00 元
  B004《计算机学报（2026年第3期）》[期刊类]：逾期天数=10，罚款=8.00 元

[5.1] 学生张三归还《Java编程思想》
  returnItem(...) = true，是否在馆可借=true，借阅者=null，应还日期=—
  学生张三已借数量同步减少为：1/5；归还后再计算罚款：0.00 元
```

## 测试与验证

```text
Tests run: 56, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| 测试类 | 数量 | 关注点 |
|---|---:|---|
| `LibraryItemTest` | 11 | 公共属性初始化、`totalItems` 计数、抽象多态、必填校验、`getDetails`、枚举显示名 |
| `UserTest` | 9 | 三类用户默认值与上限、借阅数量增减边界、身份信息、子类字段校验 |
| `BorrowRuleTest` | 15 | 完整借期矩阵、参考书限制、重复借阅、管理员限制、学生/教师上限、归还状态复位、日期防御性拷贝 |
| `OverdueFineTest` | 10 | 应还时刻/前后 1 分钟、24 小时边界进位、四类费率与默认费率、未借出/已归还/null 日期 |
| `LibrarianTest` | 11 | `addBook` 去重、`findBook`、`removeBook`、只读视图、独立馆藏、`processFine` 各重载与异常输入 |

测试全部使用固定日期（`TestSupport`），不依赖系统时钟，结果可重复。

## 阶段路线图

| 阶段 | 内容 | 状态 |
|---|---|---|
| 1 | 项目基础框架搭建（领域模型、规则、测试、演示） | ✅ 已完成（`stage1-framework`） |
| 2 | 数据存储实现（文件持久化，重启可恢复） | ⏳ 计划中 |
| 3 | 集合优化与泛型应用（List/Map/Set、泛型仓储、搜索排序、续借、借阅历史） | ⏳ 计划中 |
| 4 | 异常处理与系统健壮性（自定义异常体系、校验、日志、边界测试） | ⏳ 计划中 |
| 5 | 多线程与并发处理（锁、线程池、并发借还测试） | ⏳ 计划中 |
| 6 | 系统整合、界面优化与项目报告（登录与角色菜单、Word 报告、演示视频、`v1.0.0`） | ⏳ 计划中 |

每个阶段完成后都会提交、推送并打里程碑标签。完整计划见 [项目开发计划](docs/项目开发计划.md)。

## 已知边界（阶段 1）

- 数据仅保存在内存中，程序退出后丢失；持久化在阶段 2 实现。
- 尚无登录、角色菜单与交互界面；阶段 1 通过 `Stage1Demo` 与单元测试验证模型行为。
- `Book.borrower` 是运行期内部引用，不参与持久化；阶段 2 恢复借阅状态时需同步处理（计划以借阅记录重建）。
- 未引入统一异常体系与日志（阶段 4）；当前仅对必填字段、负数页数等做参数校验并抛出 `IllegalArgumentException`。

## 文档

- [项目开发计划](docs/项目开发计划.md)
- [阶段 1 设计说明](docs/阶段1设计说明.md)
- [任务计划](docs/planning/task_plan.md) · [调研记录](docs/planning/findings.md) · [进度日志](docs/planning/progress.md)

