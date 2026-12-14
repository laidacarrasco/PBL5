package com.hemonet.center.dto;

import java.util.List;

import tools.jackson.dataformat.xml.annotation.JacksonXmlElementWrapper;
import tools.jackson.dataformat.xml.annotation.JacksonXmlProperty;
import tools.jackson.dataformat.xml.annotation.JacksonXmlRootElement;

/**
 * Respuesta de GET /stock. Se sirve en JSON o en XML según la cabecera Accept.
 * El formato XML sigue el contrato contracts/xsd/stock.xsd.
 */
@JacksonXmlRootElement(localName = "stock")
public record StockResponse(
        String centerId,
        String centerName,
        @JacksonXmlElementWrapper(localName = "items")
        @JacksonXmlProperty(localName = "item")
        List<StockItem> items) {
}
