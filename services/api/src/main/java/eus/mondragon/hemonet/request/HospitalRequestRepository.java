package eus.mondragon.hemonet.request;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

public interface HospitalRequestRepository extends JpaRepository<HospitalRequest, Long>,
        JpaSpecificationExecutor<HospitalRequest> {
}
