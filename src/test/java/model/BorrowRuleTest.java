package model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("借还规则：借期、借阅资格、数量上限与状态同步")
class BorrowRuleTest {

    private static final Date BORROW = TestSupport.date(2026, 3, 1, 10, 0);

    private static Book book(String id, BookCategory category) {
        return new Book(id, "测试图书", "测试作者", "9780000000000", category);
    }

    private static Student student(String id) {
        return new Student(id, "测试学生", "2026" + id);
    }

    private static Teacher teacher(String id) {
        return new Teacher(id, "测试教师", "JS" + id);
    }

    @Test
    @DisplayName("教材：学生借期 60 天，教师借期 90 天")
    void textbookBorrowPeriods() {
        Student student = student("S001");
        Book studentBook = book("B001", BookCategory.TEXTBOOK);

        assertTrue(studentBook.borrow(student, BORROW));
        assertFalse(studentBook.isAvailable());
        assertEquals("S001", studentBook.getBorrowerId());
        assertEquals(BORROW, studentBook.getBorrowDate());
        assertEquals(TestSupport.plusDays(BORROW, 60), studentBook.getDueDate());
        assertEquals(TestSupport.date(2026, 4, 30, 10, 0), studentBook.getDueDate());
        assertEquals(1, student.getBorrowedCount());

        Teacher teacher = teacher("T001");
        Book teacherBook = book("B002", BookCategory.TEXTBOOK);

        assertTrue(teacherBook.borrow(teacher, BORROW));
        assertEquals(TestSupport.plusDays(BORROW, 90), teacherBook.getDueDate());
        assertEquals(TestSupport.date(2026, 5, 30, 10, 0), teacherBook.getDueDate());
        assertEquals(1, teacher.getBorrowedCount());
    }

    @Test
    @DisplayName("参考书：教师可借 30 天，学生不可借")
    void referenceBookRules() {
        Teacher teacher = teacher("T002");
        Book teacherBook = book("B003", BookCategory.REFERENCE_BOOK);

        assertTrue(teacherBook.canBorrow(teacher));
        assertTrue(teacherBook.borrow(teacher, BORROW));
        assertEquals(TestSupport.plusDays(BORROW, 30), teacherBook.getDueDate());
        assertEquals(TestSupport.date(2026, 3, 31, 10, 0), teacherBook.getDueDate());

        Student student = student("S002");
        Book studentBook = book("B004", BookCategory.REFERENCE_BOOK);

        assertFalse(studentBook.canBorrow(student));
        assertFalse(studentBook.borrow(student, BORROW));
        assertTrue(studentBook.isAvailable());
        assertNull(studentBook.getBorrowerId());
        assertNull(studentBook.getBorrowDate());
        assertNull(studentBook.getDueDate());
        assertEquals(0, student.getBorrowedCount());
    }

    @Test
    @DisplayName("小说：学生与教师借期均为 30 天")
    void fictionBorrowPeriods() {
        Student student = student("S003");
        Book studentBook = book("B005", BookCategory.FICTION);
        Teacher teacher = teacher("T003");
        Book teacherBook = book("B006", BookCategory.FICTION);

        assertTrue(studentBook.borrow(student, BORROW));
        assertTrue(teacherBook.borrow(teacher, BORROW));
        assertEquals(TestSupport.plusDays(BORROW, 30), studentBook.getDueDate());
        assertEquals(TestSupport.plusDays(BORROW, 30), teacherBook.getDueDate());
    }

    @Test
    @DisplayName("期刊：学生借期 30 天，教师借期 60 天")
    void periodicalBorrowPeriods() {
        Student student = student("S004");
        Book studentBook = book("B007", BookCategory.PERIODICAL);
        Teacher teacher = teacher("T004");
        Book teacherBook = book("B008", BookCategory.PERIODICAL);

        assertTrue(studentBook.borrow(student, BORROW));
        assertTrue(teacherBook.borrow(teacher, BORROW));
        assertEquals(TestSupport.plusDays(BORROW, 30), studentBook.getDueDate());
        assertEquals(TestSupport.plusDays(BORROW, 60), teacherBook.getDueDate());
    }

