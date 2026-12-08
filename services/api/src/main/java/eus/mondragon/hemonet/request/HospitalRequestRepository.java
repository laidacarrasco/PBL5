package eus.mondragon.hemonet.request;

import org.springframework.data.jpa.repository.JpaRepository;

public interface HospitalRequestRepository extends JpaRepository<HospitalRequest, Long> {
}
