package io.github.corbetteweb.psisandbox;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:azure-schema;MODE=MSSQLServer;DB_CLOSE_DELAY=-1;DB_CLOSE_ON_EXIT=FALSE",
        "spring.datasource.username=sa",
        "spring.flyway.enabled=true",
        "spring.jpa.hibernate.ddl-auto=validate"
})
class AzureSchemaMigrationTests {

    @Autowired
    JdbcTemplate jdbcTemplate;

    @Test
    void migrationCreatesSchemaThatHibernateCanValidate() {
        Integer tableCount = jdbcTemplate.queryForObject(
                "select count(*) from information_schema.tables where lower(table_name) = 'widgets'",
                Integer.class);

        assertThat(tableCount).isEqualTo(1);
    }
}