    @Test
    @DisplayName("未指定分类：按角色默认借期，学生 30 天，教师 60 天")
    void nullCategoryUsesRoleDefault() {
        Student student = student("S005");
        Book studentBook = book("B009", null);
        Teacher teacher = teacher("T005");
        Book teacherBook = book("B010", null);

        assertTrue(studentBook.borrow(student, BORROW));
        assertTrue(teacherBook.borrow(teacher, BORROW));
        assertEquals(TestSupport.plusDays(BORROW, 30), studentBook.getDueDate());
        assertEquals(TestSupport.plusDays(BORROW, 60), teacherBook.getDueDate());
    }

    @Test
    @DisplayName("已借出的图书不能被其他用户或原借阅者重复借阅")
    void alreadyBorrowedBookCannotBeBorrowedAgain() {
        Student first = student("S006");
        Student second = student("S007");
        Book book = book("B011", BookCategory.FICTION);

        assertTrue(book.borrow(first, BORROW));

        assertFalse(book.canBorrow(second));
        assertFalse(book.borrow(second, BORROW));
        assertFalse(book.borrow(first, BORROW));
        assertEquals("S006", book.getBorrowerId());
        assertEquals(1, first.getBorrowedCount());
        assertEquals(0, second.getBorrowedCount());
        assertFalse(book.isAvailable());
    }

