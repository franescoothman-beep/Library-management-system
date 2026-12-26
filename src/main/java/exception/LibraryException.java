package exception;

/**
 * 图书馆业务异常基类（受检异常）。
 *
 * <p>所有可恢复的业务失败都通过该异常体系表达，调用方必须显式处理，
 * 避免使用返回 {@code null}/{@code false} 掩盖失败原因。</p>
 */
public class LibraryException extends Exception {

    private static final long serialVersionUID = 1L;

    /**
     * 使用错误描述构造业务异常。
     *
     * @param message 面向调用方或用户的错误描述
     */
    public LibraryException(String message) {
        super(message);
    }
}
