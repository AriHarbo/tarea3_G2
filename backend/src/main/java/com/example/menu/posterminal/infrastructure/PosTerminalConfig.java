
package com.example.menu.posterminal.infrastructure;

import com.example.menu.posterminal.application.ListPosTerminalsUseCase;
import com.example.menu.posterminal.application.ManagePosTerminalsUseCase;
import com.example.menu.posterminal.domain.PosTerminalRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 - Wires the POS terminal use cases as beans.
 */
@Configuration(proxyBeanMethods = false)
public class PosTerminalConfig {

    @Bean
    public ListPosTerminalsUseCase listPosTerminalsUseCase(
            PosTerminalRepository repository
    ) {
        return new ListPosTerminalsUseCase(repository);
    }

    @Bean
    public ManagePosTerminalsUseCase managePosTerminalsUseCase(
            PosTerminalRepository repository
    ) {
        return new ManagePosTerminalsUseCase(repository);
    }
}
