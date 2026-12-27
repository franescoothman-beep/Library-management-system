package model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Calendar;
import java.util.Date;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 阶段 6 借阅历史值对象测试：构造校验、防御副本、归还与状态。
 */
class BorrowRecordTest {

    private static Date date(int year, int month, int day) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.set(year, month - 1, day, 10, 0, 0);
        return calendar.getTime();
    }

    private static BorrowRecord newRecord() {
        return new BorrowRecord(1L, "B001", "Java编程思想", "S001", "王小明",
                date(2026, 1, 1), date(2099, 1, 10));
    }

    @Test
    @DisplayName("构造后字段完整，日期 getter 返回防御副本")
    void constructorCopiesDates() {
        Date borrow = date(2026, 1, 1);
        Date due = date(2026, 1, 10);
        BorrowRecord record = new BorrowRecord(7L, "B001", "Java编程思想", "S001", "王小明", borrow, due);

        assertEquals(7L, record.getRecordId());
        assertEquals("B001", record.getBookId());
        assertEquals("Java编程思想", record.getBookTitle());
        assertEquals("S001", record.getUserId());
        assertEquals("王小明", record.getUserName());
        assertEquals(borrow, record.getBorrowDate());
        assertEquals(due, record.getDueDate());
        assertNull(record.getReturnDate());
        assertFalse(record.isReturned());
        assertNotSame(borrow, record.getBorrowDate());
        assertNotSame(due, record.getDueDate());
        borrow.setTime(0L);
        due.setTime(0L);
        assertEquals(date(2026, 1, 1), record.getBorrowDate());
        assertEquals(date(2026, 1, 10), record.getDueDate());
    }

    @Test
    @DisplayName("构造校验：编号、必填文本、日期非法时抛出 IllegalArgumentException")
    void constructorRejectsInvalidArguments() {
        Date borrow = date(2026, 1, 1);
        Date due = date(2026, 1, 10);
        assertThrows(IllegalArgumentException.class, () ->
                new BorrowRecord(0L, "B001", "书名", "S001", "王小明", borrow, due));
        assertThrows(IllegalArgumentException.class, () ->
                new BorrowRecord(1L, " ", "书名", "S001", "王小明", borrow, due));
        assertThrows(IllegalArgumentException.class, () ->
                new BorrowRecord(1L, "B001", null, "S001", "王小明", borrow, due));
        assertThrows(IllegalArgumentException.class, () ->
                new BorrowRecord(1L, "B001", "书名", "", "王小明", borrow, due));
        assertThrows(IllegalArgumentException.class, () ->
                new BorrowRecord(1L, "B001", "书名", "S001", "王小明", null, due));
        assertThrows(IllegalArgumentException.class, () ->
                new BorrowRecord(1L, "B001", "书名", "S001", "王小明", borrow, null));
    }

    @Test
    @DisplayName("归还写入归还时间副本，状态变为已归还，不能重复归还")
    void markReturnedOnce() {
        BorrowRecord record = newRecord();
        Date returnedAt = date(2026, 1, 5);
        record.markReturned(returnedAt);

        assertTrue(record.isReturned());
        assertEquals(returnedAt, record.getReturnDate());
        assertEquals("已归还", record.getStatus());
        returnedAt.setTime(0L);
        assertEquals(date(2026, 1, 5), record.getReturnDate());
        assertThrows(IllegalStateException.class, () -> record.markReturned(date(2026, 1, 6)));
        assertThrows(IllegalArgumentException.class, () -> record.markReturned(null));
    }

    @Test
    @DisplayName("逾期归还与借阅中（已逾期）状态计算正确")
    void reportsOverdueStates() {
        BorrowRecord overdueReturn = newRecord();
        overdueReturn.markReturned(date(2099, 2, 15));
        assertEquals("逾期归还", overdueReturn.getStatus());

        BorrowRecord overdueActive = new BorrowRecord(2L, "B002", "算法导论", "S002", "李小红",
                date(2020, 1, 1), date(2020, 1, 10));
        assertEquals("借阅中（已逾期）", overdueActive.getStatus());

        BorrowRecord active = newRecord();
        assertEquals("借阅中", active.getStatus());
    }
}
