package architecture;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import app.LibrarySystem;
import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.stream.Collectors;
import manager.BookManager;
import manager.UserManager;
import model.Book;
import model.User;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import service.LibraryService;
import ui.Menu;

/**
 * 轻量三层架构约束测试：防止后续重构把数据层依赖重新带回表现层，或把数组从指导书要求的管理类中移走。
 */
class LayeringTest {

    @Test
    @DisplayName("表现层与入口的字段和构造参数不直接依赖 manager 包")
    void presentationDoesNotExposeManagers() {
        for (Class<?> type : new Class<?>[]{Menu.class, LibrarySystem.class}) {
            for (Field field : type.getDeclaredFields()) {
                assertFalse(field.getType().getName().startsWith("manager."),
                        type.getSimpleName() + " 不应持有数据层字段: " + field);
            }
            for (Constructor<?> constructor : type.getDeclaredConstructors()) {
                for (Class<?> parameter : constructor.getParameterTypes()) {
                    assertFalse(parameter.getName().startsWith("manager."),
                            type.getSimpleName() + " 的构造参数不应暴露数据层: " + constructor);
                }
            }
        }
    }

    @Test
    @DisplayName("业务层只持有两个管理类依赖，不直接持有数组存储")
    void serviceCoordinatesManagersWithoutArrayStorage() {
        Set<Class<?>> fieldTypes = Arrays.stream(LibraryService.class.getDeclaredFields())
                .map(Field::getType)
                .collect(Collectors.toSet());

        assertEquals(new HashSet<>(Arrays.asList(BookManager.class, UserManager.class)), fieldTypes);
        for (Field field : LibraryService.class.getDeclaredFields()) {
            assertFalse(field.getType().isArray(), "数组应保留在数据层管理类中");
        }
    }

    @Test
    @DisplayName("数组管理类保留指导书要求的数组、计数与容量常量")
    void managersKeepGuideRequiredArrays() throws NoSuchFieldException, NoSuchMethodException {
        assertEquals(Book[].class, BookManager.class.getDeclaredField("books").getType());
        assertEquals(int.class, BookManager.class.getDeclaredField("bookCount").getType());
        assertEquals(int.class, BookManager.class.getDeclaredField("MAX_BOOKS").getType());
        assertEquals(User[].class, UserManager.class.getDeclaredField("users").getType());
        assertEquals(int.class, UserManager.class.getDeclaredField("userCount").getType());
        assertEquals(int.class, UserManager.class.getDeclaredField("MAX_USERS").getType());
        assertNotNull(BookManager.class.getDeclaredMethod("borrowBook", String.class, User.class));
        assertNotNull(UserManager.class.getDeclaredMethod("searchUsersByName", String.class));
    }
}
