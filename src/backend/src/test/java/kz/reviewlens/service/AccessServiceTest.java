package kz.reviewlens.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import kz.reviewlens.ApiTest;
import kz.reviewlens.model.Branch;
import kz.reviewlens.model.User;
import kz.reviewlens.security.CurrentUser;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.AccessDeniedException;

class AccessServiceTest extends ApiTest {

    @Autowired
    private AccessService access;

    @Test
    void ownerSeesAllBranchesOfOwnChain() {
        assertThat(access.getVisibleBranches(current(owner)))
                .extracting(Branch::getId)
                .containsExactly(firstBranch.getId(), secondBranch.getId());
    }

    @Test
    void managerSeesOnlyAssignedBranch() {
        assertThat(access.getVisibleBranches(current(manager)))
                .extracting(Branch::getId)
                .containsExactly(firstBranch.getId());
        assertThatThrownBy(() -> access.getVisibleBranch(current(manager), secondBranch.getId()))
                .isInstanceOf(AccessDeniedException.class);
    }

    @Test
    void nobodySeesBranchOfAnotherChain() {
        for (User user : List.of(owner, administrator, manager)) {
            assertThatThrownBy(() -> access.getVisibleBranch(current(user), foreignBranch.getId()))
                    .isInstanceOf(AccessDeniedException.class);
        }
    }

    @Test
    void managerImportsOnlyWithPermission() {
        assertThatThrownBy(() -> access.getBranchForImport(current(manager), firstBranch.getId()))
                .isInstanceOf(AccessDeniedException.class);

        assign(firstBranch, true);

        assertThat(access.getBranchForImport(current(manager), firstBranch.getId()).getId())
                .isEqualTo(firstBranch.getId());
    }

    private CurrentUser current(User user) {
        return new CurrentUser(user.getId(), user.getOrganization().getId(), user.getRole());
    }
}
