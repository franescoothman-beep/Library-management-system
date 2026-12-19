package service;

import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import repository.InMemoryLibraryRepository;
import repository.LibraryData;
import repository.LibraryRepository;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("LibraryService：借还编排、跨实例恢复、计数重建、回滚与数据一致性")
class LibraryServiceTest {

    private static final Date BORROW = date(2026, 3, 1, 10, 0);
    private static final Date CHECK = date(2026, 5, 10, 10, 0);

    private static Date date(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.setLenient(false);
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTime();
    }

    private static Book book(String id, BookCategory category) {
        Book book = new Book(id, "图书" + id, "作者" + id, "ISBN-" + id, category);
        book.setPageCount(100);
        return book;
    }

    private static LibraryService seeded(LibraryRepository repository) {
        LibraryService service = new LibraryService(repository);
        assertTrue(service.addUser(new Student("S001", "张三", "2026001")));
        assertTrue(service.addUser(new Teacher("T001", "李老师", "JS0001")));
        assertTrue(service.addUser(new Librarian("L001", "王老师", "GY0001")));
        assertTrue(service.addBook(book("B001", BookCategory.TEXTBOOK)));
        assertTrue(service.addBook(book("B002", BookCategory.REFERENCE_BOOK)));
        assertTrue(service.addBook(book("B003", BookCategory.FICTION)));
        return service;
    }

    @Test
    @DisplayName("空仓储启动得到空馆藏，查询不存在的 ID 返回空 Optional")
    void emptyRepositoryStartsEmpty() {
        LibraryService service = new LibraryService(new InMemoryLibraryRepository());

        assertTrue(service.isEmpty());
        assertTrue(service.getBooks().isEmpty());
        assertTrue(service.getUsers().isEmpty());
        assertTrue(service.findBookById("B001").isEmpty());
        assertTrue(service.findBookById(null).isEmpty());
        assertTrue(service.findUserById("S001").isEmpty());
        assertTrue(service.findUserById(null).isEmpty());
        assertTrue(service.getBooks().isEmpty(), "查询不应改变馆藏");
    }

    @Test
    @DisplayName("新增图书/用户立即持久化，重复 ID 被拒绝，对外列表只读")
    void addOperationsPersistAndRejectDuplicates() {
        InMemoryLibraryRepository repository = new InMemoryLibraryRepository();
        LibraryService service = new LibraryService(repository);
        assertTrue(service.addUser(new Student("S001", "张三", "2026001")));
        assertTrue(service.addBook(book("B001", BookCategory.TEXTBOOK)));
        assertFalse(service.addUser(new Student("S001", "重复用户", "2026999")));
        assertFalse(service.addBook(book("B001", BookCategory.FICTION)));

        LibraryService restarted = new LibraryService(repository);
        assertEquals(1, restarted.getUsers().size());
        assertEquals(1, restarted.getBooks().size());
        assertEquals("图书B001", restarted.findBookById("B001").orElseThrow().getTitle());
        assertEquals("张三", restarted.findUserById("S001").orElseThrow().getName());
        assertEquals(0, restarted.findUserById("S001").orElseThrow().getBorrowedCount());

        assertThrows(UnsupportedOperationException.class,
                () -> restarted.getBooks().add(book("B999", BookCategory.FICTION)));
        assertThrows(UnsupportedOperationException.class,
                () -> restarted.getUsers().add(new Student("S002", "李四", "2026002")));
    }

    @Test
    @DisplayName("新增校验：拒绝 null、已借出的图书与已带借阅计数的用户")
    void addRejectsNullAndStatefulEntities() {
        LibraryService service = new LibraryService(new InMemoryLibraryRepository());
        assertThrows(IllegalArgumentException.class, () -> service.addBook(null));
        assertThrows(IllegalArgumentException.class, () -> service.addUser(null));

        Student student = new Student("S001", "张三", "2026001");
        Book borrowedBook = book("B001", BookCategory.TEXTBOOK);
        assertTrue(borrowedBook.borrow(student, BORROW));
        assertThrows(IllegalArgumentException.class, () -> service.addBook(borrowedBook));
        assertThrows(IllegalArgumentException.class, () -> service.addUser(student));

        assertTrue(service.isEmpty());
        assertTrue(service.addUser(new Student("S002", "李四", "2026002")));
    }

