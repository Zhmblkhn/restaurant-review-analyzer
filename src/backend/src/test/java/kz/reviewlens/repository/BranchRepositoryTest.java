package kz.reviewlens.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.BranchStatus;
import kz.reviewlens.model.Organization;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DataIntegrityViolationException;

@RepositoryTest
class BranchRepositoryTest {

    @Autowired
    private OrganizationRepository organizations;

    @Autowired
    private BranchRepository branches;

    private Organization organization;

    @BeforeEach
    void setUp() {
        organization = organizations.save(new Organization("Dastarkhan"));
    }

    @Test
    void returnsOnlyBranchesOfTheOrganization() {
        Organization other = organizations.save(new Organization("Other chain"));
        branches.save(new Branch(organization, "BR-2", "Saryarka", "Saryarka ave. 10"));
        branches.save(new Branch(organization, "BR-1", "Mangilik El", "Mangilik El ave. 5"));
        branches.save(new Branch(other, "BR-1", "Foreign", "Abay ave. 1"));

        assertThat(branches.findByOrganizationIdOrderByName(organization.getId()))
                .extracting(Branch::getName)
                .containsExactly("Mangilik El", "Saryarka");
    }

    @Test
    void newBranchIsActive() {
        Branch branch = branches.saveAndFlush(new Branch(organization, "BR-1", "Saryarka", "Saryarka ave. 10"));

        assertThat(branch.getStatus()).isEqualTo(BranchStatus.ACTIVE);
    }

    @Test
    void codeIsUniqueInsideOrganization() {
        branches.saveAndFlush(new Branch(organization, "BR-1", "Saryarka", "Saryarka ave. 10"));

        assertThatThrownBy(() -> branches.saveAndFlush(new Branch(organization, "BR-1", "Copy", "Abay ave. 1")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void coordinatesAreStoredOnlyAsPair() {
        Branch branch = new Branch(organization, "BR-1", "Saryarka", "Saryarka ave. 10");
        branch.setLatitude(new BigDecimal("51.128200"));

        assertThatThrownBy(() -> branches.saveAndFlush(branch))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
