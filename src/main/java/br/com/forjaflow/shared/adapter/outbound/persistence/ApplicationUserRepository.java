package br.com.forjaflow.shared.adapter.outbound.persistence;

import br.com.forjaflow.shared.domain.ApplicationUser;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface ApplicationUserRepository extends JpaRepository<ApplicationUser, UUID> {
    Optional<ApplicationUser> findByUsernameIgnoreCase(String username);
    @Query("select distinct u from ApplicationUser u left join fetch u.companies where lower(u.username) = lower(:username)")
    Optional<ApplicationUser> findWithCompaniesByUsernameIgnoreCase(@Param("username") String username);
    boolean existsByUsernameIgnoreCase(String username);
}
