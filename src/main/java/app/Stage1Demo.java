package app;

import model.Book;
import model.BookCategory;
import model.Librarian;
import model.LibraryItem;
import model.Student;
import model.Teacher;
import model.User;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;

/**
 * 实训1·阶段1 演示程序：验证面向对象基础框架中的继承、封装、多态与借还罚款规则。
 *
 * <p>运行方式：{@code mvn -q package} 后执行
 * {@code java -jar target/library-0.1.0-stage1.jar}。</p>
 *
 * <p>演示使用固定日期，保证每次运行结果一致。</p>
 */
public class Stage1Demo {

    private static final String LINE = "============================================================";
    private static final String SEPARATOR = "------------------------------------------------------------";

    public static void main(String[] args) throws Exception {
        // 显式以 UTF-8 输出，避免 Windows 默认代码页导致中文乱码
        System.setOut(new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8));

        System.out.println(LINE);
        System.out.println("            简易图书馆管理系统 · 阶段1：基础框架演示");
        System.out.println(LINE);

        section("1. 创建用户（User 抽象类 + Student / Teacher / Librarian 子类）");
        Student student = new Student("S001", "张三", "2026001");
        Teacher teacher = new Teacher("T001", "李老师", "JS0001");
        Librarian librarian = new Librarian("L001", "王老师", "GY0001");
        System.out.println("  " + student.getInfo());
        System.out.println("  " + teacher.getInfo());
        System.out.println("  " + librarian.getInfo());
        System.out.println("  → 多态：以 User 引用统一调用抽象方法 getUserType()/canBorrow()/getBorrowLimit()");
        User[] users = {student, teacher, librarian};
        for (User user : users) {
            System.out.printf("    %-4s | 类型=%-9s | 可借=%-5s | 借阅上限=%d%n",
                    user.getName(), user.getUserType(), user.canBorrow(), user.getBorrowLimit());
        }

        section("2. 创建图书（Book 继承 LibraryItem，并实现 IBorrowable / IReturnable）");
        Book javaBook = new Book("B001", "Java编程思想", "Bruce Eckel", "9787111213826", BookCategory.TEXTBOOK);
        javaBook.setPageCount(880);
        Book algorithmBook = new Book("B002", "算法导论", "Thomas H. Cormen", "9787111407010", BookCategory.REFERENCE_BOOK);
        algorithmBook.setPageCount(780);
        Book threeBody = new Book("B003", "三体", "刘慈欣", "9787536692930", BookCategory.FICTION);
        threeBody.setPageCount(302);
        Book journal = new Book("B004", "计算机学报（2026年第3期）", "中国计算机学会", "ISSN 0254-4164", BookCategory.PERIODICAL);
        journal.setPageCount(180);
        LibraryItem[] items = {javaBook, algorithmBook, threeBody, journal};
        for (LibraryItem item : items) {
            System.out.println("  " + item.getDetails());
        }
        System.out.println("  → 多态：以 LibraryItem 引用调用 getType()/getDetails()，具体输出由 Book 决定");
        System.out.println("  → 当前图书馆物品对象总数 totalItems = " + LibraryItem.getTotalItems());

        section("3. 借阅规则演示（固定借阅日期：2026-03-01 10:00）");
        Date borrowDate = date(2026, 3, 1, 10, 0);
        System.out.println("  借阅日期：" + formatDate(borrowDate));
        System.out.println();

        System.out.println("  [3.1] 学生张三借教材《Java编程思想》（教材·学生借期 60 天）");
        boolean studentBorrow = javaBook.borrow(student, borrowDate);
        System.out.printf("    borrow(...) = %s，应还日期：%s，学生已借：%d/%d%n",
                studentBorrow, formatDate(javaBook.getDueDate()), student.getBorrowedCount(), student.getBorrowLimit());
        System.out.println("    " + javaBook.getDetails());
        System.out.println();

        System.out.println("  [3.2] 学生张三尝试借参考书《算法导论》（学生不可借参考书）");
        System.out.printf("    canBorrow(student) = %s，borrow(...) = %s，图书仍在馆可借：%s，学生已借仍为：%d%n",
                algorithmBook.canBorrow(student), algorithmBook.borrow(student, borrowDate),
                algorithmBook.isAvailable(), student.getBorrowedCount());
        System.out.println();

        System.out.println("  [3.3] 教师李老师借参考书《算法导论》（参考书·教师借期 30 天）");
        boolean teacherRef = algorithmBook.borrow(teacher, borrowDate);
        System.out.printf("    borrow(...) = %s，应还日期：%s，教师已借：%d/%d%n",
                teacherRef, formatDate(algorithmBook.getDueDate()), teacher.getBorrowedCount(), teacher.getBorrowLimit());
        System.out.println();

