# 简易图书馆管理系统（Library Management System）

> 面向对象课程设计 · 实训 1「项目基础框架搭建」✅ · 实训 2「数据存储实现」✅

本项目按照实验指导书的六个阶段逐步迭代开发：从面向对象领域模型出发，依次加入数据持久化、集合与泛型优化、异常处理、多线程并发，最终整合为带登录与角色菜单的完整系统。

当前仓库已完成 **阶段 1：基础框架搭建** 与 **阶段 2：数据存储实现（轻量三层 + 本地 JSON 持久化）**，版本 `0.2.0-stage2`。图书、用户、借阅状态、应还日期与逾期罚款现在可以跨进程重启完整恢复。

## 阶段成果一览

### 阶段 2：数据存储实现（当前）

- **轻量三层架构**：`ui → service → repository`，`model` 领域对象贯穿各层；不引入 Spring/MyBatis/数据库，保持课程设计可读、可测试。
- **统一业务入口 `LibraryService`**：负责馆藏/用户增删查、借阅、归还、罚款查询；所有成功变更立即持久化，保存失败自动回滚内存状态。
- **仓储抽象**：`LibraryRepository` 定义 `load()/save(LibraryData)`；提供 `JsonFileLibraryRepository`（生产）与 `InMemoryLibraryRepository`（测试）两套实现，互不污染。
- **JSON 文件持久化**：UTF-8、格式化输出、中文不转义；默认 `data/library.json`，首次运行写入 3 个用户与 4 本图书的种子数据。
- **可靠性**：临时文件 + 原子替换；每次保存前把上一版本保留为 `library.json.bak`；主文件损坏或缺失时可自动从备份恢复并修复主文件；主备均不可用时抛出明确错误。
- **状态一致**：`borrowerId`、`borrowDate`、`dueDate`、`available` 随图书落盘；用户 `borrowedCount` 不信任存储值，启动时归零并按实际借出图书重建，同时校验借阅者存在、ID 不重复、未超上限。
- **质量保障**：JUnit 5 共 **87 个测试**（阶段 1 原有 56 个 + 阶段 2 新增 31 个），覆盖编解码、原子写入、备份恢复、业务编排、跨实例恢复、计数重建与失败回滚；`Stage2Demo` 一键演示“首次写入 → 重启恢复 → 罚款 → 归还 → 再次重启”。

### 阶段 1：基础框架搭建

- **完整的 `model` 包**：`LibraryItem`、`Book`、`User`、`Student`、`Teacher`、`Librarian`、`IBorrowable`、`IReturnable`、`BookCategory`，包名与类名严格遵循指导书。
- **面向对象特性**：抽象类与抽象方法、继承与 `super` 复用、接口与多实现、运行时多态、枚举、封装与访问控制。
- **内聚的借还规则**：借期按「用户身份 × 图书分类」计算；学生不可借参考书；学生上限 5 本、教师上限 10 本、管理员不可借。
- **逾期与罚款**：逾期不足 1 天按 1 天计；按分类日费率计算，`BigDecimal` 保留两位小数（`HALF_UP`）。
- **`Stage1Demo`**：固定日期演示全部模型规则，结果可复现。

## 技术栈

| 项目 | 选型 |
|---|---|
| 语言 | Java 17（`maven.compiler.release=17`，本机使用 JDK 21 构建） |
| 构建 | Maven 3.9+（`pom.xml`，未提交 Maven Wrapper） |
| 测试 | JUnit Jupiter 5.11.4（test 范围） |
| 运行期依赖 | Gson 2.11.0（由 maven-shade-plugin 打入可执行 JAR，运行时无需额外 classpath） |
| 持久化 | 本地 JSON 文件（UTF-8），无数据库、无 Spring/MyBatis |
| 版本 | `0.2.0-stage2`（里程碑标签 `stage2-storage`） |

## 项目结构

