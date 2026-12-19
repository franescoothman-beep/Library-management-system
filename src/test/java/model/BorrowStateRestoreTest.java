package model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("借阅状态恢复：数据层重建借阅信息而不重新计算日期")
class BorrowStateRestoreTest {

    private static final Date BORROW = TestSupport.date(2026, 3, 1, 10, 0);
    private static final Date DUE = TestSupport.date(2026, 4, 30, 10, 0);

    private static Book newBook() {
        return new Book("B001", "测试图书", "测试作者", "9780000000000", BookCategory.TEXTBOOK);
    }

    @Test
    @DisplayName("恢复借阅状态：保留原始日期、设为借出，并可在归还时同步已绑定用户的计数")
    void restoreBorrowedStateAndBindBorrower() {
        Student student = new Student("S001", "张三", "2026001");
        Book book = newBook();
        Date borrowCopy = new Date(BORROW.getTime());
        Date dueCopy = new Date(DUE.getTime());

        book.restoreBorrowState("S001", borrowCopy, dueCopy, student);

        assertFalse(book.isAvailable());
        assertEquals("S001", book.getBorrowerId());
        assertEquals(BORROW, book.getBorrowDate());
        assertEquals(DUE, book.getDueDate());
        // 构造后修改外部日期、或修改 getter 返回的日期，都不应影响内部状态
        borrowCopy.setTime(0L);
        dueCopy.setTime(0L);
        assertEquals(BORROW, book.getBorrowDate());
        assertEquals(DUE, book.getDueDate());
        book.getDueDate().setTime(0L);
        assertEquals(DUE, book.getDueDate());

        // service 加载时会根据借出图书重建用户计数；归还后应同步减少
        assertTrue(student.borrowItem());
        assertEquals(1, student.getBorrowedCount());
        assertTrue(book.returnItem(TestSupport.date(2026, 5, 10, 10, 0)));
        assertEquals(0, student.getBorrowedCount());
        assertTrue(book.isAvailable());
    }

    @Test
    @DisplayName("borrowerId 为 null 或空白时清空借阅状态并恢复在馆可借")
    void restoreWithoutBorrowerClearsState() {
        Student student = new Student("S001", "张三", "2026001");
        Book book = newBook();
        assertTrue(book.borrow(student, BORROW));
        assertEquals(1, student.getBorrowedCount());

        book.restoreBorrowState(null, BORROW, DUE, student);

        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getBorrowDate());
        assertNull(book.getDueDate());
        // 恢复/清空方法本身不调整用户计数，避免与 service 的统一重建重复
        assertEquals(1, student.getBorrowedCount());

        assertTrue(book.borrow(student, BORROW));
        book.restoreBorrowState("   ", BORROW, DUE, student);
        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
    }

    @Test
    @DisplayName("存在借阅者但缺少借出日期或应还日期时拒绝恢复，且不留下半恢复状态")
    void restoreRequiresBothDates() {
        Book book = newBook();

        assertThrows(IllegalArgumentException.class,
                () -> book.restoreBorrowState("S001", null, DUE, null));
        assertThrows(IllegalArgumentException.class,
                () -> book.restoreBorrowState("S001", BORROW, null, null));

        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getBorrowDate());
        assertNull(book.getDueDate());
    }

    @Test
    @DisplayName("借阅者引用与 borrowerId 不一致时拒绝恢复")
    void restoreRejectsMismatchedBorrowerReference() {
        Teacher teacher = new Teacher("T001", "李老师", "JS0001");
        Book book = newBook();

        assertThrows(IllegalArgumentException.class,
                () -> book.restoreBorrowState("S001", BORROW, DUE, teacher));

        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
    }

    @Test
    @DisplayName("resetBorrowedCount 清除派生计数，供 service 加载时统一重建")
    void resetBorrowedCountClearsDerivedCount() {
        Student student = new Student("S001", "张三", "2026001");
        assertTrue(student.borrowItem());
        assertTrue(student.borrowItem());
        assertEquals(2, student.getBorrowedCount());

        student.resetBorrowedCount();
        assertEquals(0, student.getBorrowedCount());

        student.resetBorrowedCount();
        assertEquals(0, student.getBorrowedCount());
    }
}
