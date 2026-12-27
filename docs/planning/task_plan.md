# 任务计划：图书管理系统分阶段实训

> 最后更新：2026-12-27
>
> 当前目标：**实训5（多线程与并发处理）已完成，已提交、推送并创建 `stage5-concurrency` 标签**。下一阶段以用户上传的《实训6》指导书为准。
> 工作目录：`D:\Oct-2\Desktop\图书管理系统\Library-management-system`

## 1. 总目标

按指导书分阶段完成 Java 图书管理系统实训：每个阶段先读取并核对指导书，再实现、测试、构建、演示、更新文档并提交 Git；最终形成可运行 JAR、源码、测试、阶段说明与课程报告/演示材料。用户已明确要求“按阶段执行”。

## 2. 当前状态（阶段 5）

- 版本：`0.5.0-stage5`；可执行 JAR：`target/library-0.5.0-stage5.jar`，53,449 字节。
- 测试：`mvn -B clean verify` → **155 个测试，0 failures、0 errors、0 skipped，BUILD SUCCESS**（阶段 4 基线 148，阶段 5 净增 7）。
- 阶段 5 指导书：《实训5.doc》，主题“添加多线程支持，模拟并发访问”；要求 `BorrowThread`、`SafeBorrowThread`、`ThreadSafetyComparison` 三个类。
- 核心实现：`thread.BorrowThread` 用随机初始休眠（0–100 ms）+ 400 ms 处理窗口分离“检查可借”和“修改状态”，无锁，3 个线程可同时借成功；`thread.SafeBorrowThread` 以共享 `Book` 实例为锁，`synchronized (book)` 覆盖 `isAvailable()` 检查和 `book.borrow(user, new Date())` 修改，恰好 1 个线程成功；`thread.ThreadSafetyComparison` 独立 `main` 运行两组各 3 线程、`join` 第一组后休眠 1000 ms，输出问题说明、解决方案与结论。
- 演示：独立入口连续 3 次运行，全部 exit 0、stderr 0 字节；不安全成功人数 3，安全成功人数 1；日志在 `_work/demos/stage5-comparison-run{1,2,3}-{output,error}.txt`（`_work` 不提交）。
- 主系统边界：`BookManager`/`UserManager`/`LibraryService`/`Menu` 未改造成通用并发容器；主控制台仍按单线程使用。`thread` 包仅依赖 `model`，不破坏轻量三层约束。
- Git：阶段 5 代码与测试提交 `33004c4`（`feat: implement stage 5 multithreading and concurrency`）；阶段 5 文档单独提交（即 `stage5-concurrency` 附注标签所指提交）；`main` 与标签已推送，`git ls-remote` 核验远端一致，工作树干净。

## 3. 阶段 5 验收清单

- [x] 先读取《实训5.doc》，核对实验内容、三个必需类与验收要求（正文+表格）。
- [x] `BorrowThread extends Thread`，公有构造 `(String name, Book book, User user)`；随机休眠模拟延迟、开始提示、检查与修改分离、输出成功/失败；3 线程同时借同一本书可复现多人成功。
- [x] `SafeBorrowThread extends Thread`，构造签名一致；以共享 `Book` 实例为锁，`synchronized` 覆盖检查与修改；3 线程并发仅 1 人成功，图书状态、借阅者、日期、数量一致。
- [x] `ThreadSafetyComparison` 独立 `main`；两组各 3 线程，第一组全部结束后等待 1000 ms 再运行第二组；输出两组结果、问题说明、解决方案说明、对比结论。
- [x] 原有 148 个测试全部通过；新增 `thread.ThreadSafetyTest` 7 个测试；`mvn -B clean verify` 155 个测试全绿。
- [x] `target/library-0.5.0-stage5.jar` 构建成功（53,449 字节）；`LibrarySystem` 标题更新为“实训5”。
- [x] 独立对比入口连续 3 次验证（3 人成功 vs 1 人成功），日志保存；README 与阶段 5 设计说明更新。
- [x] `docs/项目开发计划.md` 升至 v1.6，阶段 5 WBS、验收、进度表标记完成；`docs/阶段5设计说明.md` 新增。
- [x] `docs/planning/findings.md`、`progress.md` 更新阶段 5 事实与交付记录；提交、推送 `main`、创建并推送 `stage5-concurrency` 标签并核验远端。

## 4. 阶段 5 已完成工作

