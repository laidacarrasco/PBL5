package eus.mondragon.hemonet;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest
@AutoConfigureMockMvc
class ApiSmokeTest {

    @Autowired
    MockMvc mvc;

    @Test
    void healthIsUp() throws Exception {
        mvc.perform(get("/actuator/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test
    void createdUnitAppearsInStock() throws Exception {
        String unit = """
                {"bloodGroup":"O_NEG","component":"RED_CELLS",
                 "donationDate":"2026-12-01","expiryDate":"2027-01-12","location":"Bizkaia"}
                """;
        mvc.perform(post("/units").contentType(MediaType.APPLICATION_JSON).content(unit))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("AVAILABLE"));

        mvc.perform(get("/stock").param("group", "O_NEG").param("location", "Bizkaia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(1));
    }

    @Test
    void invalidRequestIsRejected() throws Exception {
        String bad = """
                {"hospital":"","bloodGroup":"O_NEG","component":"PLATELETS","quantity":0,"urgency":"URGENT"}
                """;
        mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(bad))
                .andExpect(status().isBadRequest());
    }

    @Test
    void requestLifecycle() throws Exception {
        String req = """
                {"hospital":"Donostia","bloodGroup":"A_POS","component":"PLATELETS","quantity":2,"urgency":"URGENT"}
                """;
        String body = mvc.perform(post("/requests").contentType(MediaType.APPLICATION_JSON).content(req))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andReturn().getResponse().getContentAsString();
        Number id = JsonPath.read(body, "$.id");

        mvc.perform(put("/requests/" + id).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"assignedFrom\":\"Araba\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ASSIGNED"));

        mvc.perform(delete("/requests/" + id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("DELIVERED"));
    }
}
