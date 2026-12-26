package exception;

/**
 * 图书不存在异常：根据编号找不到对应图书时抛出。
 */
public class BookNotFoundException extends LibraryException {

    private static final long serialVersionUID = 1L;

    /**
     * @param bookId 未找到的图书编号
     */
    public BookNotFoundException(String bookId) {
        super("未找到图书，图书ID：" + bookId);
    }
}
