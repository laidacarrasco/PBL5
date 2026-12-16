package com.hemonet.center.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import com.hemonet.center.domain.BloodRequest;

public interface BloodRequestRepository extends JpaRepository<BloodRequest, Long> {

    List<BloodRequest> findAllByOrderByCreatedAtDesc();
}
