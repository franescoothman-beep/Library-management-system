# 任务计划（工作记忆）

## 总体目标

完成《简易图书馆管理系统》面向对象课程设计：按指导书六个实训阶段逐步迭代，每一阶段都做到可编译、可运行、可测试，并**分阶段提交、推送 GitHub、打里程碑标签**；最终按评分表提交：

1. 完整系统源代码（Git 仓库链接 / ZIP）
2. 课程设计报告（WORD，结构完整、图文并茂）
3. 系统演示视频（5–8 分钟，MP4）

## 当前阶段

**实训 2：数据存储实现** —— ✅ 已完成并升级为**轻量三层**（2026-12-20，里程碑 `stage2-storage` 更新为三层版）；下一步：等待用户提供实训 3 要求后再开始。

> 阶段 2 任务书要求“使用数组和字符串实现基础数据管理功能”，验收类为 `BookManager`、`UserManager`、`Menu`、`LibrarySystem`。最终架构为 `app/ui → service.LibraryService → manager.BookManager/UserManager → model`：数组仍由两个管理类直接持有，`LibraryService` 只负责业务协调，表现层不依赖 `manager` 包。此前误按 JSON 文件持久化实现的版本已全部移除，不再属于交付内容。

## 阶段清单

- [x] 阶段 0：任务分析、六阶段计划、仓库与工程初始化
- [x] 阶段 1：项目基础框架搭建（`model` 层：LibraryItem / Book / User 体系 / 接口 / 枚举 / 规则 / 测试 / 演示 / 文档；56 个测试）
- [x] 阶段 2：数据存储实现（数组与字符串：`BookManager`、`UserManager`、`LibraryService`、`Menu`、`LibrarySystem`；134 个测试通过）
- [ ] 阶段 3：集合优化与泛型应用（按后续《实训3》指导书执行）
- [ ] 阶段 4：异常处理与系统健壮性（按后续《实训4》指导书执行）
- [ ] 阶段 5：多线程与并发处理（按后续《实训5》指导书执行）
- [ ] 阶段 6：系统整合、界面优化与项目报告撰写（按后续《实训6》指导书执行；Word 报告、5–8 分钟 MP4、`v1.0.0`）

## 实训 1 子任务（已完成）

- [x] 1-1 研读 `实训1.doc` 与评分表，输出《项目开发计划》
- [x] 1-2 初始化 Maven 工程 `library` 与包 `model`
- [x] 1-3 实现 `LibraryItem`、`BookCategory`、`IBorrowable`、`IReturnable`
- [x] 1-4 实现 `Book`（借阅、归还、逾期、罚款规则）
- [x] 1-5 实现 `User`、`Student`、`Teacher`、`Librarian`
- [x] 1-6 编写 JUnit 5 单元测试与 `Stage1Demo` 演示程序
- [x] 1-7 本地构建、打包、运行演示，56 个测试通过
- [x] 1-8 完善 README、阶段 1 设计说明，提交推送，打 `stage1-framework` 标签

## 实训 2 子任务（按《实训2.doc》实现并升级为轻量三层，2026-12-20 完成）

- [x] 2-1 提取并研读《实训2.doc》正文、任务与示例代码，核对出旧实现偏离指导书（误做 JSON 持久化）
- [x] 2-2 实现 `manager.BookManager`：`Book[100]`、9 本示例图书、添加/删除/查找、可借/已借/按用户查询与应还日期排序、借还、格式化、统计
- [x] 2-3 实现 `manager.UserManager`：`User[50]`、6 个示例用户、添加/删除/查找/改名、姓名模糊搜索、按类型筛选、格式化、统计
- [x] 2-4 模型衔接：`User.setName`；`Book` 移除旧 JSON 恢复方法；`Librarian` 注释更新；阶段 1 规则与 56 个测试保持不变
- [x] 2-5 实现 `ui.Menu`（主菜单/登录/学生教师菜单/管理员菜单/图书管理/用户管理/系统统计、取消与校验、EOF 退出）与 `app.LibrarySystem` 入口
- [x] 2-6 清理旧 JSON 实现：删除 `repository`、旧 `service`、`ui.Stage2Demo`、Gson/shade、旧数据与旧测试；`pom.xml` 版本 `0.2.0-stage2`、主类 `app.LibrarySystem`、无运行期依赖
- [x] 2-7 数组版新增 62 个测试（BookManager 14、UserManager 14、Menu 32、LibrarySystem 2），阶段 2 累计 118 个测试通过
- [x] 2-8 新增 `service.LibraryService` 业务层：登录规范化、借阅资格预检、仅本人归还、删除当前操作人保护、系统统计汇总；只持有两个管理类，不访问数组字段
- [x] 2-9 重构 `ui.Menu`、`app.LibrarySystem` 与 `MenuTest`：表现层构造器与字段只依赖 `LibraryService`；`LibrarySystem` 作为组合根在构造器局部创建管理类
- [x] 2-10 新增 16 个测试（`LibraryServiceTest` 13、`LayeringTest` 3），阶段 2 累计 **78 个**新增测试，总计 **134 个**全部通过
- [x] 2-11 `mvn -B clean verify` 全绿（134 tests），生成 `target/library-0.2.0-stage2.jar`（39,585 字节）
- [x] 2-12 四组脚本化控制台运行验证（浏览、学生借还、管理员维护、非法输入）均 exit 0、stderr 为空；修正脚本编码后中文输出正常
- [x] 2-13 更新 README、阶段 2 设计说明、项目开发计划、planning 三文件，删除旧 `data/` 产物
- [x] 2-14 审查改动并本地分步提交 `752842a`（代码与测试）、`34e7fca`（文档）；本地 `stage2-storage` 附注标签指向最终文档提交
- [ ] 2-15 推送 `main` 与更新后的 `stage2-storage` 标签到 `origin`，并用 `git ls-remote` 核验远端（当前代理连接 GitHub 超时，待网络恢复后重试）

