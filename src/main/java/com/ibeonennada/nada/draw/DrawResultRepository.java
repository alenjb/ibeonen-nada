package com.ibeonennada.nada.draw;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DrawResultRepository extends JpaRepository<DrawResult, Integer> {
    Optional<DrawResult> findFirstByOrderByDrawNoDesc();
}
