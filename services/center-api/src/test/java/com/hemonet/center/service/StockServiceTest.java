package com.hemonet.center.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodRequest;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.exception.ConflictException;
import com.hemonet.center.repository.BloodUnitRepository;

/** Apartar y entregar bolsas, con el repositorio simulado (mock). */
class StockServiceTest {

    private final BloodUnitRepository units = mock(BloodUnitRepository.class);
    private final StockService service = new StockService(units, null);
    private final BloodRequest requestOfTwo = new BloodRequest("H", BloodGroup.O_POS, Component.PLAQUETAS, 2, false);

    private static BloodUnit unit(int daysToExpiry) {
        return new BloodUnit(BloodGroup.O_POS, Component.PLAQUETAS, LocalDate.now().plusDays(daysToExpiry));
    }

    private static BloodUnit reserved(int daysToExpiry) {
        BloodUnit unit = unit(daysToExpiry);
        unit.reserveFor(null);
        return unit;
    }

    private void usable(BloodUnit... free) {
        when(units.findUsableForUpdate(eq(BloodGroup.O_POS), eq(Component.PLAQUETAS), any())).thenReturn(List.of(free));
    }

    @Test
    void apartaSoloLasQueHacenFaltaEmpezandoPorLasQueAntesCaducan() {
        BloodUnit first = unit(1), second = unit(2), third = unit(5); // el repositorio las da ordenadas por caducidad
        usable(first, second, third);

        service.reserve(requestOfTwo);

        assertThat(List.of(first, second)).allMatch(u -> u.getStatus() == UnitStatus.RESERVED);
        assertThat(third.getStatus()).isEqualTo(UnitStatus.AVAILABLE);
    }

    @Test
    void siNoHaySuficientesNoApartaNinguna() {
        BloodUnit only = unit(1);
        usable(only);

        assertThatThrownBy(() -> service.reserve(requestOfTwo))
                .isInstanceOf(ConflictException.class).hasMessageContaining("hacen falta 2 y hay 1");
        assertThat(only.getStatus()).isEqualTo(UnitStatus.AVAILABLE);
    }

    @Test
    void siUnaBolsaApartadaHaCaducadoSeEntregaOtra() {
        BloodUnit good = reserved(0), expired = reserved(-1), replacement = unit(3);
        when(units.findByRequestIdAndStatus(any(), eq(UnitStatus.RESERVED))).thenReturn(List.of(expired, good));
        usable(replacement);

        service.deliver(requestOfTwo);

        assertThat(expired.getStatus()).isEqualTo(UnitStatus.EXPIRED);
        assertThat(good.getStatus()).isEqualTo(UnitStatus.DELIVERED);
        assertThat(replacement.getStatus()).isEqualTo(UnitStatus.DELIVERED);
    }

    @Test
    void siNoHayRecambioNoSeEntregaSangreCaducada() {
        BloodUnit expired = reserved(-1);
        when(units.findByRequestIdAndStatus(any(), eq(UnitStatus.RESERVED))).thenReturn(List.of(expired));
        usable();

        assertThatThrownBy(() -> service.deliver(requestOfTwo)).isInstanceOf(ConflictException.class);
        assertThat(expired.getStatus()).isEqualTo(UnitStatus.RESERVED);
    }
}
