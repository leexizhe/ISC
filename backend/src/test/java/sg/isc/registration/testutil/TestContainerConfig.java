package sg.isc.registration.testutil;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.testcontainers.mysql.MySQLContainer;

/** One MySQL container for the whole IT run; reused across runs when testcontainers.reuse.enable=true. */
@TestConfiguration(proxyBeanMethods = false)
public class TestContainerConfig {

    private static final String MYSQL_IMAGE = "mysql:8.4";

    @Bean
    @ServiceConnection
    MySQLContainer mySqlContainer() {
        return new MySQLContainer(MYSQL_IMAGE).withReuse(true);
    }
}
