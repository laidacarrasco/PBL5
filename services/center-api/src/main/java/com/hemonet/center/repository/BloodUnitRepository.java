package com.hemonet.center.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.dto.StockItem;

public interface BloodUnitRepository extends JpaRepository<BloodUnit, Long> {

    /** Cuenta las unidades por grupo y componente con un estado dado. */
    @Query("""
            select new com.hemonet.center.dto.StockItem(u.bloodGroup, u.component, count(u))
            from BloodUnit u
            where u.status = :status
            group by u.bloodGroup, u.component
            order by u.component, u.bloodGroup
            """)
    List<StockItem> countByStatus(UnitStatus status);
}
