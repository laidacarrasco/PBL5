package eus.mondragon.hemonet.request;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.containsString;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eus.mondragon.hemonet.common.BloodGroup;
import eus.mondragon.hemonet.common.Component;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HospitalRequestRulesTest {

    @Autowired
    MockMvc mvc;

    @Autowired
    HospitalRequestRepository repository;

    @BeforeEach
    void emptyTable() {
        repository.deleteAll();
    }

    @ParameterizedTest
    @EnumSource(names = {"PENDING", "ASSIGNED"})
    void openRequestCanBeAssigned(RequestStatus current) throws Exception {
        assign(saved("Donostia", current))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"))
                .andExpect(jsonPath("$.assignedFrom").value("Araba"));
    }

    @ParameterizedTest
    @EnumSource(names = {"DELIVERED", "CANCELLED"})
    void closedRequestCannotBeAssigned(RequestStatus current) throws Exception {
        HospitalRequest request = saved("Donostia", current);
        assign(request)
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString(current.name())));
        assertEquals(current, request.getStatus());
    }

    @Test
    void assignedRequestCanBeClosed() throws Exception {
        mvc.perform(delete("/requests/" + saved("Donostia", RequestStatus.ASSIGNED).getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
    }

    @ParameterizedTest
    @EnumSource(names = "ASSIGNED", mode = EnumSource.Mode.EXCLUDE)
    void requestThatIsNotAssignedCannotBeClosed(RequestStatus current) throws Exception {
        HospitalRequest request = saved("Donostia", current);
        mvc.perform(delete("/requests/" + request.getId()))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.message", containsString(current.name())));
        assertEquals(current, request.getStatus());
    }

    @Test
    void filtersAreOptionalAndCombinable() throws Exception {
        int donostiaPending = saved("Donostia", RequestStatus.PENDING).getId().intValue();
        int donostiaAssigned = saved("Donostia", RequestStatus.ASSIGNED).getId().intValue();
        int crucesPending = saved("Cruces", RequestStatus.PENDING).getId().intValue();

        expectIds("/requests", donostiaPending, donostiaAssigned, crucesPending);
        expectIds("/requests?status=PENDING", donostiaPending, crucesPending);
        expectIds("/requests?hospital=donostia", donostiaPending, donostiaAssigned);
        expectIds("/requests?status=PENDING&hospital=Donostia", donostiaPending);
        expectIds("/requests?status=&hospital=", donostiaPending, donostiaAssigned, crucesPending);
        mvc.perform(get("/requests?hospital=Basurto"))
                .andExpect(status().isOk()).andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void unknownStatusFilterReturns400() throws Exception {
        mvc.perform(get("/requests?status=LOST")).andExpect(status().isBadRequest());
    }

    private HospitalRequest saved(String hospital, RequestStatus status) {
        HospitalRequest request = new HospitalRequest(hospital, BloodGroup.A_POS, Component.PLATELETS, 2,
                Urgency.URGENT);
        request.setStatus(status);
        return repository.save(request);
    }

    private ResultActions assign(HospitalRequest request) throws Exception {
        return mvc.perform(put("/requests/" + request.getId()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"assignedFrom\":\"Araba\"}"));
    }

    private void expectIds(String url, Integer... ids) throws Exception {
        mvc.perform(get(url)).andExpect(status().isOk()).andExpect(jsonPath("$[*].id", contains(ids)));
    }
}