        System.out.println("  [3.4] 学生张三借小说《三体》（小说·统一借期 30 天）");
        boolean studentFiction = threeBody.borrow(student, borrowDate);
        System.out.printf("    borrow(...) = %s，应还日期：%s，学生已借：%d/%d%n",
                studentFiction, formatDate(threeBody.getDueDate()), student.getBorrowedCount(), student.getBorrowLimit());
        System.out.println();

        System.out.println("  [3.5] 教师李老师借期刊《计算机学报》（期刊·教师借期 60 天）");
        boolean teacherJournal = journal.borrow(teacher, borrowDate);
        System.out.printf("    borrow(...) = %s，应还日期：%s，教师已借：%d/%d%n",
                teacherJournal, formatDate(journal.getDueDate()), teacher.getBorrowedCount(), teacher.getBorrowLimit());
        System.out.println();

        System.out.println("  [3.6] 同一本书重复借阅：《Java编程思想》已被借出，再次借阅应失败");
        System.out.printf("    学生张三再次借阅 = %s，教师李老师尝试借阅 = %s，借阅者仍为：%s%n",
                javaBook.borrow(student, borrowDate), javaBook.borrow(teacher, borrowDate), javaBook.getBorrowerId());
        System.out.println();

        System.out.println("  [3.7] 图书管理员王老师尝试借阅《管理学原理》（管理员上限 0，不可借阅）");
        Book management = new Book("B005", "管理学原理", "示例作者", "", BookCategory.FICTION);
        System.out.printf("    canBorrow(librarian) = %s，borrow(...) = %s，图书仍在馆可借：%s，管理员已借：%d/%d%n",
                management.canBorrow(librarian), management.borrow(librarian, borrowDate),
                management.isAvailable(), librarian.getBorrowedCount(), librarian.getBorrowLimit());
        System.out.println();

        System.out.println("  [3.8] 借阅上限：学生李四最多借 5 本，借满后第 6 本应失败");
        Student student2 = new Student("S002", "李四", "2026002");
        Book[] firstFive = {
                management,
                new Book("B101", "高等数学（上册）", "同济大学数学系", "9787040396638", BookCategory.TEXTBOOK),
                new Book("B102", "线性代数", "同济大学数学系", "9787040396614", BookCategory.TEXTBOOK),
                new Book("B103", "概率论与数理统计", "盛骤", "9787040396621", BookCategory.TEXTBOOK),
                new Book("B104", "离散数学", "屈婉玲", "9787040458091", BookCategory.TEXTBOOK)
        };
        for (Book book : firstFive) {
            boolean ok = book.borrow(student2, borrowDate);
            System.out.printf("    借阅 %s《%s》 = %s，李四已借：%d/%d%n",
                    book.getId(), book.getTitle(), ok, student2.getBorrowedCount(), student2.getBorrowLimit());
        }
        Book sixth = new Book("B105", "超额测试图书", "示例作者", "", BookCategory.FICTION);
        boolean sixthOk = sixth.borrow(student2, borrowDate);
        System.out.printf("    借阅第 6 本 %s《%s》 = %s，李四已借：%d/%d，canBorrow = %s，该书仍在馆可借：%s%n",
                sixth.getId(), sixth.getTitle(), sixthOk, student2.getBorrowedCount(), student2.getBorrowLimit(),
                student2.canBorrow(), sixth.isAvailable());

        section("4. 逾期与罚款计算（模拟当前日期：2026-05-10 10:00）");
        Date currentDate = date(2026, 5, 10, 10, 0);
        System.out.println("  当前日期：" + formatDate(currentDate));
        System.out.println("  规则：教材 0.3 元/天、参考书 1.0 元/天、小说 0.5 元/天、期刊 0.8 元/天；超过应还日期不足 1 天按 1 天计。");
        System.out.println();
        Book[] lentBooks = {javaBook, algorithmBook, threeBody, journal};
        for (Book book : lentBooks) {
            System.out.printf("    %s《%s》[%s]：借阅者=%s，应还=%s，是否逾期=%-5s，逾期天数=%2d，罚款=%.2f 元%n",
                    book.getId(), book.getTitle(), book.getCategory().getDisplayName(), book.getBorrowerId(),
                    formatDate(book.getDueDate()), book.isOverdue(currentDate),
                    book.getOverdueDays(currentDate), book.calculateFine(currentDate));
        }
        System.out.println();
        System.out.println("  管理员王老师处理罚款（Librarian.processFine(user, item, currentDate)）：");
        System.out.printf("    学生张三《Java编程思想》：应缴 %.2f 元%n", librarian.processFine(student, javaBook, currentDate));
        System.out.printf("    教师李老师《算法导论》：应缴 %.2f 元%n", librarian.processFine(teacher, algorithmBook, currentDate));
        System.out.printf("    学生张三《三体》：应缴 %.2f 元%n", librarian.processFine(student, threeBody, currentDate));
        System.out.printf("    教师李老师《计算机学报》：应缴 %.2f 元%n", librarian.processFine(teacher, journal, currentDate));

