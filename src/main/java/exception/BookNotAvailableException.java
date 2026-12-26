package exception;

/**
 * 图书不可借阅异常：图书已借出、角色不允许借阅或用户不满足借阅条件时抛出。
 */
public class BookNotAvailableException extends LibraryException {

    private static final long serialVersionUID = 1L;

    /**
     * @param bookId 不可借阅的图书编号
     */
    public BookNotAvailableException(String bookId) {
        super("图书不可借阅，图书ID：" + bookId);
    }
}