```text
Library-management-system/
├── pom.xml
├── README.md
├── docs/
│   ├── 项目开发计划.md          # 六阶段开发计划与考核要求对照
│   ├── 阶段1设计说明.md         # 阶段1需求分析、类设计、核心代码与测试说明
│   ├── 阶段2设计说明.md         # 轻量三层、JSON 格式、仓储/服务设计、恢复与回滚
│   ├── diagrams/               # 后续阶段图表
│   └── planning/               # 工作记忆：task_plan / findings / progress
└── src/
    ├── main/java/
    │   ├── app/Stage1Demo.java             # 阶段1固定日期演示程序
    │   ├── model/                          # 领域模型与借还规则（阶段1）
    │   ├── repository/
    │   │   ├── LibraryRepository.java      # 仓储接口
    │   │   ├── LibraryData.java            # 一次加载/保存的数据快照
    │   │   ├── LibraryJsonCodec.java       # 领域对象 ↔ JSON
    │   │   ├── InMemoryLibraryRepository.java
    │   │   └── JsonFileLibraryRepository.java
    │   ├── service/
    │   │   ├── LibraryService.java         # 业务编排、一致性校验、失败回滚
    │   │   └── SampleData.java             # 首次运行种子数据
    │   └── ui/Stage2Demo.java              # 阶段2演示程序（可执行 JAR 入口）
    └── test/java/
        ├── model/                          # 阶段1测试 56 个 + BorrowStateRestoreTest 5 个
        ├── repository/                     # LibraryJsonCodecTest 6 个 + JsonFileLibraryRepositoryTest 8 个
        └── service/LibraryServiceTest.java # 12 个
```

## 快速开始

环境要求：JDK 17 及以上、Maven 3.9 及以上。以下命令在仓库根目录执行。

```powershell
# 1. 运行全部单元测试（87 个）
mvn test

# 2. 打包（自动执行测试）并生成可执行 JAR
mvn clean package

# 3. 运行阶段 2 演示程序（Windows PowerShell / CMD）
java -jar target\library-0.2.0-stage2.jar

# 可选：把数据目录指定到其他位置，便于演示“首次运行”
java -jar target\library-0.2.0-stage2.jar D:\temp\library-data
```

也可以直接用 IntelliJ IDEA 打开仓库根目录的 `pom.xml`，运行 `ui.Stage2Demo.main`；阶段 1 演示可运行 `app.Stage1Demo.main`（或 `java -cp target\library-0.2.0-stage2.jar app.Stage1Demo`）。

`Stage2Demo` 使用固定业务日期（借阅日 `2026-03-01 10:00`、模拟当前日 `2026-05-10 10:00`），每次运行流程一致：若数据目录为空则写入种子数据；借出 B001、B002；模拟重启验证恢复与罚款；归还两本书；再次模拟重启验证归零。重复运行同一数据目录不会重复生成种子数据。

## 数据存储

### 文件位置与备份

| 文件 | 说明 |
|---|---|
| `data/library.json` | 主数据文件，UTF-8，格式化 JSON，中文原样保存 |
| `data/library.json.bak` | 上一次成功保存前的主文件副本；首次保存时不存在 |

`data/` 已写入 `.gitignore`，运行数据不会提交到仓库。数据目录默认相对于**当前工作目录**；演示程序可传入目录参数覆盖。

### 文件格式（`schemaVersion: 1`）

```json
{
  "schemaVersion": 1,
  "savedAt": "2026-12-19T10:10:06.049+08:00",
  "books": [
    {
      "id": "B001",
      "title": "Java编程思想",
      "author": "Bruce Eckel",
      "isbn": "978-7-111-21382-6",
      "category": "TEXTBOOK",
      "pageCount": 880,
      "available": false,
      "borrowerId": "S001",
      "borrowDate": "2026-03-01T10:00:00+08:00",
      "dueDate": "2026-04-30T10:00:00+08:00"
    }
  ],
  "users": [
    { "type": "STUDENT", "id": "S001", "name": "张三", "studentId": "2026001" },
    { "type": "TEACHER", "id": "T001", "name": "李老师", "teacherId": "JS0001" },
    { "type": "LIBRARIAN", "id": "L001", "name": "王老师", "employeeId": "GY0001" }
  ]
}
```