## 关键决策

- 仓库初始为空：在 `Library-management-system/` 中从零搭建；`main` 始终可运行，每阶段完成后推送并打标签。
- 包名严格使用指导书要求的顶层包 `model`；阶段 2 新增 `manager`、`service`、`ui`、`app` 包。
- 教师最大借阅量指导书未给出，取 **10**（高于学生的 5）。
- 期刊借阅天数指导书未单列：按角色默认（教师 60 天、学生 30 天）。
- 未指定分类（`category == null`）：按默认规则，教师 60 天 / 学生 30 天，罚款 0.5 元/天。
- 罚款金额用 `BigDecimal` 计算并保留两位小数（`HALF_UP`）；`Date` 对外防御性拷贝。
- 借阅/归还由 `Book` 同步维护 `User.borrowedCount`，业务层、数据层和菜单不重复调整计数。
- `Librarian` 保留阶段 1 的内存目录 `managedBooks` 以兼容原指导书与回归测试；阶段 2 系统馆藏由 `BookManager` 的数组统一管理。
- **阶段 2 严格按《实训2.doc》**：使用固定容量数组（图书 100、用户 50）与字符串处理，数据只存在内存，不引入 JSON、数据库、Gson、Spring/MyBatis。
- **轻量三层最终方案**：`app.LibrarySystem` / `ui.Menu`（表现）→ `service.LibraryService`（业务协调）→ `manager.BookManager` / `manager.UserManager`（数据层，直接持有数组）→ `model`（领域规则）。不把数组搬进 Repository，避免与任务书要求冲突。
- 内部数组与计数器私有，所有访问经公开方法；返回的图书/用户数组均为新数组副本；删除前移元素并清空末尾，保持有效区间连续。
- 菜单按角色分流：仅管理员可进入图书/用户管理与系统统计；学生/教师只能借阅、归还、查看自己的借阅；管理员不可删除当前登录账户或仍有借阅的用户，不可删除已借出图书。
- 输入处理：`Scanner.nextLine()` + `trim()`；非数字提示后重试；无效菜单提示；EOF 使用哨兵值让所有菜单正常退出。
- 阶段 2 不提前加锁/自定义异常体系/集合泛型：分别留待后续阶段按指导书处理。

## 遇到的错误与纠正

| 错误 / 偏差 | 处理 |
|---|---|
| **阶段 2 初次实现误读任务书**：按“轻量三层 + JSON 持久化”完成并推送（87 测试），与《实训2.doc》要求的数组、字符串、四个类不符 | 用户上传《实训2.doc》并要求按阶段执行后，完整提取正文与示例；删除旧 `repository`/`service`/`Stage2Demo` 及旧测试、Gson/shade、`data/`，按指导书重写管理类、菜单与测试；重写文档，更正 `stage2-storage` 标签 |
| 数组版完成后，用户确认需要恢复轻量三层 | 不恢复 JSON/Repository；按任务书保留管理类数组，新增 `LibraryService` 作为业务层，表现层只依赖业务层；补业务层与分层反射测试，同步文档并更新标签 |
| `LayeringTest` 编译错误：`未报告的异常 java.lang.NoSuchMethodException` | 测试方法 `throws` 补上 `NoSuchMethodException`，重跑通过 |
| Windows PowerShell 5.1 启动演示脚本报 `ArgumentList`/`StandardInputEncoding` 不存在 | 改用 `$psi.Arguments` 与标准输入流写字节；Java 默认 GBK 输出导致乱码后，追加 `-Dfile.encoding=UTF-8 -Dstdout.encoding=UTF-8 -Dstderr.encoding=UTF-8` 重跑，四组输出正常 |
| `git diff --check` 报告设计说明第 3–4 行行尾空格 | 去除 Markdown 硬换行尾随空格后重新检查通过 |
| `Format-Hex -Count` 参数不存在（Windows PowerShell 5.1） | 改用 `[System.IO.File]::ReadAllBytes` 读取文件头 |
| 阶段 1 的 Word COM 转换/中文路径处理问题 | 使用 python-docx 解析已转换 docx；阶段 2 用 Word COM 提取 `实训2.doc` 文本到 `_work/` |
| `git init` stderr 警告在 `$ErrorActionPreference='Stop'` 下被当作终止错误 | 改用 `Continue` 并检查 `$LASTEXITCODE` |
| 系统 PATH 无 `mvn`；曾误用不存在的 Maven 路径 | 使用 `C:\Users\Oct-2\.m2\wrapper\dists\apache-maven-3.9.16-bin\5grr65jo27hi51sujmtcldfovl\apache-maven-3.9.16\bin\mvn.cmd`；日志写入 `_work/` 并检查退出码 |
| 数组版首轮 `mvn test`：3 个新增测试断言未通过 | 逐项核对测试期望与实际提示/行为，修正后重跑；最终 134 个测试全部通过（见 `progress.md`） |

## 后续阶段待办（滚动更新）

- 每个阶段开始前：先完整提取对应指导书并逐条列出验收点，再更新本计划、`findings.md` 与 `progress.md`，不要凭阶段名称推测内容。
- 阶段 3（待用户提供《实训3》）：集合优化与泛型应用；在现有 `BookManager`/`UserManager` 基础上按指导书演进，保留 134 个测试作为回归基线。
- 阶段 4：异常处理与系统健壮性；阶段 5：多线程与并发处理；阶段 6：整合、界面优化、Word 报告、5–8 分钟 MP4、`v1.0.0` 与 ZIP 发布。
