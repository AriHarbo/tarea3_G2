
package com.example.menu.emissionpoint.infrastructure;

import com.example.menu.emissionpoint.domain.ManageEmissionPointsUseCase;
import com.example.menu.emissionpoint.domain.EmissionPointRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Registers emission point use cases. */
@Configuration(proxyBeanMethods = false)
public class EmissionPointConfig {

    @Bean
    public ManageEmissionPointsUseCase manageEmissionPointsUseCase(
            EmissionPointRepository repository
    ) {
        return new ManageEmissionPointsUseCase(repository);
    }
}
