package repository;

import model.Book;
import model.BookCategory;
import model.Student;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("JSON 文件仓储：落盘、原子替换、备份与恢复")
class JsonFileLibraryRepositoryTest {

    @TempDir
    Path tempDir;

    private static Date date(int year, int month, int day, int hour, int minute) {
        Calendar calendar = Calendar.getInstance();
        calendar.clear();
        calendar.setLenient(false);
        calendar.set(year, month - 1, day, hour, minute, 0);
        return calendar.getTime();
    }

    private static LibraryData snapshot(String title) {
        Student student = new Student("S001", "张三", "2026001");
        Book book = new Book("B001", title, "Bruce Eckel", "978-7-111-21382-6", BookCategory.TEXTBOOK);
        book.setPageCount(880);
        assertTrue(book.borrow(student, date(2026, 3, 1, 10, 0)));
        return new LibraryData(List.of(book), List.of(student));
    }

    private static List<String> fileNames(Path directory) throws IOException {
        try (Stream<Path> files = Files.list(directory)) {
            return files.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }

    @Test
    @DisplayName("数据文件不存在时返回空快照，不创建目录或空文件")
    void loadReturnsEmptyWhenDataFileDoesNotExist() {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir.resolve("nested/data"));

        LibraryData data = repository.load();

        assertTrue(data.getBooks().isEmpty());
        assertTrue(data.getUsers().isEmpty());
        assertFalse(Files.exists(repository.getDataFile()));
        assertFalse(Files.exists(repository.getBackupFile()));
        assertFalse(Files.exists(repository.getDataDir()));
    }

    @Test
    @DisplayName("保存后可从 UTF-8 文件读回中文内容、多态用户与借阅日期，且目录无临时残留")
    void saveThenLoadRoundTripPreservesUnicodeAndBorrowState() throws IOException {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir);

        repository.save(snapshot("Java编程思想"));

        assertTrue(Files.exists(repository.getDataFile()));
        assertFalse(Files.exists(repository.getBackupFile()), "首次保存没有旧版本可备份");
        String raw = Files.readString(repository.getDataFile(), StandardCharsets.UTF_8);
        assertTrue(raw.contains("Java编程思想"));
        assertTrue(raw.contains("\"schemaVersion\": 1"));
        assertEquals(List.of(JsonFileLibraryRepository.DATA_FILE_NAME), fileNames(tempDir));

        LibraryData loaded = repository.load();
        assertEquals(1, loaded.getBooks().size());
        Book book = loaded.getBooks().get(0);
        assertEquals("B001", book.getId());
        assertEquals("Java编程思想", book.getTitle());
        assertFalse(book.isAvailable());
        assertEquals("S001", book.getBorrowerId());
        assertEquals(date(2026, 3, 1, 10, 0), book.getBorrowDate());
        assertEquals(date(2026, 4, 30, 10, 0), book.getDueDate());

        User user = loaded.getUsers().get(0);
        assertInstanceOf(Student.class, user);
        assertEquals("张三", user.getName());
        assertEquals(0, user.getBorrowedCount(), "派生计数由 service 加载时重建");
    }

    @Test
    @DisplayName("第二次保存会把上一版主文件复制为备份，主文件始终是最新版本")
    void secondSaveKeepsPreviousVersionAsBackup() throws IOException {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir.resolve("nested/data"));

        repository.save(snapshot("第一版"));
        assertFalse(Files.exists(repository.getBackupFile()));

        repository.save(snapshot("第二版"));

        assertEquals("第二版", repository.load().getBooks().get(0).getTitle());
        LibraryJsonCodec codec = new LibraryJsonCodec();
        String backup = Files.readString(repository.getBackupFile(), StandardCharsets.UTF_8);
        assertEquals("第一版", codec.decode(backup).getBooks().get(0).getTitle());
        assertEquals(List.of("library.json", "library.json.bak"), fileNames(repository.getDataDir()));
    }

    @Test
    @DisplayName("主文件损坏时回退到备份、修复主文件，并且不覆盖好备份")
    void corruptedMainFallsBackToBackupAndRepairsMainFile() throws IOException {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir);
        repository.save(snapshot("第一版"));
        repository.save(snapshot("第二版"));
        String backupBefore = Files.readString(repository.getBackupFile(), StandardCharsets.UTF_8);
        Files.writeString(repository.getDataFile(), "{ 这不是合法JSON", StandardCharsets.UTF_8);

        LibraryData recovered = repository.load();

        assertEquals("第一版", recovered.getBooks().get(0).getTitle());
        String repairedMain = Files.readString(repository.getDataFile(), StandardCharsets.UTF_8);
        assertFalse(repairedMain.startsWith("{ 这不是合法JSON"));
        assertEquals("第一版", repository.load().getBooks().get(0).getTitle());
        assertEquals(backupBefore, Files.readString(repository.getBackupFile(), StandardCharsets.UTF_8));
        assertEquals(List.of("library.json", "library.json.bak"), fileNames(tempDir));
    }

    @Test
    @DisplayName("主文件缺失但备份存在时从备份恢复并重建主文件")
    void missingMainRecoversFromBackup() throws IOException {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir);
        repository.save(snapshot("第一版"));
        repository.save(snapshot("第二版"));
        Files.delete(repository.getDataFile());

        LibraryData recovered = repository.load();

        assertEquals("第一版", recovered.getBooks().get(0).getTitle());
        assertTrue(Files.exists(repository.getDataFile()));
        assertEquals("第一版", repository.load().getBooks().get(0).getTitle());
    }

    @Test
    @DisplayName("主文件损坏且备份也损坏时抛出带明确原因的异常")
    void corruptedMainAndBackupThrowClearError() throws IOException {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir);
        repository.save(snapshot("第一版"));
        repository.save(snapshot("第二版"));
        Files.writeString(repository.getDataFile(), "{broken-main", StandardCharsets.UTF_8);
        Files.writeString(repository.getBackupFile(), "{broken-backup", StandardCharsets.UTF_8);

        IllegalStateException error = assertThrows(IllegalStateException.class, repository::load);

        assertTrue(error.getMessage().contains("备份不可用"));
        assertTrue(error.getCause() != null, "应保留备份解析失败的原因");
    }

    @Test
    @DisplayName("主文件损坏且没有备份时抛出明确异常，不伪造恢复结果")
    void corruptedMainWithoutBackupThrowsClearError() throws IOException {
        Path dataDir = tempDir.resolve("broken");
        Files.createDirectories(dataDir);
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(dataDir);
        Files.writeString(repository.getDataFile(), "{broken", StandardCharsets.UTF_8);

        IllegalStateException error = assertThrows(IllegalStateException.class, repository::load);

        assertTrue(error.getMessage().contains("没有可用备份"));
        assertFalse(Files.exists(repository.getBackupFile()));
    }

    @Test
    @DisplayName("空快照可以保存并读回，用于清空后的持久化")
    void emptySnapshotCanBeSavedAndLoaded() {
        JsonFileLibraryRepository repository = new JsonFileLibraryRepository(tempDir);
        repository.save(LibraryData.empty());

        LibraryData loaded = repository.load();

        assertTrue(loaded.getBooks().isEmpty());
        assertTrue(loaded.getUsers().isEmpty());
        assertTrue(Files.exists(repository.getDataFile()));
    }
}
