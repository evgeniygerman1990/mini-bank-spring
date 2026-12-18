package german.dev.util;

import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertThrows;

class QueryLoaderTest {

    private final QueryLoader queryLoader = new QueryLoader();

    @Test
    void shouldLoadQueryFromClasspath() {
        String query = queryLoader.load("sql/query-loader-test.sql");

        assertEquals(
                "SELECT 'Тестовый запрос' AS message;",
                query.strip()
        );
    }

    @Test
    void shouldThrowExceptionWhenQueryFileDoesNotExist() {
        String path = "sql/non-existing-query.sql";

        IllegalStateException exception = assertThrows(
                IllegalStateException.class,
                () -> queryLoader.load(path)
        );

        assertEquals(
                "Не удалось загрузить запрос: " + path,
                exception.getMessage()
        );

        assertInstanceOf(IOException.class, exception.getCause());
    }
}