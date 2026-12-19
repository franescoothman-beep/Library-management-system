package model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("Librarian：馆藏管理、罚款处理与不可借限制")
class LibrarianTest {

    private static final Date BORROW = TestSupport.date(2026, 3, 1, 10, 0);

    private static Book book(String id, BookCategory category) {
        return new Book(id, "测试图书" + id, "作者", "", category);
    }

    @Test
    @DisplayName("addBook 加入馆藏；null 与重复 ID 被忽略")
    void addBookDeduplicatesById() {
        Librarian librarian = new Librarian("L001", "管理员", "GY0001");
        Book first = book("B001", BookCategory.TEXTBOOK);
        Book second = book("B002", BookCategory.FICTION);
        Book duplicateId = new Book("B001", "另一本同号书", "作者", "", BookCategory.FICTION);

        librarian.addBook(first);
        librarian.addBook(second);
        librarian.addBook(null);
        librarian.addBook(duplicateId);

        List<Book> managed = librarian.getManagedBooks();
        assertEquals(2, managed.size());
        assertTrue(managed.contains(first));
        assertTrue(managed.contains(second));
        assertSame(first, librarian.findBook("B001"));
    }

    @Test
    @DisplayName("findBook 按 ID 查找，不存在或参数为 null 返回 null")
    void findBookById() {
        Librarian librarian = new Librarian("L002", "管理员", "GY0002");
        Book book = book("B010", BookCategory.PERIODICAL);
        librarian.addBook(book);

        assertSame(book, librarian.findBook("B010"));
        assertNull(librarian.findBook("B999"));
        assertNull(librarian.findBook(null));
    }

    @Test
    @DisplayName("removeBook 移除指定图书；不存在的 ID 与 null 无副作用")
    void removeBookById() {
        Librarian librarian = new Librarian("L003", "管理员", "GY0003");
        Book first = book("B020", BookCategory.TEXTBOOK);
        Book second = book("B021", BookCategory.FICTION);
        librarian.addBook(first);
        librarian.addBook(second);

        librarian.removeBook("B020");
        assertNull(librarian.findBook("B020"));
        assertEquals(1, librarian.getManagedBooks().size());

        librarian.removeBook("B999");
        librarian.removeBook(null);
        assertEquals(1, librarian.getManagedBooks().size());
        assertSame(second, librarian.getManagedBooks().get(0));
    }

    @Test
    @DisplayName("getManagedBooks 返回只读视图，不可外部增删")
    void managedBooksViewIsUnmodifiable() {
        Librarian librarian = new Librarian("L004", "管理员", "GY0004");
        Book book = book("B030", BookCategory.FICTION);
        librarian.addBook(book);

        List<Book> managed = librarian.getManagedBooks();
        Book another = book("B031", BookCategory.FICTION);

        assertThrows(UnsupportedOperationException.class, () -> managed.add(another));
        assertThrows(UnsupportedOperationException.class, () -> managed.remove(book));
        assertThrows(UnsupportedOperationException.class, managed::clear);
        assertEquals(1, managed.size());
    }

    @Test
    @DisplayName("不同管理员拥有各自独立的馆藏列表")
    void eachLibrarianHasOwnManagedBooks() {
        Librarian first = new Librarian("L005", "管理员甲", "GY0005");
        Librarian second = new Librarian("L006", "管理员乙", "GY0006");

        first.addBook(book("B040", BookCategory.TEXTBOOK));

        assertEquals(1, first.getManagedBooks().size());
        assertTrue(second.getManagedBooks().isEmpty());
    }

    @Test
    @DisplayName("processFine(user, item, date)：按图书应还日期计算应缴罚款")
    void processFineWithExplicitDate() {
        Librarian librarian = new Librarian("L007", "管理员", "GY0007");
        Student student = new Student("S001", "张三", "2026001");
        Book textbook = book("B050", BookCategory.TEXTBOOK);
        assertTrue(textbook.borrow(student, BORROW));
        Date due = textbook.getDueDate();

        assertEquals(0.0, librarian.processFine(student, textbook, due), 1e-9);
        assertEquals(3.0, librarian.processFine(student, textbook, TestSupport.plusHours(due, 24 * 10)), 1e-9);

        Teacher teacher = new Teacher("T001", "李老师", "JS0001");
        Book reference = book("B051", BookCategory.REFERENCE_BOOK);
        assertTrue(reference.borrow(teacher, BORROW));
        assertEquals(1.0, librarian.processFine(teacher, reference, TestSupport.plusHours(reference.getDueDate(), 1)), 1e-9);
    }

