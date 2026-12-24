package kz.reviewlens;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import javax.sql.DataSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.FileSystemResource;
import org.springframework.http.MediaType;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;

class DemoDataTest extends ApiTest {

    private static final List<String> TABLES = List.of(
            "organizations", "branches", "users", "user_branches", "sources", "reviews", "analyses", "aspect_results");

    @Autowired
    private DataSource dataSource;

    @Test
    void secondRunAddsNothing() {
        loadDemoData();
        List<Integer> firstRun = countRows();
        loadDemoData();

        assertThat(firstRun).doesNotContain(0);
        assertThat(countRows()).isEqualTo(firstRun);
    }

    @ParameterizedTest
    @CsvSource({"owner@demo.kz, owner", "manager@demo.kz, branch_manager", "admin@demo.kz, administrator"})
    void everyRoleCanLogIn(String email, String role) throws Exception {
        loadDemoData();

        mockMvc.perform(post("/v1/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"%s\", \"password\": \"demo12345\"}".formatted(email)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.user.role").value(role));
    }

    private void loadDemoData() {
        ResourceDatabasePopulator script = new ResourceDatabasePopulator(new FileSystemResource("db/demo-data.sql"));
        script.setSqlScriptEncoding("UTF-8");
        script.execute(dataSource);
    }

    private List<Integer> countRows() {
        return TABLES.stream()
                .map(table -> jdbc.queryForObject("select count(*) from " + table, Integer.class))
                .toList();
    }
}
