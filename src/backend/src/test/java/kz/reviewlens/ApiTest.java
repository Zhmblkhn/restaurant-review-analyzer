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

    /** Adds a review to the source "2gis" and returns its id. */
    protected long addReview(Branch branch, String externalId, int rating) {
        jdbc.update("insert into sources (branch_id, platform) values (?, '2gis') on conflict do nothing",
                branch.getId());
        return jdbc.queryForObject("""
                insert into reviews (source_id, branch_id, external_id, review_date, language, rating, text,
                                     content_hash)
                select id, branch_id, ?, date '2026-10-01', 'ru', ?, 'Отзыв ' || ?, ?
                from sources where branch_id = ? and platform = '2gis'
                returning id
                """, Long.class, externalId, rating, externalId, externalId, branch.getId());
    }

    /** Adds a result of the model "test-1" to the review. */
    protected void addAspect(long reviewId, String aspect, String polarity) {
        jdbc.update("insert into analyses (review_id, model_version) values (?, 'test-1') on conflict do nothing",
                reviewId);
        jdbc.update("""
                insert into aspect_results (analysis_id, aspect_code, polarity, confidence)
                select id, ?, ?, 0.9 from analyses where review_id = ? and model_version = 'test-1'
                """, aspect, polarity, reviewId);
        jdbc.update("update reviews set processing_status = 'analyzed' where id = ?", reviewId);
    }

    private User createUser(Organization organization, String email, Role role) {
        return users.save(new User(organization, email, passwordEncoder.encode(PASSWORD), "Test User", role));
    }
}
