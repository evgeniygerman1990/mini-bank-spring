package german.dev.config;

import german.dev.dao.hibernate.HibernateAccountRepository;
import german.dev.dao.hibernate.HibernateTransferRepository;
import german.dev.repository.AccountRepository;
import german.dev.repository.TransferRepository;
import german.dev.validation.TransferValidator;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class RepositoryConfig {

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
