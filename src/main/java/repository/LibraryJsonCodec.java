package repository;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import model.Book;
import model.BookCategory;
import model.Librarian;
import model.Student;
import model.Teacher;
import model.User;

import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 馆藏快照与 JSON 文本之间的编解码器。
 *
 * <p>JSON 结构：</p>
 * <pre>
 * {
 *   "schemaVersion": 1,
 *   "savedAt": "2026-12-19T10:30:00+08:00",
 *   "books": [ { "id": "B001", "title": "...", "author": "...", "isbn": "...",
 *                "category": "TEXTBOOK", "pageCount": 880, "available": true,
 *                "borrowerId": "S001", "borrowDate": "...", "dueDate": "..." } ],
 *   "users": [ { "type": "STUDENT", "id": "S001", "name": "张三", "studentId": "2026001" } ]
 * }
 * </pre>
 *
 * <p>日期使用带时区偏移的 ISO-8601 字符串保存，恢复时得到同一时刻；
 * 用户的 borrowedCount 是派生数据，不落盘，由 service 层根据图书借阅状态重建。</p>
 */
public final class LibraryJsonCodec {

    /** 当前数据文件结构版本。 */
    public static final int SCHEMA_VERSION = 1;

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ISO_OFFSET_DATE_TIME;
    private static final Gson GSON = new GsonBuilder()
            .setPrettyPrinting()
            .disableHtmlEscaping()
            .create();

    /**
     * 把馆藏快照编码为格式化 JSON 文本。
     */
    public String encode(LibraryData data) {
        if (data == null) {
            throw new IllegalArgumentException("待保存的馆藏数据不能为空");
        }
        LibrarySnapshot snapshot = new LibrarySnapshot();
        snapshot.schemaVersion = SCHEMA_VERSION;
        snapshot.savedAt = formatDate(new Date());
        for (Book book : data.getBooks()) {
            snapshot.books.add(toBookDto(book));
        }
        for (User user : data.getUsers()) {
            snapshot.users.add(toUserDto(user));
        }
        return GSON.toJson(snapshot);
    }

    /**
     * 把 JSON 文本解码为馆藏快照。
     *
     * <p>解码只构造领域对象，不绑定借阅者引用、不重建用户借阅数量；
     * 这些跨实体一致性工作由 {@code service.LibraryService} 加载时完成。</p>
     *
     * @throws IllegalArgumentException JSON 为空、格式错误、版本不支持或字段内容无效时抛出
     */
    public LibraryData decode(String json) {
        if (json == null || json.isBlank()) {
            throw new IllegalArgumentException("馆藏 JSON 数据不能为空");
        }
        LibrarySnapshot snapshot;
        try {
            snapshot = GSON.fromJson(json, LibrarySnapshot.class);
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("馆藏 JSON 格式错误：" + e.getMessage(), e);
        }
        if (snapshot == null) {
            throw new IllegalArgumentException("馆藏 JSON 内容为空");
        }
        if (snapshot.schemaVersion != SCHEMA_VERSION) {
            throw new IllegalArgumentException("不支持的数据文件版本：" + snapshot.schemaVersion
                    + "（当前支持版本：" + SCHEMA_VERSION + "）");
        }
        List<User> users = new ArrayList<>();
        List<Book> books = new ArrayList<>();
        try {
            if (snapshot.users != null) {
                for (UserDto dto : snapshot.users) {
                    users.add(toUser(dto));
                }
            }
            if (snapshot.books != null) {
                for (BookDto dto : snapshot.books) {
                    books.add(toBook(dto));
                }
            }
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("馆藏数据内容无效：" + e.getMessage(), e);
        }
        return new LibraryData(books, users);
    }

