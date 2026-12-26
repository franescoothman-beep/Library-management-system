package exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * 阶段4异常契约测试：核对异常继承层次、受检属性与错误消息中的关键上下文。
 */
class ExceptionContractTest {

    @Test
    @DisplayName("LibraryException 是受检异常，四个业务异常均直接继承它")
    void exceptionHierarchyIsCheckedAndUnified() throws Exception {
        assertEquals(Exception.class, LibraryException.class.getSuperclass());
        assertTrue(LibraryException.class.getDeclaredConstructor(String.class) != null);
        for (Class<?> type : new Class<?>[] {
                BookNotFoundException.class,
                UserNotFoundException.class,
                BookNotAvailableException.class,
                BorrowLimitExceededException.class}) {
            assertEquals(LibraryException.class, type.getSuperclass());
        }
    }

    @Test
    @DisplayName("图书相关异常消息包含传入的图书编号")
    void bookExceptionMessagesContainBookId() {
        BookNotFoundException notFound = new BookNotFoundException("B404");
        assertInstanceOf(LibraryException.class, notFound);
        assertTrue(notFound.getMessage().contains("B404"));

        BookNotAvailableException unavailable = new BookNotAvailableException("B005");
        assertInstanceOf(LibraryException.class, unavailable);
        assertTrue(unavailable.getMessage().contains("B005"));
    }

    @Test
    @DisplayName("用户未找到异常消息包含用户编号，借阅上限异常消息同时包含用户编号与上限")
    void userExceptionMessagesContainContext() {
        UserNotFoundException notFound = new UserNotFoundException("S999");
        assertInstanceOf(LibraryException.class, notFound);
        assertTrue(notFound.getMessage().contains("S999"));

        BorrowLimitExceededException limit = new BorrowLimitExceededException("T001", 10);
        assertInstanceOf(LibraryException.class, limit);
        assertTrue(limit.getMessage().contains("T001"));
        assertTrue(limit.getMessage().contains("10"));
    }

    @Test
    @DisplayName("基础异常保留带消息构造方法，业务异常可作为 LibraryException 统一捕获")
    void baseExceptionCarriesMessageAndCatchesSubtypes() {
        LibraryException base = new LibraryException("基础异常消息");
        assertEquals("基础异常消息", base.getMessage());
        LibraryException caught = assertThrows(LibraryException.class, () -> {
            throw new BookNotAvailableException("B001");
        });
        assertInstanceOf(BookNotAvailableException.class, caught);
    }
}
