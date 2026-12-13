package com.example.menu.tenancy.infrastructure.persistence;

import com.example.menu.tenancy.api.TenantContext;
import com.example.menu.tenancy.api.TenantDescriptor;
import com.example.menu.tenancy.api.TenantSchemaExecutor;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.TransactionDefinition;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.function.Supplier;

/**
 * Runs transactional database work against the PostgreSQL schema of the current tenant.
 * Uses {@code SET LOCAL search_path} so the schema binding is strictly scoped to the transaction.
 */
@Component
public class PostgresTenantSchemaExecutor implements TenantSchemaExecutor {

    private final JdbcTemplate jdbcTemplate;
    private final TransactionTemplate readOnlyTemplate;
    private final TransactionTemplate writeTemplate;

    public PostgresTenantSchemaExecutor(
            JdbcTemplate jdbcTemplate,
            PlatformTransactionManager transactionManager) {
        this.jdbcTemplate = jdbcTemplate;
        this.readOnlyTemplate = new TransactionTemplate(transactionManager);
        this.readOnlyTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.readOnlyTemplate.setReadOnly(true);

        this.writeTemplate = new TransactionTemplate(transactionManager);
        this.writeTemplate.setPropagationBehavior(TransactionDefinition.PROPAGATION_REQUIRED);
        this.writeTemplate.setReadOnly(false);
    }

    @Override
    public <T> T executeReadOnly(Supplier<T> action) {
        return executeInTenantSchema(readOnlyTemplate, action);
    }

    @Override
    public <T> T executeWrite(Supplier<T> action) {
        return executeInTenantSchema(writeTemplate, action);
    }

    private <T> T executeInTenantSchema(TransactionTemplate template, Supplier<T> action) {
        String schemaName = TenantContext.require().schemaName();
        if (!TenantDescriptor.SCHEMA_NAME_PATTERN.matcher(schemaName).matches()) {
            throw new IllegalStateException("Unsafe tenant schema name");
        }
        return template.execute(status -> {
            jdbcTemplate.execute("SET LOCAL search_path TO \"" + schemaName + "\", public");
            return action.get();
        });
    }
}