    private BookDto toBookDto(Book book) {
        if (book == null) {
            throw new IllegalArgumentException("图书记录不能为空");
        }
        BookDto dto = new BookDto();
        dto.id = book.getId();
        dto.title = book.getTitle();
        dto.author = book.getAuthor();
        dto.isbn = book.getISBN();
        dto.category = book.getCategory() == null ? null : book.getCategory().name();
        dto.pageCount = book.getPageCount();
        dto.available = book.isAvailable();
        dto.borrowerId = book.getBorrowerId();
        dto.borrowDate = formatDate(book.getBorrowDate());
        dto.dueDate = formatDate(book.getDueDate());
        return dto;
    }

    private Book toBook(BookDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("图书记录不能为空");
        }
        BookCategory category = null;
        if (dto.category != null && !dto.category.isBlank()) {
            try {
                category = BookCategory.valueOf(dto.category);
            } catch (IllegalArgumentException e) {
                throw new IllegalArgumentException("未知图书分类：" + dto.category, e);
            }
        }
        Book book = new Book(dto.id, dto.title, dto.author, dto.isbn, category);
        book.setPageCount(dto.pageCount);
        if (dto.borrowerId != null && !dto.borrowerId.isBlank()) {
            book.restoreBorrowState(dto.borrowerId,
                    parseDate(dto.borrowDate, "借出日期"),
                    parseDate(dto.dueDate, "应还日期"),
                    null);
        } else {
            // 无借阅者的图书保留“在馆可借/不可借阅”标记（例如手工下架）
            book.setAvailable(dto.available);
        }
        return book;
    }

    private UserDto toUserDto(User user) {
        if (user == null) {
            throw new IllegalArgumentException("用户记录不能为空");
        }
        UserDto dto = new UserDto();
        dto.id = user.getId();
        dto.name = user.getName();
        if (user instanceof Student student) {
            dto.type = "STUDENT";
            dto.studentId = student.getStudentId();
        } else if (user instanceof Teacher teacher) {
            dto.type = "TEACHER";
            dto.teacherId = teacher.getTeacherId();
        } else if (user instanceof Librarian librarian) {
            dto.type = "LIBRARIAN";
            dto.employeeId = librarian.getEmployeeId();
        } else {
            throw new IllegalArgumentException("不支持持久化的用户类型：" + user.getClass().getName());
        }
        return dto;
    }

    private User toUser(UserDto dto) {
        if (dto == null) {
            throw new IllegalArgumentException("用户记录不能为空");
        }
        if (dto.type == null || dto.type.isBlank()) {
            throw new IllegalArgumentException("用户记录缺少类型");
        }
        switch (dto.type) {
            case "STUDENT":
                return new Student(dto.id, dto.name, dto.studentId);
            case "TEACHER":
                return new Teacher(dto.id, dto.name, dto.teacherId);
            case "LIBRARIAN":
                return new Librarian(dto.id, dto.name, dto.employeeId);
            default:
                throw new IllegalArgumentException("未知用户类型：" + dto.type);
        }
    }

    private static String formatDate(Date date) {
        if (date == null) {
            return null;
        }
        return OffsetDateTime.ofInstant(date.toInstant(), ZoneId.systemDefault())
                .format(DATE_TIME_FORMATTER);
    }

    private static Date parseDate(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            return null;
        }
        try {
            return Date.from(OffsetDateTime.parse(value, DATE_TIME_FORMATTER).toInstant());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(fieldName + "格式无效：" + value, e);
        }
    }

    /** JSON 顶层结构。 */
    private static final class LibrarySnapshot {
        private int schemaVersion;
        private String savedAt;
        private List<BookDto> books = new ArrayList<>();
        private List<UserDto> users = new ArrayList<>();
    }

    /** 图书记录的传输结构，不直接序列化领域对象，避免 transient 引用与内部细节泄漏。 */
    private static final class BookDto {
        private String id;
        private String title;
        private String author;
        private String isbn;
        private String category;
        private int pageCount;
        private boolean available;
        private String borrowerId;
        private String borrowDate;
        private String dueDate;
    }

    /** 用户记录的传输结构，type 决定恢复为哪个子类。 */
    private static final class UserDto {
        private String type;
        private String id;
        private String name;
        private String studentId;
        private String teacherId;
        private String employeeId;
    }
}
