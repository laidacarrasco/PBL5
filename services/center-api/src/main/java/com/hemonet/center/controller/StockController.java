package com.hemonet.center.controller;

import java.util.List;

import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.hemonet.center.dto.BloodUnitResponse;
import com.hemonet.center.dto.CoverageResponse;
import com.hemonet.center.dto.StockResponse;
import com.hemonet.center.service.CoverageService;
import com.hemonet.center.service.StockService;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@Tag(name = "Stock", description = "Unidades, stock y cobertura del banco de sangre de la provincia")
public class StockController {

    private final StockService stockService;
    private final CoverageService coverageService;

    public StockController(StockService stockService, CoverageService coverageService) {
        this.stockService = stockService;
        this.coverageService = coverageService;
    }

    @GetMapping("/units")
    @Operation(summary = "Lista todas las unidades del banco de sangre")
    public List<BloodUnitResponse> units() {
        return stockService.listUnits();
    }

    @GetMapping(value = "/stock", produces = { MediaType.APPLICATION_JSON_VALUE, MediaType.APPLICATION_XML_VALUE })
    @Operation(summary = "Unidades disponibles por grupo y componente (JSON o XML)")
    public StockResponse stock() {
        return stockService.currentStock();
    }

    @GetMapping("/coverage")
    @Operation(summary = "Días que cubre el stock disponible frente a la demanda media diaria, por grupo y componente")
    public CoverageResponse coverage() {
        return coverageService.coverage();
    }
}