    @Test
    @DisplayName("参数为 null 时借阅失败且不修改任何状态")
    void nullArgumentsFailWithoutSideEffects() {
        Student student = student("S008");
        Book book = book("B012", BookCategory.FICTION);

        assertFalse(book.canBorrow(null));
        assertFalse(book.borrow(null, BORROW));
        assertFalse(book.borrow(student, null));
        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getDueDate());
        assertEquals(0, student.getBorrowedCount());
    }

    @Test
    @DisplayName("图书管理员不可借阅任何图书")
    void librarianCannotBorrow() {
        Librarian librarian = new Librarian("L001", "管理员", "GY0001");

        for (BookCategory category : BookCategory.values()) {
            Book book = book("B-L-" + category.name(), category);
            assertFalse(book.canBorrow(librarian), "管理员不应能借 " + category);
            assertFalse(book.borrow(librarian, BORROW), "管理员不应能借 " + category);
            assertTrue(book.isAvailable());
            assertNull(book.getBorrowerId());
        }
        assertEquals(0, librarian.getBorrowedCount());
    }

    @Test
    @DisplayName("学生借满 5 本后第 6 本失败；归还一本后可继续借")
    void studentLimitIsEnforcedAcrossBooks() {
        Student student = student("S009");
        Book firstBook = null;
        for (int i = 1; i <= Student.MAX_BORROW_LIMIT; i++) {
            Book book = book("B-S-" + i, BookCategory.FICTION);
            assertTrue(book.borrow(student, BORROW), "第 " + i + " 本应借阅成功");
            if (firstBook == null) {
                firstBook = book;
            }
        }
        assertEquals(5, student.getBorrowedCount());
        assertTrue(student.hasReachedBorrowLimit());

        Book sixth = book("B-S-6", BookCategory.FICTION);
        assertFalse(sixth.canBorrow(student));
        assertFalse(sixth.borrow(student, BORROW));
        assertTrue(sixth.isAvailable());
        assertNull(sixth.getBorrowerId());
        assertNull(sixth.getDueDate());
        assertEquals(5, student.getBorrowedCount());

        assertNotNull(firstBook);
        assertTrue(firstBook.returnItem(BORROW));
        assertEquals(4, student.getBorrowedCount());
        assertTrue(sixth.canBorrow(student));
        assertTrue(sixth.borrow(student, BORROW));
        assertEquals(5, student.getBorrowedCount());
        assertFalse(sixth.isAvailable());
    }

    @Test
    @DisplayName("教师借满 10 本后第 11 本失败")
    void teacherLimitIsEnforcedAcrossBooks() {
        Teacher teacher = teacher("T009");
        for (int i = 1; i <= Teacher.MAX_BORROW_LIMIT; i++) {
            Book book = book("B-T-" + i, BookCategory.FICTION);
            assertTrue(book.borrow(teacher, BORROW), "第 " + i + " 本应借阅成功");
        }
        assertEquals(10, teacher.getBorrowedCount());

        Book eleventh = book("B-T-11", BookCategory.FICTION);
        assertFalse(eleventh.canBorrow(teacher));
        assertFalse(eleventh.borrow(teacher, BORROW));
        assertTrue(eleventh.isAvailable());
        assertEquals(10, teacher.getBorrowedCount());
    }

    @Test
    @DisplayName("归还：恢复在馆状态、清空借阅信息并减少用户借阅数量")
    void returnResetsBookAndUserState() {
        Student student = student("S010");
        Book book = book("B013", BookCategory.FICTION);
        assertTrue(book.borrow(student, BORROW));

        Date returnDate = TestSupport.plusDays(BORROW, 10);
        assertTrue(book.returnItem(returnDate));

        assertTrue(book.isAvailable());
        assertNull(book.getBorrowerId());
        assertNull(book.getBorrowDate());
        assertNull(book.getDueDate());
        assertEquals(0, student.getBorrowedCount());
        assertEquals(0, book.getOverdueDays(TestSupport.plusDays(BORROW, 100)));
        assertEquals(0.0, book.calculateFine(TestSupport.plusDays(BORROW, 100)), 1e-9);
        assertTrue(book.canBorrow(student));
        assertTrue(book.getDetails().contains("在馆可借"));
    }

    @Test
    @DisplayName("重复归还与空归还日期均失败，且不影响已借状态")
    void invalidReturnDoesNotChangeState() {
        Student student = student("S011");
        Book book = book("B014", BookCategory.FICTION);

        assertFalse(book.returnItem(BORROW), "未借出的图书不能归还");

        assertTrue(book.borrow(student, BORROW));
        assertFalse(book.returnItem(null), "归还日期为空应失败");
        assertFalse(book.isAvailable());
        assertEquals("S011", book.getBorrowerId());
        assertEquals(1, student.getBorrowedCount());
        assertNotNull(book.getDueDate());

        assertTrue(book.returnItem(BORROW));
        assertFalse(book.returnItem(BORROW), "重复归还应失败");
        assertEquals(0, student.getBorrowedCount());
        assertTrue(book.isAvailable());
    }

    @Test
    @DisplayName("归还后可再次被同一用户或其他用户借阅")
    void returnedBookCanBeBorrowedAgain() {
        Student first = student("S012");
        Student second = student("S013");
        Book book = book("B015", BookCategory.TEXTBOOK);

        assertTrue(book.borrow(first, BORROW));
        assertTrue(book.returnItem(TestSupport.plusDays(BORROW, 3)));
        Date secondBorrow = TestSupport.date(2026, 4, 1, 8, 30);
        assertTrue(book.borrow(second, secondBorrow));

        assertEquals("S013", book.getBorrowerId());
        assertEquals(secondBorrow, book.getBorrowDate());
        assertEquals(TestSupport.plusDays(secondBorrow, 60), book.getDueDate());
        assertEquals(0, first.getBorrowedCount());
        assertEquals(1, second.getBorrowedCount());
    }

    @Test
    @DisplayName("借阅日期入参与应还日期返回值均为防御性拷贝")
    void datesAreDefensivelyCopied() {
        Student student = student("S014");
        Book book = book("B016", BookCategory.TEXTBOOK);
        Date input = new Date(BORROW.getTime());

        assertTrue(book.borrow(student, input));
        Date expectedDue = TestSupport.plusDays(BORROW, 60);
        input.setTime(0);
        assertEquals(BORROW, book.getBorrowDate());
        assertEquals(expectedDue, book.getDueDate());

        Date dueCopy = book.getDueDate();
        Date borrowCopy = book.getBorrowDate();
        dueCopy.setTime(0);
        borrowCopy.setTime(0);
        assertEquals(BORROW, book.getBorrowDate());
        assertEquals(expectedDue, book.getDueDate());
    }

    @Test
    @DisplayName("借出后的详细信息包含借阅者、借出日期与应还日期")
    void detailsAfterBorrow() {
        Student student = student("S015");
        Book book = book("B017", BookCategory.TEXTBOOK);
        assertTrue(book.borrow(student, BORROW));

        String details = book.getDetails();

        assertTrue(details.contains("状态：已借出"));
        assertTrue(details.contains("借阅者：S015"));
        assertTrue(details.contains("借出日期：2026-03-01"));
        assertTrue(details.contains("应还日期：2026-04-30"));
        assertFalse(details.contains("在馆可借"));
    }
}

