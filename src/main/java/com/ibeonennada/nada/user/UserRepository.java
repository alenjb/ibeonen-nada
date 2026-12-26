package com.ibeonennada.nada.user;

import java.security.Principal;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByDhLoginId(String dhLoginId);
    boolean existsByDhLoginId(String dhLoginId);

    /** 로그인한 사용자 */
    default User getCurrent(Principal principal) {
        return findByDhLoginId(principal.getName()).orElseThrow();
    }
}
