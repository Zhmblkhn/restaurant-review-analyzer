package kz.reviewlens;

import kz.reviewlens.model.Branch;
import kz.reviewlens.model.BranchAssignment;
import kz.reviewlens.model.Organization;
import kz.reviewlens.model.Role;
import kz.reviewlens.model.User;
import kz.reviewlens.repository.BranchRepository;
import kz.reviewlens.repository.OrganizationRepository;
import kz.reviewlens.repository.UserRepository;
import kz.reviewlens.security.TokenService;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;

/** Base class for tests of the whole application. Every test starts with the same two chains. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
public abstract class ApiTest {

    protected static final String PASSWORD = "correct-password";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected JdbcTemplate jdbc;

    @Autowired
    protected BranchRepository branches;

    @Autowired
    protected UserRepository users;

    @Autowired
    private OrganizationRepository organizations;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private TokenService tokens;

    protected Branch firstBranch;
    protected Branch secondBranch;
    protected Branch foreignBranch;
    protected User owner;
    protected User manager;
    protected User administrator;

    @BeforeEach
    void createChains() {
        jdbc.execute("truncate organizations restart identity cascade");
        Organization chain = organizations.save(new Organization("Dastarkhan"));
        Organization otherChain = organizations.save(new Organization("Other chain"));
        firstBranch = branches.save(new Branch(chain, "BR-1", "Mangilik El", "Mangilik El ave. 5"));
        secondBranch = branches.save(new Branch(chain, "BR-2", "Saryarka", "Saryarka ave. 10"));
        foreignBranch = branches.save(new Branch(otherChain, "BR-1", "Foreign", "Abay ave. 1"));
        owner = createUser(chain, "owner@example.com", Role.OWNER);
        administrator = createUser(chain, "admin@example.com", Role.ADMINISTRATOR);
        manager = createUser(chain, "manager@example.com", Role.BRANCH_MANAGER);
        assign(firstBranch, false);
    }

    protected void assign(Branch branch, boolean canImport) {
        manager.getBranches().clear();
        manager.getBranches().add(new BranchAssignment(branch, canImport));
        manager = users.save(manager);
    }

    protected String bearer(User user) {
        return "Bearer " + tokens.createToken(user.getId());
    }

    private User createUser(Organization organization, String email, Role role) {
        return users.save(new User(organization, email, passwordEncoder.encode(PASSWORD), "Test User", role));
    }
}