    @Test
    @DisplayName("processFine：未借出或已归还的图书罚款为 0")
    void processFineForUnborrowedOrReturnedBook() {
        Librarian librarian = new Librarian("L008", "管理员", "GY0008");
        Student student = new Student("S002", "李四", "2026002");
        Book unborrowed = book("B060", BookCategory.TEXTBOOK);
        Date farFuture = TestSupport.date(2030, 6, 1, 0, 0);

        assertEquals(0.0, librarian.processFine(student, unborrowed, farFuture), 1e-9);

        Book returned = book("B061", BookCategory.TEXTBOOK);
        assertTrue(returned.borrow(student, BORROW));
        Date late = TestSupport.plusHours(returned.getDueDate(), 24 * 5);
        assertEquals(1.5, librarian.processFine(student, returned, late), 1e-9);
        assertTrue(returned.returnItem(late));
        assertEquals(0.0, librarian.processFine(student, returned, late), 1e-9);
    }

    @Test
    @DisplayName("processFine：不可归还的 LibraryItem 不产生罚款")
    void processFineForNonReturnableItemIsZero() {
        Librarian librarian = new Librarian("L009", "管理员", "GY0009");
        Student student = new Student("S003", "王五", "2026003");
        LibraryItem equipment = new LibraryItem("E001", "投影仪") {
            @Override
            public String getType() {
                return "设备";
            }

            @Override
            public String getDetails() {
                return "【设备】投影仪";
            }
        };

        assertEquals(0.0, librarian.processFine(student, equipment, new Date()), 1e-9);
    }

    @Test
    @DisplayName("processFine：null 参数返回 0.0，不抛异常")
    void processFineHandlesNullArguments() {
        Librarian librarian = new Librarian("L010", "管理员", "GY0010");
        Student student = new Student("S004", "赵六", "2026004");
        Book book = book("B070", BookCategory.FICTION);

        assertEquals(0.0, librarian.processFine(null, book, new Date()), 1e-9);
        assertEquals(0.0, librarian.processFine(student, null, new Date()), 1e-9);
        assertEquals(0.0, librarian.processFine(student, book, null), 1e-9);
        assertEquals(0.0, librarian.processFine(null, null), 1e-9);
    }

    @Test
    @DisplayName("processFine(user, item)：无日期重载按系统当前时间计算")
    void processFineUsesCurrentTime() {
        Librarian librarian = new Librarian("L011", "管理员", "GY0011");
        Student student = new Student("S005", "钱七", "2026005");
        Book book = book("B080", BookCategory.FICTION);
        assertTrue(book.borrow(student, TestSupport.date(2000, 1, 1, 9, 0)));

        double fine = librarian.processFine(student, book);

        assertTrue(fine > 0.0, "2000 年借出的图书按当前时间应已逾期并产生罚款");
        assertTrue(fine < 100_000.0);
        assertEquals(0.0, librarian.processFine(student, book("B081", BookCategory.FICTION)), 1e-9);
    }

    @Test
    @DisplayName("Librarian 不能通过 borrowItem 绕过不可借限制")
    void librarianBorrowLimitCannotBeBypassed() {
        Librarian librarian = new Librarian("L012", "管理员", "GY0012");
        Student student = new Student("S006", "孙八", "2026006");
        Book book = book("B090", BookCategory.FICTION);

        assertTrue(book.borrow(student, BORROW), "学生可以正常借阅");
        assertTrue(book.returnItem(BORROW));

        assertTrue(librarian.hasReachedBorrowLimit());
        assertEquals(false, librarian.borrowItem());
        assertEquals(0, librarian.getBorrowedCount());
    }
}

