package exception;

/**
 * 用户不存在异常：根据编号找不到对应用户时抛出。
 */
public class UserNotFoundException extends LibraryException {

    private static final long serialVersionUID = 1L;

    /**
     * @param userId 未找到的用户编号
     */
    public UserNotFoundException(String userId) {
        super("未找到用户，用户ID：" + userId);
    }
}
