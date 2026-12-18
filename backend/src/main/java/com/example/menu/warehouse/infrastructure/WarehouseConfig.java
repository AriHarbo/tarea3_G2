
package com.example.menu.warehouse.infrastructure;

import com.example.menu.warehouse.application.ListWarehousesUseCase;
import com.example.menu.warehouse.application.ManageWarehousesUseCase;
import com.example.menu.warehouse.domain.WarehouseRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 - Wires the warehouse use cases as beans.
 */
@Configuration(proxyBeanMethods = false)
public class WarehouseConfig {

    @Bean
    public ListWarehousesUseCase listWarehousesUseCase(
            WarehouseRepository repository
    ) {
        return new ListWarehousesUseCase(repository);
    }

    @Bean
    public ManageWarehousesUseCase manageWarehousesUseCase(
            WarehouseRepository repository
    ) {
        return new ManageWarehousesUseCase(repository);
    }
}
