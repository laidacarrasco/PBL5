package com.hemonet.center.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.hemonet.center.domain.BloodRequest;

import jakarta.persistence.LockModeType;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {

    List<BloodRequest> findAllByOrderByCreatedAtDesc();

    /**
     * Lee la solicitud y bloquea su fila hasta que termina la transacción (SELECT ... FOR UPDATE).
     * Se usa para cambiar el estado: si dos personas lo intentan a la vez, la segunda espera y
     * ve el estado que ha dejado la primera.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select r from BloodRequest r where r.id = :id")
    Optional<BloodRequest> findByIdForUpdate(Long id);
}
