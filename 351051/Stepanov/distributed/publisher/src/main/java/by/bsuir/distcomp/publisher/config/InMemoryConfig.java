package by.bsuir.distcomp.publisher.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.TransactionStatus;
import org.springframework.transaction.support.SimpleTransactionStatus;

/**
 * Конфигурация профиля «inmemory» (Task310).
 * Аннотации @Transactional на сервисах требуют менеджера транзакций; при работе без базы
 * данных подставляется менеджер-заглушка, не выполняющий никаких действий.
 */
@Configuration
@Profile("inmemory")
public class InMemoryConfig {

    @Bean
    public PlatformTransactionManager transactionManager() {
        return new PlatformTransactionManager() {
            @Override
            public TransactionStatus getTransaction(TransactionDefinition definition) {
                return new SimpleTransactionStatus();
            }

            @Override public void commit(TransactionStatus status) { }

            @Override public void rollback(TransactionStatus status) { }
        };
    }
}
