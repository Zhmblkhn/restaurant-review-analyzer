package kz.reviewlens;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;

@SpringBootTest(properties = "DB_PASSWORD=test")
@Import(TestcontainersConfiguration.class)
class BackendApplicationTest {

    @Test
    void contextLoads() {
    }
}