- `savedAt` 是快照保存时刻；`borrowDate` / `dueDate` 使用带时区偏移的 ISO-8601 字符串（本机为 `+08:00`），读回时还原为同一时刻的 `java.util.Date`。
- 在馆图书省略 `borrowerId`、`borrowDate`、`dueDate`，只保留 `"available": true`；借出图书必须同时有借阅者 ID 与两个日期。
- `users[].type` 为 `STUDENT` / `TEACHER` / `LIBRARIAN`，分别携带学号 / 教师编号 / 工号；密码与借阅历史尚未在本阶段引入。
- 用户已借数量 `borrowedCount` **不写入文件**，由借出图书重建，避免两份数据不一致。

### 首次运行的种子数据

| 用户 ID | 姓名 | 类型 | 上限 | 身份字段 |
|---|---|---|---|---:|---|
| `S001` | 张三 | `STUDENT` | 5 | `studentId=2026001` |
| `T001` | 李老师 | `TEACHER` | 10 | `teacherId=JS0001` |
| `L001` | 王老师 | `LIBRARIAN` | 0 | `employeeId=GY0001` |

| 图书 ID | 书名 | 作者 | ISBN | 分类 | 页数 |
|---|---|---|---|---|---:|
| `B001` | Java编程思想 | Bruce Eckel | 978-7-111-21382-6 | `TEXTBOOK` | 880 |
| `B002` | 算法导论 | Thomas H. Cormen | 978-7-111-40701-0 | `REFERENCE_BOOK` | 780 |
| `B003` | 三体 | 刘慈欣 | 978-7-536-69293-0 | `FICTION` | 302 |
| `B004` | 计算机学报 | 中国计算机学会 | 0254-4164 | `PERIODICAL` | 180 |

### 保存与恢复机制

**保存（`JsonFileLibraryRepository.save`）**

1. `LibraryJsonCodec.encode` 生成完整 JSON；
2. 在数据目录内创建临时文件并写入 UTF-8 内容；
3. 若主文件存在，先复制为 `library.json.bak`（保留上一版本）；
4. 将临时文件原子移动到主文件（`ATOMIC_MOVE + REPLACE_EXISTING`，文件系统不支持时回退为普通替换）；
5. 无论成功失败，`finally` 清理临时文件。I/O 异常包装为 `IllegalStateException("保存馆藏数据文件失败：…")`。

**加载（`JsonFileLibraryRepository.load`）**

| 主文件 | 备份 | 行为 |
|---|---|---|
| 有效 | 任意 | 直接解码主文件 |
| 不存在 | 存在且有效 | 从备份恢复，原子写回主文件 |
| 损坏 | 存在且有效 | 记录主文件错误，从备份恢复并修复主文件（备份保留） |
| 损坏 / 不存在 | 不存在 / 也损坏 | 抛出 `IllegalStateException`，消息说明损坏且备份不可用或没有备份 |

**服务层加载校验（`LibraryService`）**

- 拒绝空用户/空图书、用户 ID 重复、图书 ID 重复；
- 重置每个用户的派生计数，再逐本统计借出图书：借阅者不存在、借阅者引用不一致、超借阅上限均抛 `IllegalStateException`（“馆藏数据不一致：…”）；
- 通过 `Book.restoreBorrowState` 同时恢复借阅者引用与日期，保证 `returnItem()`、`calculateFine()` 等原有模型行为可用。

### 变更与回滚

