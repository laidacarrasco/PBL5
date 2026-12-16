package com.hemonet.center.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.dto.StockItem;

import jakarta.persistence.LockModeType;

public interface BloodUnitRepository extends JpaRepository<BloodUnit, Long> {

    /** Cuenta por grupo y componente las unidades que se pueden usar: disponibles y sin caducar. */
    @Query("""
            select new com.hemonet.center.dto.StockItem(u.bloodGroup, u.component, count(u))
            from BloodUnit u
            where u.status = com.hemonet.center.domain.UnitStatus.AVAILABLE and u.expiryDate >= :today
            group by u.bloodGroup, u.component
            order by u.component, u.bloodGroup
            """)
    List<StockItem> countUsable(LocalDate today);

    /**
     * Unidades que se pueden usar de un grupo y componente, primero la que antes caduca, bloqueadas hasta que
     * termina la transacción. Se bloquean todas, no solo las que hacen falta: así, si dos solicitudes se aceptan
     * a la vez, la segunda espera y solo ve las bolsas que ha dejado la primera.
     */
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("""
            select u from BloodUnit u
            where u.bloodGroup = :group and u.component = :component
              and u.status = com.hemonet.center.domain.UnitStatus.AVAILABLE and u.expiryDate >= :today
            order by u.expiryDate, u.id
            """)
    List<BloodUnit> findUsableForUpdate(BloodGroup group, Component component, LocalDate today);

    List<BloodUnit> findByRequestIdAndStatus(Long requestId, UnitStatus status);
}