    @Test
    @DisplayName("借阅与归还经 service 自动落盘，新实例从仓储完整恢复状态、日期、计数与罚款")
    void borrowAndReturnPersistAcrossServiceInstances() {
        InMemoryLibraryRepository repository = new InMemoryLibraryRepository();
        LibraryService service = seeded(repository);

        assertTrue(service.borrowBook("S001", "B001", BORROW));
        Book borrowed = service.findBookById("B001").orElseThrow();
        assertFalse(borrowed.isAvailable());
        assertEquals("S001", borrowed.getBorrowerId());
        assertEquals(BORROW, borrowed.getBorrowDate());
        assertEquals(date(2026, 4, 30, 10, 0), borrowed.getDueDate());
        assertEquals(1, service.findUserById("S001").orElseThrow().getBorrowedCount());
        assertEquals(3.0, service.calculateFine("B001", CHECK), 0.0001);
        assertEquals(0.0, service.calculateFine("B999", CHECK), 0.0001);

        LibraryService restarted = new LibraryService(repository);
        Book restored = restarted.findBookById("B001").orElseThrow();
        assertFalse(restored.isAvailable());
        assertEquals("S001", restored.getBorrowerId());
        assertEquals(BORROW, restored.getBorrowDate());
        assertEquals(date(2026, 4, 30, 10, 0), restored.getDueDate());
        assertEquals(1, restarted.findUserById("S001").orElseThrow().getBorrowedCount());
        assertEquals(3.0, restarted.calculateFine("B001", CHECK), 0.0001);

        assertTrue(restarted.returnBook("B001", CHECK));
        LibraryService afterReturn = new LibraryService(repository);
        Book returned = afterReturn.findBookById("B001").orElseThrow();
        assertTrue(returned.isAvailable());
        assertNull(returned.getBorrowerId());
        assertNull(returned.getBorrowDate());
        assertNull(returned.getDueDate());
        assertEquals(0, afterReturn.findUserById("S001").orElseThrow().getBorrowedCount());
        assertEquals(0.0, afterReturn.calculateFine("B001", CHECK), 0.0001);
    }

    @Test
    @DisplayName("借阅规则在 service 层生效：空参数、不存在、学生借参考书、管理员借书、重复借阅均失败且不改变状态")
    void borrowRejectsInvalidRequestsWithoutChangingState() {
        LibraryService service = seeded(new InMemoryLibraryRepository());

        assertFalse(service.borrowBook("S001", "B001", null));
        assertFalse(service.borrowBook(null, "B001", BORROW));
        assertFalse(service.borrowBook("S001", null, BORROW));
        assertFalse(service.borrowBook("S999", "B001", BORROW));
        assertFalse(service.borrowBook("S001", "B999", BORROW));
        assertFalse(service.borrowBook("S001", "B002", BORROW), "学生不能借参考书");
        assertFalse(service.borrowBook("L001", "B003", BORROW), "管理员不可借阅");
        assertTrue(service.findBookById("B001").orElseThrow().isAvailable());
        assertEquals(0, service.findUserById("S001").orElseThrow().getBorrowedCount());

        assertTrue(service.borrowBook("T001", "B002", BORROW));
        assertFalse(service.borrowBook("T001", "B002", BORROW), "已借出的图书不能重复借");
        assertEquals(1, service.findUserById("T001").orElseThrow().getBorrowedCount());
        assertFalse(service.findBookById("B002").orElseThrow().isAvailable());
    }

