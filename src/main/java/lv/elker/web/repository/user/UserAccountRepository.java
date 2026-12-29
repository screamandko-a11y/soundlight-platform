package lv.elker.web.repository.user;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface UserAccountRepository extends JpaRepository<UserAccount, Long> {

    Optional<UserAccount> findByEmailIgnoreCase(String email);

    // Let PostgreSQL decide which request wins if two people register the same email at once.
    @Modifying
    @Query(value = """
            INSERT INTO users (email, password_hash, role)
            VALUES (:email, :passwordHash, 'CUSTOMER')
            ON CONFLICT (LOWER(email)) DO NOTHING
            """, nativeQuery = true)
    int insertCustomerIfAbsent(@Param("email") String email, @Param("passwordHash") String passwordHash);
}
