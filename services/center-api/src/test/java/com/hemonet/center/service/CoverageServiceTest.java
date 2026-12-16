package com.hemonet.center.service;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class CoverageServiceTest {

    @Test
    void diasDeCoberturaSonStockEntreDemandaDiaria() {
        assertThat(CoverageService.days(30, 10.0)).isEqualTo(3.0);
    }

    @Test
    void sinDemandaElStockNoSeAgota() {
        assertThat(CoverageService.days(5, 0)).isEqualTo(999);
    }
}
