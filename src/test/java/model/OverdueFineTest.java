package model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("逾期与罚款：边界、各分类日费率与未借出场景")
class OverdueFineTest {

    private static final Date BORROW = TestSupport.date(2026, 3, 1, 10, 0);

    private static Book borrowedBook(String id, BookCategory category, User user) {
        Book book = new Book(id, "测试图书", "测试作者", "", category);
        assertTrue(book.borrow(user, BORROW), "前置条件：借阅应成功");
        return book;
    }

    @Test
    @DisplayName("教材学生：应还日当天不逾期，超时 1 分钟按 1 天计 0.30 元")
    void notOverdueAtDueDateAndOneMinuteLate() {
        Book book = borrowedBook("B001", BookCategory.TEXTBOOK, new Student("S001", "张三", "2026001"));
        Date due = book.getDueDate();

        assertFalse(book.isOverdue(due));
        assertEquals(0, book.getOverdueDays(due));
        assertEquals(0.0, book.calculateFine(due), 1e-9);

        Date oneMinuteBefore = TestSupport.plusMinutes(due, -1);
        assertFalse(book.isOverdue(oneMinuteBefore));
        assertEquals(0, book.getOverdueDays(oneMinuteBefore));
        assertEquals(0.0, book.calculateFine(oneMinuteBefore), 1e-9);

        Date oneMinuteAfter = TestSupport.plusMinutes(due, 1);
        assertTrue(book.isOverdue(oneMinuteAfter));
        assertEquals(1, book.getOverdueDays(oneMinuteAfter));
        assertEquals(0.30, book.calculateFine(oneMinuteAfter), 1e-9);
    }

    @Test
    @DisplayName("逾期不足 1 天按 1 天计，整天按整天计，超出部分进位")
    void overdueDaysRoundUpByCalendarDay() {
        Book book = borrowedBook("B002", BookCategory.TEXTBOOK, new Student("S002", "李四", "2026002"));
        Date due = book.getDueDate();

        Date plus24h = TestSupport.plusHours(due, 24);
        assertEquals(1, book.getOverdueDays(plus24h));
        assertEquals(0.30, book.calculateFine(plus24h), 1e-9);

        Date plus24h1min = TestSupport.plusMinutes(plus24h, 1);
        assertEquals(2, book.getOverdueDays(plus24h1min));
        assertEquals(0.60, book.calculateFine(plus24h1min), 1e-9);

        Date plus10days = TestSupport.plusHours(due, 24 * 10);
        assertEquals(10, book.getOverdueDays(plus10days));
        assertEquals(3.00, book.calculateFine(plus10days), 1e-9);
    }

    @Test
    @DisplayName("参考书教师：日费率 1.0 元")
    void referenceBookFineRate() {
        Book book = borrowedBook("B003", BookCategory.REFERENCE_BOOK, new Teacher("T001", "李老师", "JS0001"));
        Date due = book.getDueDate();

        assertEquals(0.0, book.calculateFine(due), 1e-9);
        assertEquals(1.0, book.calculateFine(TestSupport.plusHours(due, 1)), 1e-9);
        assertEquals(1, book.getOverdueDays(TestSupport.plusHours(due, 1)));
        assertEquals(3.0, book.calculateFine(TestSupport.plusHours(due, 24 * 3)), 1e-9);
    }

    @Test
    @DisplayName("小说学生：日费率 0.5 元，7 天罚款 3.50 元")
    void fictionFineRate() {
        Book book = borrowedBook("B004", BookCategory.FICTION, new Student("S003", "王五", "2026003"));
        Date late = TestSupport.plusHours(book.getDueDate(), 24 * 7);

        assertEquals(7, book.getOverdueDays(late));
        assertEquals(3.50, book.calculateFine(late), 1e-9);
    }

    @Test
    @DisplayName("期刊教师：日费率 0.8 元，7 天罚款 5.60 元")
    void periodicalFineRate() {
        Book book = borrowedBook("B005", BookCategory.PERIODICAL, new Teacher("T002", "赵老师", "JS0002"));
        Date due = book.getDueDate();

        assertEquals(TestSupport.plusDays(BORROW, 60), due, "期刊教师借期 60 天");
        Date late = TestSupport.plusHours(due, 24 * 7);
        assertEquals(7, book.getOverdueDays(late));
        assertEquals(5.60, book.calculateFine(late), 1e-9);
    }

    @Test
    @DisplayName("未指定分类：使用默认日费率 0.5 元")
    void nullCategoryFineRate() {
        Book book = borrowedBook("B006", null, new Student("S004", "赵六", "2026004"));
        Date late = TestSupport.plusHours(book.getDueDate(), 24 * 4);

        assertEquals(4, book.getOverdueDays(late));
        assertEquals(2.00, book.calculateFine(late), 1e-9);
    }

    @Test
    @DisplayName("未借出的图书不存在逾期与罚款")
    void unborrowedBookHasNoFine() {
        Book book = new Book("B007", "在馆图书", "作者", "", BookCategory.TEXTBOOK);
        Date farFuture = TestSupport.date(2030, 1, 1, 0, 0);

        assertFalse(book.isOverdue(farFuture));
        assertEquals(0, book.getOverdueDays(farFuture));
        assertEquals(0.0, book.calculateFine(farFuture), 1e-9);
    }

    @Test
    @DisplayName("currentDate 为 null 时按未逾期处理，返回 0 / false / 0.0")
    void nullDateIsTreatedAsNoOverdue() {
        Book book = borrowedBook("B008", BookCategory.TEXTBOOK, new Student("S005", "钱七", "2026005"));

        assertFalse(book.isOverdue(null));
        assertEquals(0, book.getOverdueDays(null));
        assertEquals(0.0, book.calculateFine(null), 1e-9);
    }

    @Test
    @DisplayName("归还后不再计算逾期与罚款")
    void returnedBookHasNoFine() {
        Book book = borrowedBook("B009", BookCategory.TEXTBOOK, new Student("S006", "孙八", "2026006"));
        Date late = TestSupport.plusHours(book.getDueDate(), 24 * 12);

        assertEquals(12, book.getOverdueDays(late));
        assertTrue(book.isOverdue(late));
        assertTrue(book.returnItem(late));

        assertFalse(book.isOverdue(late));
        assertEquals(0, book.getOverdueDays(late));
        assertEquals(0.0, book.calculateFine(late), 1e-9);
    }

    @Test
    @DisplayName("金额按两位小数四舍五入输出")
    void fineIsRoundedToTwoDecimals() {
        Book book = borrowedBook("B010", BookCategory.TEXTBOOK, new Student("S007", "周九", "2026007"));
        Date late = TestSupport.plusHours(book.getDueDate(), 24 * 3);

        double fine = book.calculateFine(late);

        assertEquals(0.90, fine, 1e-9);
        assertEquals(0.90, Math.round(fine * 100.0) / 100.0, 1e-9);
    }
}