    @Test
    @DisplayName("归还不存在/未借出/日期为空/重复归还均失败，且不会误改借阅状态")
    void returnRejectsInvalidRequestsWithoutChangingState() {
        LibraryService service = seeded(new InMemoryLibraryRepository());

        assertFalse(service.returnBook(null, CHECK));
        assertFalse(service.returnBook("B999", CHECK));
        assertFalse(service.returnBook("B001", CHECK), "未借出的图书不能归还");
        assertTrue(service.borrowBook("S001", "B001", BORROW));
        assertFalse(service.returnBook("B001", null));
        assertFalse(service.returnBook("B002", CHECK), "另一本未借出的图书不能归还");
        assertFalse(service.returnBook("S001", CHECK), "用户 ID 不是图书 ID");
        assertFalse(service.findBookById("B001").orElseThrow().isAvailable());
        assertEquals(1, service.findUserById("S001").orElseThrow().getBorrowedCount());

        assertTrue(service.returnBook("B001", CHECK));
        assertFalse(service.returnBook("B001", CHECK), "重复归还应失败");
        assertEquals(0, service.findUserById("S001").orElseThrow().getBorrowedCount());
    }

    @Test
    @DisplayName("学生借满 5 本后第 6 本被拒；计数跨实例保持，归还后可继续借阅")
    void borrowLimitEnforcedAndCountsSurviveRestart() {
        InMemoryLibraryRepository repository = new InMemoryLibraryRepository();
        LibraryService service = new LibraryService(repository);
        assertTrue(service.addUser(new Student("S001", "张三", "2026001")));
        for (int i = 1; i <= 6; i++) {
            assertTrue(service.addBook(book(String.format("B%03d", i), BookCategory.FICTION)));
        }

        for (int i = 1; i <= 5; i++) {
            assertTrue(service.borrowBook("S001", String.format("B%03d", i), BORROW));
        }
        assertFalse(service.borrowBook("S001", "B006", BORROW));
        assertEquals(5, service.findUserById("S001").orElseThrow().getBorrowedCount());
        assertTrue(service.findBookById("B006").orElseThrow().isAvailable());

        LibraryService restarted = new LibraryService(repository);
        assertEquals(5, restarted.findUserById("S001").orElseThrow().getBorrowedCount());
        assertFalse(restarted.borrowBook("S001", "B006", BORROW));

        assertTrue(restarted.returnBook("B001", CHECK));
        LibraryService afterReturn = new LibraryService(repository);
        assertEquals(4, afterReturn.findUserById("S001").orElseThrow().getBorrowedCount());
        assertTrue(afterReturn.borrowBook("S001", "B006", BORROW));
        LibraryService afterBorrow = new LibraryService(repository);
        assertEquals(5, afterBorrow.findUserById("S001").orElseThrow().getBorrowedCount());
        assertFalse(afterBorrow.findBookById("B006").orElseThrow().isAvailable());
    }

