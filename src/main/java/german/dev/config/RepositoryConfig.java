package german.dev.config;

import german.dev.dao.jdbc.JdbcTransferRepository;
import org.springframework.context.annotation.Configuration;
import german.dev.dao.jdbc.JdbcAccountRepository;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Profile;
import german.dev.dao.hibernate.HibernateAccountRepository;
import german.dev.dao.hibernate.HibernateTransferRepository;

import javax.sql.DataSource;

@Configuration
public class RepositoryConfig {

    @Bean
    @Profile("jdbc")
    public AccountRepository jdbcAccountRepository(DataSource dataSource) {
        return new JdbcAccountRepository(dataSource);
    }

    @Bean
    @Profile("jdbc")
    public TransferRepository jdbcTransferRepository(DataSource dataSource) {
        return new JdbcTransferRepository(dataSource);
    }

    @Bean
    @Profile("hibernate")
    public AccountRepository hibernateAccountRepository() {
        return new HibernateAccountRepository();
    }

    @Bean
    @Profile("hibernate")
    public TransferRepository hibernateTransferRepository() {
        return new HibernateTransferRepository();
    }
}