        section("5. 归还图书（归还日期：2026-05-10 10:00）");
        System.out.println("  [5.1] 学生张三归还《Java编程思想》");
        boolean returned = javaBook.returnItem(currentDate);
        System.out.printf("    returnItem(...) = %s，是否在馆可借=%s，借阅者=%s，应还日期=%s%n",
                returned, javaBook.isAvailable(), javaBook.getBorrowerId(), formatDate(javaBook.getDueDate()));
        System.out.printf("    学生张三已借数量同步减少为：%d/%d；归还后再计算罚款：%.2f 元%n",
                student.getBorrowedCount(), student.getBorrowLimit(), librarian.processFine(student, javaBook, currentDate));
        System.out.printf("    重复归还：returnItem(...) = %s（借阅数量保持 %d）%n",
                javaBook.returnItem(currentDate), student.getBorrowedCount());
        System.out.println();
        System.out.println("  [5.2] 教师李老师归还《算法导论》《计算机学报》，学生张三归还《三体》");
        System.out.printf("    归还《算法导论》 = %s，教师已借：%d/%d%n",
                algorithmBook.returnItem(currentDate), teacher.getBorrowedCount(), teacher.getBorrowLimit());
        System.out.printf("    归还《三体》 = %s，学生已借：%d/%d%n",
                threeBody.returnItem(currentDate), student.getBorrowedCount(), student.getBorrowLimit());
        System.out.printf("    归还《计算机学报》 = %s，教师已借：%d/%d%n",
                journal.returnItem(currentDate), teacher.getBorrowedCount(), teacher.getBorrowLimit());
        System.out.println("  → 归还后四本图书均可重新借阅：" + javaBook.isAvailable() + " / " + algorithmBook.isAvailable()
                + " / " + threeBody.isAvailable() + " / " + journal.isAvailable());

        section("6. 管理员维护馆藏（阶段1 使用内存集合保存）");
        librarian.addBook(javaBook);
        librarian.addBook(algorithmBook);
        librarian.addBook(threeBody);
        librarian.addBook(javaBook); // 重复 ID 被忽略
        librarian.addBook(null);     // null 被忽略
        System.out.println("    加入 B001 / B002 / B003（重复的 B001 与 null 被忽略）后，管理数量 = "
                + librarian.getManagedBooks().size());
        Book found = librarian.findBook("B002");
        System.out.println("    按 ID 查找 B002：" + (found == null ? "未找到" : found.getTitle()));
        librarian.removeBook("B002");
        System.out.println("    移除 B002 后，管理数量 = " + librarian.getManagedBooks().size()
                + "，再次查找 B002 = " + librarian.findBook("B002"));

        section("7. 演示汇总");
        System.out.println("  创建的用户数：" + (users.length + 1) + "（学生 2 名、教师 1 名、管理员 1 名，共 4 个对象）");
        System.out.println("  创建的图书馆物品总数 totalItems = " + LibraryItem.getTotalItems());
        System.out.println("  验证内容：继承、封装、抽象类、接口、多态、枚举、借期规则、借阅上限、逾期天数、罚款与归还同步。");
        System.out.println("  说明：本阶段数据仅保存在内存中；数据持久化、集合框架、异常体系与并发将在后续阶段迭代。");
        System.out.println(LINE);
        System.out.println("  阶段1 基础框架演示完成");
        System.out.println(LINE);
    }

    private static void section(String title) {
        System.out.println();
        System.out.println(SEPARATOR);
        System.out.println(title);
        System.out.println(SEPARATOR);
    }

    /** 构造本地时区指定年月日时分（秒、毫秒为 0）的日期，月份从 1 开始。 */
    private static Date date(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTime();
    }

    private static String formatDate(Date date) {
        if (date == null) {
            return "—";
        }
        return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
    }
}

