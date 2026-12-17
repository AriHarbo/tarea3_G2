
package com.example.menu.establishment.infrastructure;

import com.example.menu.establishment.application.ListEstablishmentsUseCase;
import com.example.menu.establishment.application.ManageEstablishmentsUseCase;
import com.example.menu.establishment.domain.EstablishmentRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers establishment use cases. */
@Configuration(proxyBeanMethods = false)
public class EstablishmentConfig {

    @Bean
    public ListEstablishmentsUseCase listEstablishmentsUseCase(
            EstablishmentRepository repository
    ) {
        return new ListEstablishmentsUseCase(repository);
    }

    @Bean
    public ManageEstablishmentsUseCase manageEstablishmentsUseCase(
            EstablishmentRepository repository
    ) {
        return new ManageEstablishmentsUseCase(repository);
    }
}
