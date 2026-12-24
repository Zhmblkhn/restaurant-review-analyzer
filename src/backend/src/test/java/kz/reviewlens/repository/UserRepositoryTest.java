package kz.reviewlens.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.BranchAssignment;
import kz.reviewlens.model.Organization;
import kz.reviewlens.model.Role;
import kz.reviewlens.model.User;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@RepositoryTest
class UserRepositoryTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private UserRepository users;

    private Organization organization;

    @BeforeEach
    void setUp() {
        organization = new Organization("Dastarkhan");
        entityManager.persist(organization);
    }

    @Test
    void managerIsLinkedToBranch() {
        Branch branch = new Branch(organization, "BR-1", "Saryarka", "Saryarka ave. 10");
        entityManager.persist(branch);
        User manager = newUser("manager@example.com", Role.BRANCH_MANAGER);
        manager.getBranches().add(new BranchAssignment(branch, true));
        users.saveAndFlush(manager);
        entityManager.clear();

        User saved = users.findByEmail("manager@example.com").orElseThrow();

        assertThat(saved.getRole()).isEqualTo(Role.BRANCH_MANAGER);
        assertThat(saved.getBranches()).singleElement().satisfies(assignment -> {
            assertThat(assignment.getBranch().getId()).isEqualTo(branch.getId());
            assertThat(assignment.isCanImport()).isTrue();
        });
    }

    @Test
    void ownerIsLinkedToOrganization() {
        users.saveAndFlush(newUser("owner@example.com", Role.OWNER));

        assertThat(users.findByOrganizationIdOrderByEmail(organization.getId()))
                .extracting(User::getEmail)
                .containsExactly("owner@example.com");
    }

    @Test
    void emailIsUnique() {
        users.saveAndFlush(newUser("owner@example.com", Role.OWNER));

        assertThatThrownBy(() -> users.saveAndFlush(newUser("owner@example.com", Role.ADMINISTRATOR)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private User newUser(String email, Role role) {
        return new User(organization, email, "hash", "Test User", role);
    }
}
