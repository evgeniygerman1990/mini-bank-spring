package german.dev.config;

import german.dev.dao.hibernate.HibernateAccountRepository;
import german.dev.dao.hibernate.HibernateTransferRepository;
import german.dev.dao.jdbc.JdbcAccountRepository;
import german.dev.dao.jdbc.JdbcTransferRepository;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import german.dev.validation.TransferValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

import javax.sql.DataSource;

@Configuration
public class RepositoryConfig {

    @Bean
    @Profile(PersistenceModes.JDBC)
    public AccountRepository jdbcAccountRepository(DataSource dataSource) {
        return new JdbcAccountRepository(dataSource);
    }

    @Bean
    @Profile(PersistenceModes.JDBC)
    public TransferRepository jdbcTransferRepository(DataSource dataSource, TransferValidator transferValidator) {
        return new JdbcTransferRepository(dataSource, transferValidator);
    }

    @Bean
    @Profile(PersistenceModes.HIBERNATE)
    public AccountRepository hibernateAccountRepository() {
        return new HibernateAccountRepository();
    }

    @Bean
    @Profile(PersistenceModes.HIBERNATE)
    public TransferRepository hibernateTransferRepository(TransferValidator transferValidator) {
        return new HibernateTransferRepository(transferValidator);
    }
}
