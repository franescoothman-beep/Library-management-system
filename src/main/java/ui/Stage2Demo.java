package ui;

import model.Book;
import model.User;
import repository.JsonFileLibraryRepository;
import service.LibraryService;
import service.SampleData;

import java.io.FileDescriptor;
import java.io.FileOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

/**
 * 阶段2演示（ui 层）：通过 service 操作、由 repository 持久化，
 * 并重新构造 repository + service 模拟程序重启，验证借阅状态与用户计数可恢复。
 *
 * <p>用法：{@code java -jar library-0.2.0-stage2.jar [数据目录]}，
 * 数据目录默认为当前目录下的 {@code data}。</p>
 */
public class Stage2Demo {

    private static final String DATE_PATTERN = "yyyy-MM-dd HH:mm:ss";

    public static void main(String[] args) {
        PrintStream out = new PrintStream(new FileOutputStream(FileDescriptor.out), true, StandardCharsets.UTF_8);
        Path dataDir = args.length > 0 ? Paths.get(args[0]) : Paths.get("data");
        out.println("================ 图书馆管理系统 · 阶段2：数据存储演示 ================");
        out.println("数据目录：" + dataDir.toAbsolutePath().normalize());
        try {
            JsonFileLibraryRepository repository = new JsonFileLibraryRepository(dataDir);
            LibraryService service = new LibraryService(repository);
            if (SampleData.initializeIfEmpty(service)) {
                out.println("首次运行：已生成种子数据（3 个用户、4 本图书）并写入数据文件。");
            } else {
                out.println("检测到已有数据：已从数据文件恢复馆藏。");
            }
            printSummary(out, service);
            out.println("数据文件：" + repository.getDataFile());
            out.println("备份文件：" + repository.getBackupFile());

            Date borrowDate = parse("2026-03-01 10:00:00");
            out.println("\n---- 1. 借阅（ui → service → repository 自动落盘）----");
            boolean studentBorrowed = service.borrowBook("S001", "B001", borrowDate);
            out.println("学生 S001 借阅 B001（教材）：" + studentBorrowed
                    + "，应还日期 " + format(service.findBookById("B001").map(Book::getDueDate).orElse(null)));
            boolean studentReference = service.borrowBook("S001", "B002", borrowDate);
            out.println("学生 S001 借阅 B002（参考书）：" + studentReference + "（预期 false：学生不能借参考书）");
            boolean teacherBorrowed = service.borrowBook("T001", "B002", borrowDate);
            out.println("教师 T001 借阅 B002（参考书）：" + teacherBorrowed
                    + "，应还日期 " + format(service.findBookById("B002").map(Book::getDueDate).orElse(null)));
            printSummary(out, service);

            out.println("\n---- 2. 模拟重启：新建 repository 与 service，仅从文件恢复 ----");
            LibraryService restarted = new LibraryService(new JsonFileLibraryRepository(dataDir));
            printSummary(out, restarted);
            Date checkDate = parse("2026-05-10 10:00:00");
            out.println("按 2026-05-10 10:00:00 检查恢复后的借阅状态：");
            for (String id : new String[]{"B001", "B002"}) {
                restarted.findBookById(id).ifPresent(book -> {
                    if (book.getBorrowerId() != null) {
                        out.println("  " + id + " | 借阅者 " + book.getBorrowerId()
                                + " | 借出 " + format(book.getBorrowDate())
                                + " | 应还 " + format(book.getDueDate())
                                + " | 逾期 " + book.getOverdueDays(checkDate) + " 天"
                                + " | 罚款 " + String.format(Locale.ROOT, "%.2f", book.calculateFine(checkDate)) + " 元");
                    }
                });
            }

            out.println("\n---- 3. 归还并再次模拟重启 ----");
            for (String id : new String[]{"B001", "B002"}) {
                boolean borrowed = restarted.findBookById(id)
                        .map(book -> book.getBorrowerId() != null)
                        .orElse(false);
                if (borrowed) {
                    out.println("归还 " + id + "：" + restarted.returnBook(id, checkDate));
                } else {
                    out.println(id + " 当前未借出，跳过归还。");
                }
            }
            LibraryService afterReturn = new LibraryService(new JsonFileLibraryRepository(dataDir));
            out.println("再次新建 service 从文件恢复：");
            printSummary(out, afterReturn);
            out.println("\n阶段2 演示完成：借阅状态、应还日期与用户借阅数量均可跨实例恢复。");
        } catch (RuntimeException e) {
            out.println("运行失败：" + e.getMessage());
            e.printStackTrace(out);
            System.exit(1);
        }
    }

    private static void printSummary(PrintStream out, LibraryService service) {
        out.println("当前馆藏（" + service.getBooks().size() + " 本）：");
        for (Book book : service.getBooks()) {
            out.println("  " + book.getDetails());
        }
        out.println("当前用户（" + service.getUsers().size() + " 人）：");
        for (User user : service.getUsers()) {
            out.println("  " + user.getInfo());
        }
    }

    private static Date parse(String text) {
        try {
            return new SimpleDateFormat(DATE_PATTERN).parse(text);
        } catch (ParseException e) {
            throw new IllegalArgumentException("日期格式错误：" + text, e);
        }
    }

    private static String format(Date date) {
        return date == null ? "—" : new SimpleDateFormat(DATE_PATTERN).format(date);
    }
}