1. **指导书提取**：Word COM 读取 `实训5.doc`，正文与表格导出到 `_work/stage5_guide.txt`、`_work/stage5_guide_clean.txt` 与 `_work/stage5_table*.txt`；核对到三个类、构造参数、锁对象与两组对比要求。
2. **不安全线程**：`src/main/java/thread/BorrowThread.java`。关键：检查 `book.isAvailable()` 后休眠 400 ms，再直接写 `book.setAvailable(false)`、`book.setBorrowerId(user.getId())` 并增加用户借阅数；故意不调用会重新校验的 `Book.borrow`，只用于复现竞态。
3. **安全线程**：`src/main/java/thread/SafeBorrowThread.java`。关键：在 `synchronized (book)` 内检查并调用 `book.borrow(user, new Date())`；输出在同步块外。
4. **对比入口**：`src/main/java/thread/ThreadSafetyComparison.java`。两组各自新建图书与 3 个 `Student`；统计实际 `borrowedCount>0` 的用户数；输出两组的成功人数、图书是否在馆、各用户已借数量/实际借阅者、问题与解决方案及最终结论。
5. **版本/测试**：`pom.xml` 版本 `0.5.0-stage5`；`app/LibrarySystem.java` 标题与 `LibrarySystemTest` 断言改“实训5”；`thread.ThreadSafetyTest` 7 测试（契约、独立 main、不安全成功人数≥2、安全恰好 1 且借阅记录完整、已借出拒绝、空参拒绝、对比入口输出）。
6. **验证**：`mvn -B clean verify` 155/0/0/0；独立入口 3 次运行均 exit 0、stderr 空、不安全 3 人/安全 1 人。
7. **文档**：`README.md` 升至阶段 5；新增 `docs/阶段5设计说明.md`；`docs/项目开发计划.md` v1.6 阶段 5 已完成。

## 5. 阶段 5 关键决策与经验

- **独立 `thread` 包**：指导书要求独立对比入口与以 `Book` 实例为锁；不修改主业务调用链，避免教学用不安全写操作污染 `BookManager`/`LibraryService`，并保持 `LayeringTest` 通过。
- **稳定复现竞态**：0–100 ms 随机初始休眠 + 400 ms 处理窗口，使 3 个线程都在第一个线程完成修改前通过检查；同时满足“随机休眠模拟网络延迟/业务处理耗时”。若某次未复现，不安全测试只如实提示，不硬编码成功人数。
- **安全路径复用 `Book.borrow`**：锁内调用完整领域方法，借阅者、借出日期、应还日期、数量一起更新；不重复实现借期/上限/参考书规则。
- **锁范围最小化**：只锁共享 `Book` 的检查与修改，输出与统计在锁外；不对整个系统加全局锁。
- **测试用真实线程**：`Thread.start()` + `join(5000)`，同时验证人数、图书状态、借阅记录和打印输出；不能只比较文本。
- **测试经验**：`@Override` 是 `RetentionPolicy.SOURCE`，运行时反射看不到；最初用反射检查导致 1 个失败，已删除该断言。
- **PowerShell 5.1 经验**：`ArgumentList`/`StandardInputEncoding` 不可用，改用 `.Arguments` 与 `.StandardInput.BaseStream`；控制台中文输出需同时用 UTF-8 文件编码/输出编码参数并让 Java 的 `stdout`/`stderr` 使用 UTF-8，否则重定向日志乱码；`u{...}` 不是 PS5 转义。
- **文档边界**：明确说明 `BorrowThread` 的“成功”只是演示竞态写入，不写借阅日期、不能用于真实业务；主系统仍为单线程控制台，不实现线程池/读写锁/原子类/菜单并发改造。

## 6. 已交付阶段摘要

| 阶段 | 版本/标签 | 主题 | 结果 |
| --- | --- | --- | --- |
| 1 | `0.1.0-stage1` / `stage1-basic` | 基础类与借阅规则 | 56 tests |
| 2 | `0.2.0-stage2` / `stage2-storage` | 数组/字符串、JSON 文件存储、恢复 | 87 tests |
| 3 | `0.3.0-stage3` / `stage3-collections` | 集合/泛型/索引、三层重构 | 134 tests |
| 4 | `0.4.0-stage4` / `stage4-exceptions` | 自定义异常与健壮性 | 148 tests，46,685 字节 JAR |
| 5 | `0.5.0-stage5` / `stage5-concurrency` | 多线程与并发对比 | 155 tests，53,449 字节 JAR |

> 各阶段提交哈希、验收与经验详见 `docs/planning/progress.md`、`findings.md` 与各阶段设计说明。

## 7. 下一步

1. 完成阶段 5 收尾：更新 `docs/planning/findings.md`、`progress.md`；检查 `git diff --check`、状态与文件清单；提交代码/测试与文档；推送 `main`；创建并推送 `stage5-concurrency` 标签；用 `git ls-remote` 核验；将哈希补充到阶段 5 文档与进度记录。
2. 向用户汇报阶段 5 完成结果（155 测试、53,449 字节、3 次对比 3 vs 1、标签/提交哈希）。
3. 等待用户提供《实训6.doc》后按阶段 6 指导书执行；不提前假设并发扩展、综合报告或视频的具体要求。当前 155 个测试作为下一阶段回归基线。

## 8. 约束

- 用户要求按阶段执行；不得跳过阶段或提前实现下一阶段内容。
- 保持阶段 1–4 功能与轻量三层依赖；不引入 Spring、数据库或第三方 JSON 库。
- 不提交 `_work/`、`data/`、`target/` 等生成物；`_work` 为证据目录。
- 每阶段完成后更新文档并提交、推送、打附注标签、核验远端。
