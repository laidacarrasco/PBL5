package com.hemonet.center;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.io.File;
import java.io.StringReader;
import java.time.LocalDate;
import java.util.List;

import javax.xml.XMLConstants;
import javax.xml.transform.stream.StreamSource;
import javax.xml.validation.SchemaFactory;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import com.hemonet.center.domain.BloodGroup;
import com.hemonet.center.domain.BloodUnit;
import com.hemonet.center.domain.Component;
import com.hemonet.center.domain.UnitStatus;
import com.hemonet.center.repository.BloodUnitRepository;
import com.jayway.jsonpath.JsonPath;

@SpringBootTest
@AutoConfigureMockMvc
class CenterApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private BloodUnitRepository units;

    @Test
    void stockEnJsonIncluyeElCentro() throws Exception {
        mvc.perform(get("/stock").accept(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.centerId").value("valladolid"))
                .andExpect(jsonPath("$.items").isArray());
    }

    @Test
    void stockEnXmlCumpleElXsd() throws Exception {
        String xml = mvc.perform(get("/stock").accept(MediaType.APPLICATION_XML))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        var xsd = SchemaFactory.newInstance(XMLConstants.W3C_XML_SCHEMA_NS_URI)
                .newSchema(new File("../../contracts/xsd/stock.xsd"));
        // Lanza una excepción si el XML no cumple el contrato
        xsd.newValidator().validate(new StreamSource(new StringReader(xml)));
        assertThat(xml).contains("<stock").contains("<item>");
    }

    @Test
    void crearSolicitudValidaDevuelve201YQuedaPendiente() throws Exception {
        String body = """
                {"hospital":"Hospital de prueba","bloodGroup":"O_NEG","component":"HEMATIES","quantity":4,"urgent":true}
                """;
        mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void solicitudQueNoCumpleElEsquemaDevuelve400() throws Exception {
        String body = """
                {"hospital":"H","bloodGroup":"Z_POS","component":"HEMATIES","quantity":0,"urgent":true}
                """;
        mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details").isNotEmpty());
    }

    @Test
    void coberturaDevuelveLos24GruposYComponentesConDemandaReal() throws Exception {
        mvc.perform(get("/coverage"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.province").value("Valladolid"))
                .andExpect(jsonPath("$.items.length()").value(24))
                .andExpect(jsonPath("$.items[0].dailyDemand").isNumber())
                .andExpect(jsonPath("$.items[0].coverageDays").isNumber());
    }

    @Test
    void filtrarSolicitudesPorHospital() throws Exception {
        String body = """
                {"hospital":"H.U. Río Hortega","bloodGroup":"A_POS","component":"PLAQUETAS","quantity":2,"urgent":false}
                """;
        mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
        mvc.perform(get("/requests").param("hospital", "H.U. Río Hortega").param("status", "PENDING"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].hospital").value("H.U. Río Hortega"));
    }

    @Test
    void solicitudInexistenteDevuelve404() throws Exception {
        mvc.perform(get("/requests/999999")).andExpect(status().isNotFound());
    }

    @Test
    void elCentroAceptaYEntregaUnaSolicitud() throws Exception {
        String body = """
                {"hospital":"H.C.U. Valladolid","bloodGroup":"O_POS","component":"HEMATIES","quantity":3,"urgent":false}
                """;
        String created = mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));
        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
        // Una solicitud entregada ya no se puede volver a aceptar
        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void cambioDeEstadoQueNoCumpleElEsquemaDevuelve400() throws Exception {
        mvc.perform(put("/requests/1/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"PENDING\"}"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void elHospitalCancelaUnaSolicitudPendienteYQuedaRegistrada() throws Exception {
        String body = """
                {"hospital":"Hospital de Medina del Campo","bloodGroup":"B_POS","component":"PLASMA","quantity":1,"urgent":false}
                """;
        String created = mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");

        mvc.perform(delete(created))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        // No se borra: se puede seguir consultando
        mvc.perform(get(created))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
        // Cancelar dos veces no está permitido
        mvc.perform(delete(created)).andExpect(status().isConflict());
    }

    @Test
    void noSePuedeCancelarUnaSolicitudYaAceptada() throws Exception {
        String body = """
                {"hospital":"Hospital Universitario Río Hortega","bloodGroup":"A_NEG","component":"HEMATIES","quantity":2,"urgent":true}
                """;
        String created = mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isOk());

        mvc.perform(delete(created)).andExpect(status().isConflict());
    }

    @Test
    void cancelarUnaSolicitudInexistenteDevuelve404() throws Exception {
        mvc.perform(delete("/requests/999999")).andExpect(status().isNotFound());
    }

    @Test
    void alAceptarBajaElStockYLasBolsasSalenAlEntregar() throws Exception {
        // Tres bolsas buenas y una caducada, que no debe contar
        units.saveAll(List.of(unit(1), unit(1), unit(1), unit(-1)));
        long before = available("B_NEG", "PLASMA");
        String created = createRequest("B_NEG", "PLASMA", 2);

        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isOk());
        assertThat(available("B_NEG", "PLASMA")).isEqualTo(before - 2);

        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"DELIVERED\"}"))
                .andExpect(status().isOk());
        assertThat(available("B_NEG", "PLASMA")).isEqualTo(before - 2); // ya se habían descontado al aceptar
        long id = Long.parseLong(created.substring(created.lastIndexOf('/') + 1));
        assertThat(units.findByRequestIdAndStatus(id, UnitStatus.DELIVERED)).hasSize(2);
    }

    @Test
    void lasUnidadesCaducadasNoCuentanNiEnStockNiEnCobertura() throws Exception {
        long before = available("B_NEG", "PLASMA");
        units.saveAll(List.of(unit(-1), unit(-30)));
        assertThat(available("B_NEG", "PLASMA")).isEqualTo(before);
        units.save(unit(0)); // la que caduca hoy todavía sirve
        assertThat(available("B_NEG", "PLASMA")).isEqualTo(before + 1);
        mvc.perform(get("/stock").accept(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.items[?(@.bloodGroup=='B_NEG' && @.component=='PLASMA')].available").value((int) before + 1));
    }

    @Test
    void aceptarSinSangreSuficienteDevuelve409YSigueSiendoPendiente() throws Exception {
        String created = createRequest("AB_NEG", "PLAQUETAS", 50);
        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON).content("{\"status\":\"ASSIGNED\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error").value(containsString("No hay sangre suficiente")));
        mvc.perform(get(created)).andExpect(jsonPath("$.status").value("PENDING"));
    }

    @Test
    void elCentroRechazaConUnMotivoYElHospitalLoVe() throws Exception {
        String created = createRequest("A_POS", "PLASMA", 1);
        mvc.perform(put(created + "/status").contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"REJECTED\",\"reason\":\"Pedido duplicado\"}"))
                .andExpect(status().isOk());
        mvc.perform(get(created))
                .andExpect(jsonPath("$.status").value("REJECTED"))
                .andExpect(jsonPath("$.rejectionReason").value("Pedido duplicado"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "{\"status\":\"REJECTED\"}",                               // sin motivo
            "{\"status\":\"REJECTED\",\"reason\":\"    \"}",           // motivo en blanco
            "{\"status\":\"ASSIGNED\",\"reason\":\"porque sí\"}",      // motivo donde no toca
            "{\"reason\":\"sin estado\"}" })
    void elMotivoVaSiempreConElRechazoYSoloConEl(String body) throws Exception {
        mvc.perform(put("/requests/1/status").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    private static BloodUnit unit(int daysToExpiry) {
        return new BloodUnit(BloodGroup.B_NEG, Component.PLASMA, LocalDate.now().plusDays(daysToExpiry));
    }

    private String createRequest(String group, String component, int quantity) throws Exception {
        String body = """
                {"hospital":"Hospital de prueba","bloodGroup":"%s","component":"%s","quantity":%d,"urgent":false}
                """.formatted(group, component, quantity);
        return mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getHeader("Location");
    }

    private long available(String group, String component) throws Exception {
        String json = mvc.perform(get("/coverage")).andReturn().getResponse().getContentAsString();
        List<Integer> found = JsonPath.read(json,
                "$.items[?(@.bloodGroup=='%s' && @.component=='%s')].available".formatted(group, component));
        return found.get(0);
    }
}
