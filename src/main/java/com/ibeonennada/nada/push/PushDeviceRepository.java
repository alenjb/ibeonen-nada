package com.ibeonennada.nada.push;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.transaction.annotation.Transactional;

public interface PushDeviceRepository extends JpaRepository<PushDevice, Long> {
    Optional<PushDevice> findByEndpoint(String endpoint);
    boolean existsByEndpointAndUserId(String endpoint, long userId);
    boolean existsByUserId(long userId);
    List<PushDevice> findByUserId(long userId);

    @Transactional
    long deleteByEndpointAndUserId(String endpoint, long userId);
}
