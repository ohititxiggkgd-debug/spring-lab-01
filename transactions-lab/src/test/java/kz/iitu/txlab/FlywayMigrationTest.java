package kz.iitu.txlab;

import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

import java.util.Arrays;

import static org.assertj.core.api.Assertions.assertThat;

/** Task E — schema versioning with Flyway. */
class FlywayMigrationTest extends AbstractTxTest {

    @Autowired Flyway flyway;

    @Test
    void allMigrationsAreAppliedInOrderOnAnEmptyDatabase() {
        var rows = jdbc.queryForList(
                "select \"version\", \"description\", \"success\" from \"flyway_schema_history\""
                        + " where \"version\" is not null order by \"installed_rank\"");
        rows.forEach(r -> System.out.println("flyway_schema_history: " + r));

        assertThat(rows).extracting(r -> r.get("version")).containsExactly("1", "2", "3", "4");
        assertThat(rows).allSatisfy(r -> assertThat(r.get("success")).isEqualTo(true));
    }

    @Test
    void runningMigrateAgainExecutesNothing() {
        var result = flyway.migrate();   // what happens on every restart of the application

        assertThat(result.migrationsExecuted).isZero();
        assertThat(Arrays.stream(flyway.info().pending()).map(MigrationInfo::getVersion)).isEmpty();
    }

    @Test
    void theNewIndexMigrationIsPresent() {
        Integer indexes = jdbc.queryForObject(
                "select count(*) from information_schema.indexes where index_name = 'IDX_ACCOUNTS_OWNER_NAME'",
                Integer.class);
        assertThat(indexes).isPositive();
        assertThat(jdbc.queryForObject("select status from accounts where owner_name = 'Alice'", String.class))
                .isEqualTo("ACTIVE");   // V2 added the column with its default
    }
}
