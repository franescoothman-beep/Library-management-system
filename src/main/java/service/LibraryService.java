package service;

import model.Book;
import model.User;
import repository.LibraryData;
import repository.LibraryRepository;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * 图书馆业务服务：轻量三层中的 service 层。
 *
 * <p>职责：启动时从 repository 加载数据并恢复跨实体一致性；对 ui 层提供查询、
 * 馆藏/用户维护与借还操作；每次成功变更后把完整快照交回 repository 保存。
 * 借阅资格、借期、罚款等规则仍由 model 层领域对象负责。</p>
 *
 * <p>阶段2内部使用 List 线性查找，便于后续阶段3替换为 Map 索引并对比复杂度。</p>
 */
public class LibraryService {

    private final LibraryRepository repository;
    private final List<Book> books = new ArrayList<>();
    private final List<User> users = new ArrayList<>();

    /**
     * 创建服务并从仓储加载馆藏。首次运行且尚无数据时得到空馆藏。
     *
     * @throws IllegalStateException 数据中的借阅者不存在、借阅数量超限或 ID 重复时抛出
     */
    public LibraryService(LibraryRepository repository) {
        this.repository = Objects.requireNonNull(repository, "仓储不能为空");
        loadFromRepository();
    }

    /**
     * 加载快照并重建一致性：
     * 用户借阅数量不取自存储，而是根据“哪些图书当前借给了该用户”重新累计；
     * 同时把每本借出图书的 borrower 引用重新绑定到内存中的用户对象。
     */
    private void loadFromRepository() {
        LibraryData data = repository.load();
        books.clear();
        users.clear();
        for (User user : data.getUsers()) {
            if (user == null) {
                throw new IllegalStateException("馆藏数据不一致：存在空用户记录");
            }
            if (findUserInList(user.getId()) != null) {
                throw new IllegalStateException("馆藏数据不一致：用户ID重复 " + user.getId());
            }
            // 不信任仓储对象上的派生计数，统一先归零再按借出图书重建
            user.resetBorrowedCount();
            users.add(user);
        }
        for (Book book : data.getBooks()) {
            if (book == null) {
                throw new IllegalStateException("馆藏数据不一致：存在空图书记录");
            }
            if (findBookInList(book.getId()) != null) {
                throw new IllegalStateException("馆藏数据不一致：图书ID重复 " + book.getId());
            }
            String borrowerId = book.getBorrowerId();
            if (borrowerId != null && !borrowerId.isBlank()) {
                User borrower = findUserInList(borrowerId);
                if (borrower == null) {
                    throw new IllegalStateException("馆藏数据不一致：图书 " + book.getId()
                            + " 的借阅者 " + borrowerId + " 不存在");
                }
                // 重新绑定 transient 的 borrower 引用，日期沿用持久化数据
                book.restoreBorrowState(borrowerId, book.getBorrowDate(), book.getDueDate(), borrower);
                if (!borrower.borrowItem()) {
                    throw new IllegalStateException("馆藏数据不一致：用户 " + borrowerId
                            + " 的借阅数量超过上限 " + borrower.getMaxBorrowLimit());
                }
            }
            books.add(book);
        }
    }

    /**
     * 返回只读馆藏列表（列表不可增删，元素仍由 service 统一维护）。
     */
    public List<Book> getBooks() {
        return Collections.unmodifiableList(books);
    }

    /**
     * 返回只读用户列表。
     */
    public List<User> getUsers() {
        return Collections.unmodifiableList(users);
    }

    public boolean isEmpty() {
        return books.isEmpty() && users.isEmpty();
    }

    public Optional<Book> findBookById(String bookId) {
        return Optional.ofNullable(findBookInList(bookId));
    }

    public Optional<User> findUserById(String userId) {
        return Optional.ofNullable(findUserInList(userId));
    }

    /**
     * 新增图书并持久化。
     *
     * @return 新增成功返回 true；ID 已存在返回 false
     * @throws IllegalArgumentException 图书为 null 或已处于借出状态时抛出
     */
    public boolean addBook(Book book) {
        if (book == null) {
            throw new IllegalArgumentException("新增图书不能为空");
        }
        if (book.getBorrowerId() != null) {
            throw new IllegalArgumentException("新增图书必须为未借出状态：" + book.getId());
        }
        if (findBookInList(book.getId()) != null) {
            return false;
        }
        books.add(book);
        persistOrRollback(() -> books.remove(book));
        return true;
    }

