package eus.mondragon.hemonet.validation;

import static org.hamcrest.Matchers.hasItems;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional // roll back created rows so they do not leak into other tests
class JsonSchemaValidationTest {

    private static final String VALID_UNIT = """
            {"bloodGroup":"O_NEG","component":"RED_CELLS","donationDate":"2026-12-01",
             "expiryDate":"2027-01-12","location":"Bizkaia"}""";
    private static final String VALID_REQUEST = """
            {"hospital":"Donostia","bloodGroup":"A_POS","component":"PLATELETS",
             "quantity":2,"urgency":"URGENT"}""";

    @Autowired
    MockMvc mvc;

    @Autowired
    ObjectMapper objectMapper;

    @Test
    void validBodiesAreAccepted() throws Exception {
        send("/units", VALID_UNIT).andExpect(status().isCreated());
        send("/requests", VALID_REQUEST).andExpect(status().isCreated());
    }

    @ParameterizedTest(name = "{0}: {1} -> {2}")
    @CsvSource(delimiter = '|', quoteCharacter = '`', value = {
            // extra field
            "/units    | \"location\":      | \"extra\":1,\"location\":   | extra",
            "/requests | \"urgency\":       | \"extra\":1,\"urgency\":    | extra",
            // wrong enum value
            "/units    | O_NEG              | Z_NEG                       | bloodGroup",
            "/requests | \"URGENT\"         | \"NOW\"                     | urgency",
            // missing required field
            "/units    | \"component\":\"RED_CELLS\",   | ``              | component",
            "/requests | \"hospital\":\"Donostia\",     | ``              | hospital",
            // wrong date format and number out of range
            "/units    | 2026-12-01         | 01/12/2026                  | donationDate",
            "/requests | \"quantity\":2     | \"quantity\":51             | quantity",
    })
    void invalidBodyIsRejected(String path, String original, String replacement, String field) throws Exception {
        String valid = path.equals("/units") ? VALID_UNIT : VALID_REQUEST;
        send(path, valid.replace(original, replacement))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.length()").value(1))
                .andExpect(jsonPath("$.details[0].field").value(field))
                .andExpect(jsonPath("$.details[0].message").isNotEmpty());
    }

    @Test
    void allErrorsAreReportedAtOnce() throws Exception {
        send("/requests", "{\"quantity\":0,\"urgency\":\"NOW\"}")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details[*].field",
                        hasItems("hospital", "bloodGroup", "component", "quantity", "urgency")))
                .andExpect(jsonPath("$.details[?(@.field == 'quantity')].message")
                        .value("must have a minimum value of 1"));
    }

    /** These bodies match the schema, so only Bean Validation can reject them. */
    @Test
    void beanValidationStillApplies() throws Exception {
        send("/units", VALID_UNIT.replace("2026-12-01", "2999-01-01").replace("2027-01-12", "2999-02-01"))
                .andExpect(status().isBadRequest());
        send("/requests", VALID_REQUEST.replace("Donostia", "   ")).andExpect(status().isBadRequest());
    }

    /** The Docker build only sees services/api, so the schemas are copied. This keeps both copies equal. */
    @ParameterizedTest
    @ValueSource(strings = {"blood_unit.schema.json", "hospital_request.schema.json"})
    void packagedSchemaMatchesTheSharedContract(String file) throws Exception {
        assertEquals(objectMapper.readTree(Path.of("../../schemas", file).toFile()),
                objectMapper.readTree(new ClassPathResource("schemas/" + file).getInputStream()));
    }

    private ResultActions send(String path, String body) throws Exception {
        return mvc.perform(post(path).contentType(MediaType.APPLICATION_JSON).content(body));
    }
}