`LibraryService` 的 `addBook` / `addUser` / `removeBook` / `removeUser` / `borrowBook` / `returnBook` 在修改内存后立即调用仓储保存。若 `save` 抛出 `RuntimeException`，按相反操作回滚内存（例如借阅回滚会归还图书并减少用户计数；归还回滚会恢复借阅者、日期与计数），再把原异常抛出，确保内存与磁盘旧快照一致。对应测试使用 `ToggleRepository` 在指定时刻模拟保存失败。

## 轻量三层架构

```mermaid
flowchart LR
    UI["ui<br/>Stage2Demo / 后续菜单"] --> SVC["service<br/>LibraryService<br/>业务编排 · 校验 · 回滚"]
    SVC --> REPO["repository<br/>LibraryRepository<br/>JSON 编解码 · 文件/内存实现"]
    SVC --> MODEL["model<br/>Book · User 体系<br/>借期/资格/上限/罚款规则"]
    REPO --> FILE["data/library.json<br/>+ library.json.bak"]
```

- **依赖方向单一**：`ui → service → repository`，`model` 被各层共享；`repository` 不依赖 `service`/`ui`。
- **为什么选轻量三层**：满足指导书对分层与可维护性的要求，同时避免在课程设计中引入重量级框架；结构清晰、每层可独立测试，后续阶段可在原位置演进（Map 索引、自定义异常、锁）而不推翻现有代码。
- 阶段 2 不引入接口爆炸：仅一个仓储接口、一个服务类、两套仓储实现；详细设计见 [阶段 2 设计说明](docs/阶段2设计说明.md)。

## 阶段 2 演示输出节选

首次运行（空数据目录）：

```text
================ 图书馆管理系统 · 阶段2：数据存储演示 ================
数据目录：…\Library-management-system\data
首次运行：已生成种子数据（3 个用户、4 本图书）并写入数据文件。
---- 1. 借阅并自动保存 ----
借阅 B001（学生 S001）：true
借阅 B002（教师 T001）：true
学生尝试借参考书 B002：false（规则拦截）
---- 2. 模拟重启：新建 repository 与 service，仅从文件恢复 ----
  B001 | 借阅者 S001 | 借出 2026-03-01 10:00:00 | 应还 2026-04-30 10:00:00 | 逾期 10 天 | 罚款 3.00 元
  B002 | 借阅者 T001 | 借出 2026-03-01 10:00:00 | 应还 2026-03-31 10:00:00 | 逾期 40 天 | 罚款 40.00 元
---- 3. 归还并再次模拟重启 ----
归还 B001：true
归还 B002：true
  用户ID：S001 | … | 已借：0/5
  用户ID：T001 | … | 已借：0/10
阶段2 演示完成：借阅状态、应还日期与用户借阅数量均可跨实例恢复。
```

已有数据时再次运行会显示 `检测到已有数据：已从数据文件恢复馆藏。`，不会重新写入种子数据；演示结束后两本书均已归还在馆、用户计数归零。演示程序只负责展示阶段 2 的读写流程，完整交互菜单在阶段 6 实现。

## 测试与验证

```text
Tests run: 87, Failures: 0, Errors: 0, Skipped: 0
BUILD SUCCESS
```

