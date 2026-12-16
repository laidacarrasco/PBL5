package com.hemonet.center.config;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.Component;
import com.hemonet.center.dto.StockItem;
import com.hemonet.center.repository.BloodUnitRepository;
import com.hemonet.center.service.DemandReferenceService;

/** Reposición del stock de ejemplo al arrancar. */
class DemoDataLoaderTest {

    private static final CenterProperties SORIA = new CenterProperties("soria", "Banco de sangre de Soria", "Soria", List.of());

    /** Arranca con el stock indicado y devuelve las unidades que se añaden. */
    private static List<BloodUnit> addedWith(List<StockItem> usable) {
        BloodUnitRepository units = mock(BloodUnitRepository.class);
        when(units.countUsable(any())).thenReturn(usable);
        new DemoDataLoader(units, new DemandReferenceService(SORIA), SORIA).run();
        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<BloodUnit>> saved = ArgumentCaptor.forClass(List.class);
        verify(units).saveAll(saved.capture());
        return saved.getValue();
    }

    private static long count(List<BloodUnit> units, Component component, BloodGroup group) {
        return units.stream().filter(u -> u.getComponent() == component && u.getBloodGroup() == group).count();
    }

    @Test
    void reponeSoloLoQueFaltaHastaElNivelInicial() {
        List<BloodUnit> initial = addedWith(List.of());
        long level = count(initial, Component.HEMATIES, BloodGroup.O_POS);
        assertThat(level).isGreaterThan(2);
        assertThat(initial).noneMatch(u -> u.isExpired(LocalDate.now()));

        List<BloodUnit> added = addedWith(List.of(new StockItem(BloodGroup.O_POS, Component.HEMATIES, level - 2)));

        assertThat(count(added, Component.HEMATIES, BloodGroup.O_POS)).isEqualTo(2);
        assertThat(added).hasSize((int) (initial.size() - level + 2)); // el resto de grupos, al completo
    }

    @Test
    void siHayDeSobraNoAnadeNada() {
        List<BloodUnit> added = addedWith(List.of(new StockItem(BloodGroup.O_POS, Component.HEMATIES, 500)));
        assertThat(count(added, Component.HEMATIES, BloodGroup.O_POS)).isZero();
    }
}