    /**
     * 新增用户并持久化。
     *
     * @return 新增成功返回 true；ID 已存在返回 false
     * @throws IllegalArgumentException 用户为 null 或已带有借阅数量时抛出
     */
    public boolean addUser(User user) {
        if (user == null) {
            throw new IllegalArgumentException("新增用户不能为空");
        }
        if (user.getBorrowedCount() != 0) {
            throw new IllegalArgumentException("新增用户不能已有借阅记录：" + user.getId());
        }
        if (findUserInList(user.getId()) != null) {
            return false;
        }
        users.add(user);
        persistOrRollback(() -> users.remove(user));
        return true;
    }

    /**
     * 移除图书并持久化；图书不存在或当前已借出时返回 false。
     */
    public boolean removeBook(String bookId) {
        Book book = findBookInList(bookId);
        if (book == null || book.getBorrowerId() != null) {
            return false;
        }
        int index = books.indexOf(book);
        books.remove(index);
        persistOrRollback(() -> books.add(index, book));
        return true;
    }

    /**
     * 移除用户并持久化；用户不存在或仍借有图书时返回 false。
     */
    public boolean removeUser(String userId) {
        User user = findUserInList(userId);
        if (user == null) {
            return false;
        }
        for (Book book : books) {
            if (user.getId().equals(book.getBorrowerId())) {
                return false;
            }
        }
        int index = users.indexOf(user);
        users.remove(index);
        persistOrRollback(() -> users.add(index, user));
        return true;
    }

    /**
     * 借书：业务规则由 {@link Book#borrow(User, Date)} 判断，成功后立即持久化。
     *
     * @return 借阅成功返回 true；用户/图书不存在、已借出、达到上限、学生借参考书等返回 false
     */
    public boolean borrowBook(String userId, String bookId, Date borrowDate) {
        User user = findUserInList(userId);
        Book book = findBookInList(bookId);
        if (user == null || book == null) {
            return false;
        }
        if (!book.borrow(user, borrowDate)) {
            return false;
        }
        persistOrRollback(() -> book.returnItem(borrowDate));
        return true;
    }

    /**
     * 还书：成功后立即持久化。罚款金额由调用方在归还前用
     * {@link #calculateFine(String, Date)} 计算并另行处理。
     *
     * @return 归还成功返回 true；图书不存在、未借出或归还日期为空返回 false
     */
    public boolean returnBook(String bookId, Date returnDate) {
        Book book = findBookInList(bookId);
        if (book == null || book.getBorrowerId() == null || returnDate == null) {
            return false;
        }
        String borrowerId = book.getBorrowerId();
        Date borrowDate = book.getBorrowDate();
        Date dueDate = book.getDueDate();
        User borrower = findUserInList(borrowerId);
        if (!book.returnItem(returnDate)) {
            return false;
        }
        persistOrRollback(() -> {
            book.restoreBorrowState(borrowerId, borrowDate, dueDate, borrower);
            if (borrower != null) {
                borrower.borrowItem();
            }
        });
        return true;
    }

    /**
     * 计算指定图书截至 currentDate 的逾期罚款；图书不存在返回 0.0。
     */
    public double calculateFine(String bookId, Date currentDate) {
        Book book = findBookInList(bookId);
        return book == null ? 0.0 : book.calculateFine(currentDate);
    }

    private Book findBookInList(String bookId) {
        if (bookId == null) {
            return null;
        }
        for (Book book : books) {
            if (book.getId().equals(bookId)) {
                return book;
            }
        }
        return null;
    }

    private User findUserInList(String userId) {
        if (userId == null) {
            return null;
        }
        for (User user : users) {
            if (user.getId().equals(userId)) {
                return user;
            }
        }
        return null;
    }

    private void persist() {
        repository.save(new LibraryData(books, users));
    }

    /**
     * 保存失败时回滚内存中的变更，保证内存状态与磁盘上的旧数据一致。
     */
    private void persistOrRollback(Runnable rollback) {
        try {
            persist();
        } catch (RuntimeException e) {
            rollback.run();
            throw e;
        }
    }
}
