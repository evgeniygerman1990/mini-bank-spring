package german.dev.dao.jdbc;

import german.dev.config.JdbcConnectionFactory;
import lombok.Getter;
import java.sql.Connection;
import java.sql.SQLException;

import org.springframework.jdbc.datasource.DataSourceUtils;
import javax.sql.DataSource;

public final class JdbcConnectionScope implements AutoCloseable {

    @Getter
    private final Connection connection;

    private final boolean ownsConnection;

    private final DataSource dataSource;

    public JdbcConnectionScope(Connection connection, boolean ownsConnection) {
        if(connection == null) {
            throw new IllegalArgumentException("Соединение отсутствует");
        }
        this.connection = connection;
        this.ownsConnection = ownsConnection;
        this.dataSource = null;
    }

    private JdbcConnectionScope(DataSource dataSource) {
        if(dataSource == null) {
            throw new IllegalArgumentException("DataSource не может быть null");
        }
        this.dataSource = dataSource;
        this.connection = DataSourceUtils.getConnection(dataSource);
        this.ownsConnection = false;
    }

    @Override
    public void close() throws SQLException {
        if(dataSource != null) {
            DataSourceUtils.releaseConnection(connection, dataSource);
        } else if(ownsConnection) {
            connection.close();
        }
    }
    public static JdbcConnectionScope open(JdbcConnectionFactory factory) throws SQLException {
        Connection currentConnection = JdbcTransactionContext.getConnection();
        if (currentConnection != null) {
            return new JdbcConnectionScope(currentConnection, false);
        }
        return new JdbcConnectionScope(factory.getConnection(), true);
    }

    public static JdbcConnectionScope open(DataSource dataSource) {
        return new JdbcConnectionScope(dataSource);
    }
}