    @Test
    @DisplayName("加载时重置并仅按借出图书重建计数；借阅数量超上限的数据被拒绝")
    void loadRebuildsCountsAndRejectsOverLimitData() {
        // 用一个直接持有领域对象的仓储模拟“仓储返回的用户带有陈旧计数”
        Student staleUser = new Student("S001", "张三", "2026001");
        assertTrue(staleUser.borrowItem());
        assertTrue(staleUser.borrowItem());
        Book borrowedBook = book("B001", BookCategory.FICTION);
        borrowedBook.restoreBorrowState("S001", BORROW, date(2026, 3, 31, 10, 0), staleUser);
        StubRepository stub = new StubRepository(new LibraryData(List.of(borrowedBook), List.of(staleUser)));

        LibraryService service = new LibraryService(stub);
        assertEquals(1, service.findUserById("S001").orElseThrow().getBorrowedCount(),
                "陈旧计数 2 应被丢弃，按实际 1 本借出图书重建");

        // 6 本借出图书归属同一学生（上限 5）→ 加载时报数据不一致
        InMemoryLibraryRepository repository = new InMemoryLibraryRepository();
        List<Book> books = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            Book book = book(String.format("B%03d", i), BookCategory.FICTION);
            book.restoreBorrowState("S001", BORROW, date(2026, 3, 31, 10, 0), null);
            books.add(book);
        }
        repository.save(new LibraryData(books, List.of(new Student("S001", "张三", "2026001"))));

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new LibraryService(repository));
        assertTrue(error.getMessage().contains("超过上限"));
    }

    @Test
    @DisplayName("加载时拒绝借阅者不存在、图书 ID 重复、用户 ID 重复的数据")
    void loadRejectsInconsistentReferencesAndDuplicateIds() {
        InMemoryLibraryRepository missingBorrowerRepo = new InMemoryLibraryRepository();
        Book orphanBook = book("B001", BookCategory.FICTION);
        orphanBook.restoreBorrowState("S999", BORROW, date(2026, 3, 31, 10, 0), null);
        missingBorrowerRepo.save(new LibraryData(List.of(orphanBook),
                List.of(new Student("S001", "张三", "2026001"))));
        IllegalStateException missingBorrower = assertThrows(IllegalStateException.class,
                () -> new LibraryService(missingBorrowerRepo));
        assertTrue(missingBorrower.getMessage().contains("不存在"));

        InMemoryLibraryRepository duplicateBookRepo = new InMemoryLibraryRepository();
        duplicateBookRepo.save(new LibraryData(
                List.of(book("B001", BookCategory.FICTION), book("B001", BookCategory.FICTION)),
                List.of(new Student("S001", "张三", "2026001"))));
        IllegalStateException duplicateBook = assertThrows(IllegalStateException.class,
                () -> new LibraryService(duplicateBookRepo));
        assertTrue(duplicateBook.getMessage().contains("图书ID重复"));

        InMemoryLibraryRepository duplicateUserRepo = new InMemoryLibraryRepository();
        duplicateUserRepo.save(new LibraryData(List.of(),
                List.of(new Student("S001", "张三", "2026001"),
                        new Student("S001", "重复", "2026999"))));
        IllegalStateException duplicateUser = assertThrows(IllegalStateException.class,
                () -> new LibraryService(duplicateUserRepo));
        assertTrue(duplicateUser.getMessage().contains("用户ID重复"));
    }

    @Test
    @DisplayName("移除：不存在返回 false，借出中的图书/仍借书的用户不可移除，移除结果跨实例生效")
    void removeOperationsRespectBorrowingAndPersist() {
        InMemoryLibraryRepository repository = new InMemoryLibraryRepository();
        LibraryService service = seeded(repository);

        assertFalse(service.removeBook(null));
        assertFalse(service.removeBook("B999"));
        assertFalse(service.removeUser(null));
        assertFalse(service.removeUser("U999"));
        assertTrue(service.removeBook("B001"));
        assertTrue(service.findBookById("B001").isEmpty());

        assertTrue(service.borrowBook("T001", "B002", BORROW));
        assertFalse(service.removeBook("B002"), "借出中的图书不可移除");
        assertFalse(service.removeUser("T001"), "仍借有图书的用户不可移除");
        assertTrue(service.removeUser("L001"));
        assertTrue(service.removeUser("S001"));

        LibraryService restarted = new LibraryService(repository);
        assertTrue(restarted.findBookById("B001").isEmpty());
        assertTrue(restarted.findUserById("L001").isEmpty());
        assertTrue(restarted.findUserById("S001").isEmpty());
        assertEquals("T001", restarted.findBookById("B002").orElseThrow().getBorrowerId());
        assertEquals(1, restarted.findUserById("T001").orElseThrow().getBorrowedCount());
    }

    @Test
    @DisplayName("仓储保存失败时，新增/借阅/归还/移除的内存变更全部回滚，与仓储旧快照保持一致")
    void failedSaveRollsBackAllMutations() {
        ToggleRepository repository = new ToggleRepository();
        LibraryService service = seeded(repository);
        repository.failOnSave = true;

        assertThrows(IllegalStateException.class,
                () -> service.addBook(book("B004", BookCategory.PERIODICAL)));
        assertTrue(service.findBookById("B004").isEmpty());
        assertThrows(IllegalStateException.class,
                () -> service.addUser(new Student("S002", "李四", "2026002")));
        assertTrue(service.findUserById("S002").isEmpty());

        assertThrows(IllegalStateException.class,
                () -> service.borrowBook("S001", "B001", BORROW));
        assertTrue(service.findBookById("B001").orElseThrow().isAvailable());
        assertEquals(0, service.findUserById("S001").orElseThrow().getBorrowedCount());

        assertThrows(IllegalStateException.class, () -> service.removeBook("B001"));
        assertTrue(service.findBookById("B001").isPresent());
        assertThrows(IllegalStateException.class, () -> service.removeUser("L001"));
        assertTrue(service.findUserById("L001").isPresent());

        repository.failOnSave = false;
        assertTrue(service.borrowBook("S001", "B001", BORROW));
        repository.failOnSave = true;
        assertThrows(IllegalStateException.class, () -> service.returnBook("B001", CHECK));
        Book stillBorrowed = service.findBookById("B001").orElseThrow();
        assertFalse(stillBorrowed.isAvailable());
        assertEquals("S001", stillBorrowed.getBorrowerId());
        assertEquals(BORROW, stillBorrowed.getBorrowDate());
        assertEquals(date(2026, 4, 30, 10, 0), stillBorrowed.getDueDate());
        assertEquals(1, service.findUserById("S001").orElseThrow().getBorrowedCount());

        LibraryService restarted = new LibraryService(repository);
        assertFalse(restarted.findBookById("B001").orElseThrow().isAvailable());
        assertEquals(1, restarted.findUserById("S001").orElseThrow().getBorrowedCount());
    }

    @Test
    @DisplayName("种子数据仅在空馆藏时写入一次，重启后仍为 3 个用户与 4 本图书")
    void sampleDataInitializesOnlyWhenEmpty() {
        InMemoryLibraryRepository repository = new InMemoryLibraryRepository();
        LibraryService service = new LibraryService(repository);
        assertTrue(service.isEmpty());
        assertThrows(IllegalArgumentException.class, () -> SampleData.initializeIfEmpty(null));

        assertTrue(SampleData.initializeIfEmpty(service));
        assertEquals(3, service.getUsers().size());
        assertEquals(4, service.getBooks().size());
        assertFalse(SampleData.initializeIfEmpty(service));
        assertEquals(3, service.getUsers().size());
        assertEquals(4, service.getBooks().size());

        LibraryService restarted = new LibraryService(repository);
        assertEquals(3, restarted.getUsers().size());
        assertEquals(4, restarted.getBooks().size());
        assertEquals("Java编程思想", restarted.findBookById("B001").orElseThrow().getTitle());
        assertEquals("张三", restarted.findUserById("S001").orElseThrow().getName());
        assertEquals(0, restarted.findUserById("S001").orElseThrow().getBorrowedCount());
        assertTrue(restarted.findBookById("B001").orElseThrow().isAvailable());
    }

    /** 直接返回同一 LibraryData 对象的测试仓储，用于验证 service 不依赖编解码器重置派生计数。 */
    private static final class StubRepository implements LibraryRepository {
        private final LibraryData data;

        private StubRepository(LibraryData data) {
            this.data = data;
        }

        @Override
        public LibraryData load() {
            return data;
        }

        @Override
        public void save(LibraryData data) {
            // 本测试只验证加载
        }
    }

    /** 可在指定时刻模拟磁盘写入失败的仓储。 */
    private static final class ToggleRepository implements LibraryRepository {
        private final InMemoryLibraryRepository delegate = new InMemoryLibraryRepository();
        private boolean failOnSave;

        @Override
        public LibraryData load() {
            return delegate.load();
        }

        @Override
        public void save(LibraryData data) {
            if (failOnSave) {
                throw new IllegalStateException("模拟保存失败");
            }
            delegate.save(data);
        }
    }
}
