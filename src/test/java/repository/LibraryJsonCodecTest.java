package repository;

import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.Calendar;
import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("馆藏 JSON 编解码：结构、日期、多态用户与错误输入")
class LibraryJsonCodecTest {

    private final LibraryJsonCodec codec = new LibraryJsonCodec();

    private static Date date(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.setLenient(false);
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTime();
    }

    private static Book book(String id, String title, BookCategory category) {
        return new Book(id, title, "作者" + id, "ISBN-" + id, category);
    }

    @Test
    @DisplayName("完整往返：四类图书、三类用户、借阅日期与未分类/不可借阅标记均保留")
    void roundTripPreservesBooksUsersAndBorrowState() {
        Student student = new Student("S001", "张三", "2026001");
        Teacher teacher = new Teacher("T001", "李老师", "JS0001");
        Librarian librarian = new Librarian("L001", "王老师", "GY0001");
        Date borrowDate = date(2026, 3, 1, 10, 0);

        Book textbook = new Book("B001", "Java编程思想", "Bruce Eckel",
                "978-7-111-21382-6", BookCategory.TEXTBOOK);
        textbook.setPageCount(880);
        assertTrue(textbook.borrow(student, borrowDate));
        Book reference = book("B002", "算法导论", BookCategory.REFERENCE_BOOK);
        reference.setPageCount(780);
        assertTrue(reference.borrow(teacher, borrowDate));
        Book fiction = book("B003", "三体", BookCategory.FICTION);
        fiction.setPageCount(302);
        Book noCategory = new Book("B004", "未分类资料", null, null, null);
        noCategory.setAvailable(false);

        LibraryData original = new LibraryData(
                List.of(textbook, reference, fiction, noCategory),
                List.of(student, teacher, librarian));
        String json = codec.encode(original);

        assertTrue(json.contains("\"schemaVersion\": 1"));
        assertTrue(json.contains("\"title\": \"Java编程思想\""));
        assertTrue(json.contains("\"category\": \"TEXTBOOK\""));
        assertTrue(json.contains("\"borrowerId\": \"S001\""));
        assertTrue(json.contains("\"borrowDate\": \"2026-03-01T10:00:00"));
        assertTrue(json.contains("\"type\": \"LIBRARIAN\""));
        assertFalse(json.contains("borrowedCount"));
        assertTrue(json.lines().count() > 10, "应为格式化 JSON");

        LibraryData decoded = codec.decode(json);
        assertEquals(4, decoded.getBooks().size());
        assertEquals(3, decoded.getUsers().size());

        Book decodedTextbook = decoded.getBooks().get(0);
        assertEquals("B001", decodedTextbook.getId());
        assertEquals("Java编程思想", decodedTextbook.getTitle());
        assertEquals("Bruce Eckel", decodedTextbook.getAuthor());
        assertEquals("978-7-111-21382-6", decodedTextbook.getISBN());
        assertEquals(BookCategory.TEXTBOOK, decodedTextbook.getCategory());
        assertEquals(880, decodedTextbook.getPageCount());
        assertFalse(decodedTextbook.isAvailable());
        assertEquals("S001", decodedTextbook.getBorrowerId());
        assertEquals(borrowDate, decodedTextbook.getBorrowDate());
        assertEquals(date(2026, 4, 30, 10, 0), decodedTextbook.getDueDate());

        Book decodedReference = decoded.getBooks().get(1);
        assertEquals("T001", decodedReference.getBorrowerId());
        assertEquals(date(2026, 3, 31, 10, 0), decodedReference.getDueDate());

        Book decodedFiction = decoded.getBooks().get(2);
        assertTrue(decodedFiction.isAvailable());
        assertNull(decodedFiction.getBorrowerId());
        assertNull(decodedFiction.getBorrowDate());
        assertNull(decodedFiction.getDueDate());

        Book decodedNoCategory = decoded.getBooks().get(3);
        assertNull(decodedNoCategory.getCategory());
        assertEquals("", decodedNoCategory.getAuthor());
        assertEquals("", decodedNoCategory.getISBN());
        assertFalse(decodedNoCategory.isAvailable(), "无借阅者的不可借阅标记应保留");
        assertNull(decodedNoCategory.getBorrowerId());

        assertInstanceOf(Student.class, decoded.getUsers().get(0));
        assertEquals("2026001", ((Student) decoded.getUsers().get(0)).getStudentId());
        assertInstanceOf(Teacher.class, decoded.getUsers().get(1));
        assertEquals("JS0001", ((Teacher) decoded.getUsers().get(1)).getTeacherId());
        assertInstanceOf(Librarian.class, decoded.getUsers().get(2));
        assertEquals("GY0001", ((Librarian) decoded.getUsers().get(2)).getEmployeeId());
        // 用户已借数量是派生数据：解码器只构造用户，由 service 根据借出图书统一重建
        for (User user : decoded.getUsers()) {
            assertEquals(0, user.getBorrowedCount());
        }
    }

