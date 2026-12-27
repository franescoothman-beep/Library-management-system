package thread;

import java.util.Objects;
import java.util.concurrent.ThreadLocalRandom;
import model.Book;
import model.User;

/**
 * 线程不安全的借阅线程（阶段5教学演示）。
 *
 * <p>本类故意把“检查图书是否可借”和“修改借阅状态”拆成两步，并在两步之间休眠，
 * 以扩大竞态窗口、稳定复现多个线程同时借阅同一本图书的问题。它只用于对比演示，
 * 业务系统应使用 {@link SafeBorrowThread} 的加锁方式或 {@code Book#borrow} 的完整借阅流程。</p>
 */
public class BorrowThread extends Thread {

    /** 随机初始休眠上限（毫秒）：模拟网络延迟和线程调度差异。 */
    static final long MAX_INITIAL_DELAY_MILLIS = 100L;

    /** 检查与修改之间的处理耗时（毫秒）：故意放大竞态窗口。 */
    static final long PROCESSING_DELAY_MILLIS = 400L;

    private final Book book;
    private final User user;

    /**
     * 创建不安全的借阅线程。
     *
     * @param name 线程名称
     * @param book 共享的图书对象
     * @param user 借阅用户
     */
    public BorrowThread(String name, Book book, User user) {
        super(name);
        this.book = Objects.requireNonNull(book, "图书不能为空");
        this.user = Objects.requireNonNull(user, "用户不能为空");
    }

    /**
     * 模拟一次不安全的借阅：随机休眠 → 检查可借 → 休眠 → 修改状态并输出结果。
     * 检查和修改不在同一把锁内，多个线程可能同时通过检查。
     */
    @Override
    public void run() {
        try {
            Thread.sleep(ThreadLocalRandom.current().nextLong(MAX_INITIAL_DELAY_MILLIS + 1));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println(getName() + " 被中断，借阅未完成。");
            return;
        }

        System.out.println(getName() + " 开始借阅《" + book.getTitle() + "》...");
        if (!book.isAvailable()) {
            System.out.println(getName() + " 借阅《" + book.getTitle() + "》失败：图书已被借出。");
            return;
        }

        try {
            Thread.sleep(PROCESSING_DELAY_MILLIS);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            System.out.println(getName() + " 被中断，借阅未完成。");
            return;
        }

        // 故意不重新检查图书状态：多个线程都可能到达这里并各自宣布借阅成功。
        if (user.borrowItem()) {
            book.setAvailable(false);
            book.setBorrowerId(user.getId());
            System.out.println(getName() + " 借阅《" + book.getTitle() + "》成功！");
        } else {
            System.out.println(getName() + " 借阅《" + book.getTitle() + "》失败：用户已达到借阅上限。");
        }
    }
}
