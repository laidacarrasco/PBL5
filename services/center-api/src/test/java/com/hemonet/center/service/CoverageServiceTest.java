package com.hemonet.center.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;

import com.hemonet.center.config.CenterProperties;
import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.Component;
import com.hemonet.center.dto.CoverageItem;
import com.hemonet.center.dto.CoverageResponse;
import com.hemonet.center.dto.StockItem;
import com.hemonet.center.repository.BloodUnitRepository;

class CoverageServiceTest {

    @Test
    void diasDeCoberturaSonStockEntreDemandaDiaria() {
        assertThat(CoverageService.days(30, 10.0)).isEqualTo(3.0);
    }

    @Test
    void sinDemandaElStockNoSeAgota() {
        assertThat(CoverageService.days(5, 0)).isEqualTo(999);
    }

    /** Stock y demanda simulados (mocks) con números fáciles de comprobar a mano. */
    @Test
    void juntaElStockConLaDemandaDeCadaGrupo() {
        BloodUnitRepository units = mock(BloodUnitRepository.class);
        DemandReferenceService demand = mock(DemandReferenceService.class);
        when(units.countUsable(any()))
                .thenReturn(List.of(new StockItem(BloodGroup.O_NEG, Component.HEMATIES, 7)));
        when(demand.dailyDemand(any(), any())).thenReturn(2.0);

        CoverageResponse response = new CoverageService(units, demand,
                new CenterProperties("soria", "Banco de sangre de Soria", "Soria", List.of())).coverage();

        assertThat(response.province()).isEqualTo("Soria");
        assertThat(response.items()).hasSize(24)
                .contains(new CoverageItem(BloodGroup.O_NEG, Component.HEMATIES, 7, 2.0, 3.5))
                // Un grupo sin ninguna unidad también sale, con 0 días: es el aviso más grave
                .contains(new CoverageItem(BloodGroup.O_POS, Component.HEMATIES, 0, 2.0, 0.0));
    }
}
