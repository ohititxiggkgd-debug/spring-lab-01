package kz.iitu.txlab;

import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;

/**
 * The tests are deliberately NOT @Transactional: they must observe real commits and rollbacks.
 * Every test starts from the seed state of migration V1.
 */
@SpringBootTest
public abstract class AbstractTxTest {

    @Autowired protected JdbcTemplate jdbc;

    protected long alice;
    protected long bob;

    @BeforeEach
    void resetData() {
        jdbc.update("delete from audit_log");
        jdbc.update("update accounts set balance = 1000.00 where owner_name = 'Alice'");
        jdbc.update("update accounts set balance = 500.00 where owner_name = 'Bob'");
        alice = jdbc.queryForObject("select id from accounts where owner_name = 'Alice'", Long.class);
        bob = jdbc.queryForObject("select id from accounts where owner_name = 'Bob'", Long.class);
    }

    protected BigDecimal balance(long id) {
        return jdbc.queryForObject("select balance from accounts where id = ?", BigDecimal.class, id);
    }
}
