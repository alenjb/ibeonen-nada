package com.ibeonennada.nada.user;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByDhLoginId(String dhLoginId);
    boolean existsByDhLoginId(String dhLoginId);
}