    @Test
    @DisplayName("空快照往返后仍为空，且不包含任何图书或用户记录")
    void emptySnapshotRoundTrip() {
        String json = codec.encode(LibraryData.empty());
        LibraryData decoded = codec.decode(json);
        assertTrue(decoded.getBooks().isEmpty());
        assertTrue(decoded.getUsers().isEmpty());
        assertTrue(json.contains("\"books\": []"));
        assertTrue(json.contains("\"users\": []"));
    }

    @Test
    @DisplayName("null、空白、非法 JSON 与字面量 null 均被明确拒绝")
    void decodeRejectsBlankNullAndMalformedJson() {
        assertThrows(IllegalArgumentException.class, () -> codec.decode(null));
        assertThrows(IllegalArgumentException.class, () -> codec.decode("   "));
        assertThrows(IllegalArgumentException.class, () -> codec.decode("{not-json"));
        assertThrows(IllegalArgumentException.class, () -> codec.decode("null"));
        assertThrows(IllegalArgumentException.class, () -> codec.encode(null));
    }

    @Test
    @DisplayName("不支持的 schemaVersion 被拒绝")
    void decodeRejectsUnsupportedSchemaVersion() {
        String json = codec.encode(LibraryData.empty())
                .replace("\"schemaVersion\": 1", "\"schemaVersion\": 99");

        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> codec.decode(json));
        assertTrue(error.getMessage().contains("不支持的数据文件版本"));
    }

    @Test
    @DisplayName("未知图书分类与未知用户类型被拒绝")
    void decodeRejectsUnknownCategoryAndUserType() {
        String unknownCategory = """
                {
                  "schemaVersion": 1,
                  "books": [
                    {"id":"B001","title":"测试","author":"作者","isbn":"ISBN",
                     "category":"COMIC","pageCount":10,"available":true}
                  ],
                  "users": []
                }
                """;
        String unknownUserType = """
                {
                  "schemaVersion": 1,
                  "books": [],
                  "users": [
                    {"type":"ADMIN","id":"A001","name":"管理员"}
                  ]
                }
                """;

        IllegalArgumentException categoryError = assertThrows(IllegalArgumentException.class,
                () -> codec.decode(unknownCategory));
        assertTrue(categoryError.getMessage().contains("内容无效"));
        IllegalArgumentException userError = assertThrows(IllegalArgumentException.class,
                () -> codec.decode(unknownUserType));
        assertTrue(userError.getMessage().contains("内容无效"));
    }

    @Test
    @DisplayName("借出图书缺少借出/应还日期、或图书记录缺少必填字段时被拒绝")
    void decodeRejectsIncompleteRecords() {
        String borrowedWithoutDates = """
                {
                  "schemaVersion": 1,
                  "books": [
                    {"id":"B001","title":"测试","author":"作者","isbn":"ISBN",
                     "category":"TEXTBOOK","pageCount":10,"available":false,
                     "borrowerId":"S001"}
                  ],
                  "users": [
                    {"type":"STUDENT","id":"S001","name":"张三","studentId":"2026001"}
                  ]
                }
                """;
        String missingBookId = """
                {
                  "schemaVersion": 1,
                  "books": [
                    {"id":"","title":"测试","author":"作者","isbn":"ISBN",
                     "category":"TEXTBOOK","pageCount":10,"available":true}
                  ],
                  "users": []
                }
                """;

        assertThrows(IllegalArgumentException.class, () -> codec.decode(borrowedWithoutDates));
        assertThrows(IllegalArgumentException.class, () -> codec.decode(missingBookId));
    }
}
