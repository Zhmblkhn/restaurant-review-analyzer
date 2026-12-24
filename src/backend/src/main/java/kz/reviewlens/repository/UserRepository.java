package kz.reviewlens.repository;

import java.util.List;
import java.util.Optional;
import kz.reviewlens.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByEmail(String email);

    List<User> findByOrganizationIdOrderByEmail(Long organizationId);
}
