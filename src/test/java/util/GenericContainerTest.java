package util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import model.Book;
import model.BookCategory;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

/**
 * GenericContainer&lt;T&gt; 泛型容器测试：不同类型实例、增删、重复元素、空值与快照隔离。
 */
class GenericContainerTest {

    @Test
    @DisplayName("构造时保存容器名称与空列表，名称为 null 抛出 NullPointerException")
    void constructorStoresNameAndRejectsNull() {
        GenericContainer<String> container = new GenericContainer<>("字符串容器");
        assertEquals("字符串容器", container.getName());
        assertEquals(0, container.size());
        assertTrue(container.getElements().isEmpty());

        NullPointerException error = assertThrows(NullPointerException.class,
                () -> new GenericContainer<Book>(null));
        assertTrue(error.getMessage().contains("容器名称"));
    }

    @Test
    @DisplayName("add 按加入顺序保存元素，允许重复，拒绝 null")
    void addKeepsOrderAllowsDuplicatesAndRejectsNull() {
        GenericContainer<String> container = new GenericContainer<>("重复元素");
        assertFalse(container.add(null));
        assertTrue(container.add("A"));
        assertTrue(container.add("B"));
        assertTrue(container.add("A"));
        assertEquals(3, container.size());
        assertEquals(List.of("A", "B", "A"), container.getElements());
    }

    @Test
    @DisplayName("remove 删除第一个 equals 匹配元素；不存在或 null 返回 false")
    void removeDeletesFirstMatchingElement() {
        GenericContainer<String> container = new GenericContainer<>("删除测试");
        container.add("A");
        container.add("B");
        container.add("A");

        assertTrue(container.remove("A"));
        assertEquals(2, container.size());
        assertEquals(List.of("B", "A"), container.getElements());
        assertFalse(container.remove("Z"));
        assertFalse(container.remove(null));
        assertTrue(container.remove("A"));
        assertTrue(container.remove("B"));
        assertEquals(0, container.size());
    }

    @Test
    @DisplayName("getElements 返回新的快照列表，修改快照不影响容器内部")
    void getElementsReturnsDefensiveSnapshot() {
        GenericContainer<String> container = new GenericContainer<>("快照测试");
        container.add("X");
        container.add("Y");

        List<String> snapshot = container.getElements();
        List<String> second = container.getElements();
        assertNotSame(snapshot, second);
        snapshot.clear();
        snapshot.add("Z");
        assertEquals(2, container.size());
        assertEquals(List.of("X", "Y"), container.getElements());
        assertTrue(container.getElements().stream().noneMatch("Z"::equals));
    }

    @Test
    @DisplayName("同一个泛型类可实例化为不同元素类型，类型安全地保存 Book 与 Integer")
    void genericContainerWorksWithDifferentElementTypes() {
        GenericContainer<Book> books = new GenericContainer<>("图书容器");
        Book book = new Book("B001", "Java编程思想", "Bruce Eckel", "978-7-111-21382-6", BookCategory.TEXTBOOK);
        assertTrue(books.add(book));
        assertEquals(1, books.size());
        assertEquals("Java编程思想", books.getElements().get(0).getTitle());

        GenericContainer<Integer> numbers = new GenericContainer<>("数字容器");
        for (int i = 1; i <= 150; i++) {
            assertTrue(numbers.add(i));
        }
        assertEquals(150, numbers.size());
        assertTrue(numbers.remove(100));
        assertEquals(149, numbers.size());
        assertFalse(numbers.getElements().contains(100));
    }
}