| 测试类 | 数量 | 关注点 |
|---|---:|---|
| `LibraryItemTest` | 11 | 公共属性、对象计数、多态、`getDetails`、枚举显示名 |
| `UserTest` | 9 | 三类用户默认值与上限、借阅计数增减边界、身份字段校验 |
| `BorrowRuleTest` | 15 | 借期矩阵、参考书限制、重复借阅、管理员限制、上限、归还与日期防御性拷贝 |
| `OverdueFineTest` | 10 | 应还时刻/前后 1 分钟、24 小时进位、费率、未借出/已归还/null |
| `LibrarianTest` | 11 | 阶段 1 管理员目录与罚款处理（保留回归） |
| `BorrowStateRestoreTest` | 5 | 借阅状态恢复、日期必填、借阅者引用一致、无借阅者清理、计数重置 |
| `LibraryJsonCodecTest` | 6 | 编解码往返、空快照、空白/null/非法 JSON、版本、未知枚举与类型、缺字段 |
| `JsonFileLibraryRepositoryTest` | 8 | 空目录、往返与 Unicode、备份保留、主文件损坏回退修复、主文件缺失恢复、主备均坏/无备份报错、空快照落盘 |
| `LibraryServiceTest` | 12 | 增删查、借还校验、限额、跨实例恢复、计数重建与超限、重复 ID/悬空借阅者、保存失败回滚、种子初始化 |
| **合计** | **87** | 全部使用固定日期与 `@TempDir`，不依赖真实时钟与用户目录，结果可重复 |

阶段 2 构建验证记录：

- `mvn -B clean test`：`Tests run: 87, Failures: 0, Errors: 0, Skipped: 0`，`BUILD SUCCESS`。
- `mvn -B clean verify`：87 个测试通过，shade 生成 `target/library-0.2.0-stage2.jar`（约 350 KB，已包含 Gson）。
- 新目录首次运行 JAR 与已有 `data/` 再次运行 JAR 均 exit 0；后者识别已有数据并从文件恢复，验证重复运行幂等。

## 业务规则（阶段 1 已实现，阶段 2 原样保留）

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

## 阶段路线图

| 阶段 | 内容 | 状态 |
|---|---|---|
| 1 | 项目基础框架搭建（领域模型、规则、测试、演示） | ✅ 已完成（`stage1-framework`） |
| 2 | 数据存储实现（轻量三层、JSON 持久化、备份恢复、重启可恢复） | ✅ 已完成（`stage2-storage`） |
| 3 | 集合优化与泛型应用（List/Map/Set、泛型仓储、搜索排序、续借、借阅历史） | ⏳ 计划中 |
| 4 | 异常处理与系统健壮性（自定义异常体系、校验、日志、边界测试） | ⏳ 计划中 |
| 5 | 多线程与并发处理（锁、线程池、并发借还测试） | ⏳ 计划中 |
| 6 | 系统整合、界面优化与项目报告（登录与角色菜单、Word 报告、演示视频、`v1.0.0`） | ⏳ 计划中 |

每个阶段完成后都会提交、推送并打里程碑标签。完整计划见 [项目开发计划](docs/项目开发计划.md)。

## 已知边界（阶段 2）

- **无并发保护**：`LibraryService` 与文件仓储当前未加锁，多线程同时借还将在阶段 5 通过锁/并发测试解决；当前面向单线程演示与测试。
- **异常仍为 JDK 内置类型**：业务失败返回 `false`，参数/数据问题抛 `IllegalArgumentException`/`IllegalStateException`；自定义异常体系、日志与统一错误码在阶段 4 引入。
- **线性查找**：`LibraryService` 内部暂用 `ArrayList` 线性查找，阶段 3 改为 `Map` 索引与泛型仓储。
- **备份只保留一份**：`.bak` 保存最近一次成功保存前的主文件；若连续写入损坏数据并覆盖备份，则无法恢复更早版本。
- **尚无登录与密码**：用户仅保存身份字段，密码、权限菜单、续借、借阅历史与统计在阶段 3/6 实现。
- `Librarian.managedBooks` 是阶段 1 指导书要求的内存目录，保留以兼容旧测试；系统馆藏以 `LibraryService` + `LibraryRepository` 为唯一数据源，不随 `Librarian` 实例持久化。

## 文档

- [项目开发计划](docs/项目开发计划.md)
- [阶段 1 设计说明](docs/阶段1设计说明.md)
- [阶段 2 设计说明](docs/阶段2设计说明.md)
- [任务计划](docs/planning/task_plan.md) · [调研记录](docs/planning/findings.md) · [进度日志](docs/planning/progress.md)
