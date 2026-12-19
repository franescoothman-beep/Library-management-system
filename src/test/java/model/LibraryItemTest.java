package model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@DisplayName("LibraryItem / BookCategory：公共属性、抽象多态与对象计数")
class LibraryItemTest {

    @Test
    @DisplayName("新建图书：公共属性初始化正确，默认可借阅")
    void newBookHasExpectedDefaults() {
        Book book = new Book("B001", "Java编程思想", "Bruce Eckel", "9787111213826", BookCategory.TEXTBOOK);

        assertEquals("B001", book.getId());
        assertEquals("Java编程思想", book.getTitle());
        assertEquals("Bruce Eckel", book.getAuthor());
        assertEquals("9787111213826", book.getISBN());
        assertEquals(BookCategory.TEXTBOOK, book.getCategory());
        assertEquals(0, book.getPageCount());
        assertTrue(book.isAvailable());
        assertEquals("图书", book.getType());
    }

    @Test
    @DisplayName("每创建一个物品对象，静态计数 totalItems 加一")
    void totalItemsIncrementsPerCreatedItem() {
        int before = LibraryItem.getTotalItems();

        Book first = new Book("B100", "数据结构", "严蔚敏", "9787302147510", BookCategory.TEXTBOOK);
        Book second = new Book("B101", "三体", "刘慈欣", "", BookCategory.FICTION);
        LibraryItem other = new LibraryItem("M001", "阅览室座位") {
            @Override
            public String getType() {
                return "其他";
            }

            @Override
            public String getDetails() {
                return "【其他】" + title;
            }
        };

        assertNotNull(first);
        assertNotNull(second);
        assertEquals(before + 3, LibraryItem.getTotalItems());
        assertEquals("其他", other.getType());
    }

    @Test
    @DisplayName("通过基类引用调用抽象方法体现多态")
    void polymorphicCallsThroughBaseReference() {
        LibraryItem book = new Book("B002", "算法导论", "Cormen", "", BookCategory.REFERENCE_BOOK);
        LibraryItem equipment = new LibraryItem("E001", "投影仪") {
            @Override
            public String getType() {
                return "设备";
            }

            @Override
            public String getDetails() {
                return "【设备】" + title + "（" + id + "）";
            }
        };

        assertEquals("图书", book.getType());
        assertTrue(book.getDetails().startsWith("【图书】"));
        assertEquals("设备", equipment.getType());
        assertEquals("【设备】投影仪（E001）", equipment.getDetails());
    }

    @Test
    @DisplayName("setAvailable / setId / setTitle 可修改公共属性")
    void settersUpdateCommonProperties() {
        Book book = new Book("B003", "旧书名", "作者", "ISBN", BookCategory.FICTION);

        book.setAvailable(false);
        book.setId("B300");
        book.setTitle("新书名");

        assertFalse(book.isAvailable());
        assertEquals("B300", book.getId());
        assertEquals("新书名", book.getTitle());
    }

    @Test
    @DisplayName("id / title 为 null 或空白时构造抛出 IllegalArgumentException")
    void constructorRejectsBlankIdAndTitle() {
        assertThrows(IllegalArgumentException.class,
                () -> new Book(null, "书名", "作者", "", BookCategory.FICTION));
        assertThrows(IllegalArgumentException.class,
                () -> new Book("   ", "书名", "作者", "", BookCategory.FICTION));
        assertThrows(IllegalArgumentException.class,
                () -> new Book("B004", null, "作者", "", BookCategory.FICTION));
        assertThrows(IllegalArgumentException.class,
                () -> new Book("B004", "", "作者", "", BookCategory.FICTION));
    }

    @Test
    @DisplayName("setId / setTitle 同样拒绝空白值")
    void settersRejectBlankValues() {
        Book book = new Book("B005", "有效书名", "作者", "", BookCategory.FICTION);

        assertThrows(IllegalArgumentException.class, () -> book.setId(" "));
        assertThrows(IllegalArgumentException.class, () -> book.setTitle(null));
        assertEquals("B005", book.getId());
        assertEquals("有效书名", book.getTitle());
    }

    @Test
    @DisplayName("Book 属性 setter：作者、ISBN、分类、页数")
    void bookSpecificSetters() {
        Book book = new Book("B006", "C程序设计语言", "K&R", "9787111128069", BookCategory.TEXTBOOK);

        book.setAuthor("Brian Kernighan");
        book.setISBN("978-7-111-12806-9");
        book.setCategory(BookCategory.PERIODICAL);
        book.setPageCount(274);

        assertEquals("Brian Kernighan", book.getAuthor());
        assertEquals("978-7-111-12806-9", book.getISBN());
        assertEquals(BookCategory.PERIODICAL, book.getCategory());
        assertEquals(274, book.getPageCount());

        assertThrows(IllegalArgumentException.class, () -> book.setPageCount(-1));
        assertEquals(274, book.getPageCount());
    }

    @Test
    @DisplayName("作者 / ISBN 为 null 时归一化为空字符串，不抛异常")
    void nullAuthorAndIsbnBecomeEmptyStrings() {
        Book book = new Book("B007", "无名之书", null, null, null);

        assertEquals("", book.getAuthor());
        assertEquals("", book.getISBN());
        assertNullCategory(book);
    }

    private static void assertNullCategory(Book book) {
        assertEquals(null, book.getCategory());
    }

    @Test
    @DisplayName("BookCategory 包含四种分类及对应中文显示名")
    void categoriesHaveDisplayNames() {
        Set<BookCategory> expected = EnumSet.of(
                BookCategory.TEXTBOOK, BookCategory.REFERENCE_BOOK,
                BookCategory.FICTION, BookCategory.PERIODICAL);

        assertEquals(expected, EnumSet.allOf(BookCategory.class));
        assertEquals("教材类", BookCategory.TEXTBOOK.getDisplayName());
        assertEquals("参考书类", BookCategory.REFERENCE_BOOK.getDisplayName());
        assertEquals("小说类", BookCategory.FICTION.getDisplayName());
        assertEquals("期刊类", BookCategory.PERIODICAL.getDisplayName());
    }

    @Test
    @DisplayName("getDetails 在馆状态包含书名、作者、ISBN、分类与在馆可借")
    void detailsForAvailableBook() {
        Book book = new Book("B008", "红楼梦", "曹雪芹", "9787020002207", BookCategory.FICTION);
        book.setPageCount(1606);

        String details = book.getDetails();

        assertTrue(details.contains("ID：B008"));
        assertTrue(details.contains("书名：红楼梦"));
        assertTrue(details.contains("作者：曹雪芹"));
        assertTrue(details.contains("ISBN：9787020002207"));
        assertTrue(details.contains("分类：小说类"));
        assertTrue(details.contains("页数：1606"));
        assertTrue(details.contains("在馆可借"));
    }

    @Test
    @DisplayName("getDetails 对未填写信息与不可借状态给出可读占位")
    void detailsForIncompleteUnavailableBook() {
        Book book = new Book("B009", "内部资料", null, null, null);
        book.setAvailable(false);

        String details = book.getDetails();

        assertTrue(details.contains("作者：未填写"));
        assertTrue(details.contains("ISBN：未填写"));
        assertTrue(details.contains("分类：未指定"));
        assertTrue(details.contains("不可借阅"));
    }
}

