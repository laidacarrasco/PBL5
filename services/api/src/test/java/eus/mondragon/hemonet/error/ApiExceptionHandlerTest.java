package eus.mondragon.hemonet.error;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import eus.mondragon.hemonet.common.ConflictException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@SpringBootTest
@AutoConfigureMockMvc
class ApiExceptionHandlerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void schemaErrorReturns400WithDetails() throws Exception {
        expectError(mvc, postJson("/requests", "{}"), 400, "Bad Request", "/requests")
                .andExpect(jsonPath("$.message").value("Request body does not match the JSON Schema"))
                .andExpect(jsonPath("$.details.length()").value(5));
    }

    @Test
    void beanValidationErrorReturns400WithDetailsInEnglish() throws Exception {
        String futureDonation = """
                {"bloodGroup":"O_NEG","component":"PLASMA","donationDate":"2999-01-01",
                 "expiryDate":"2999-02-01","location":"Bizkaia"}""";
        expectError(mvc, postJson("/units", futureDonation).header("Accept-Language", "es"),
                400, "Bad Request", "/units")
                .andExpect(jsonPath("$.message").value("Validation failed"))
                .andExpect(jsonPath("$.details.length()").value(1))
                .andExpect(jsonPath("$.details[0].field").value("donationDate"))
                .andExpect(jsonPath("$.details[0].message").value("must be a date in the past or in the present"));
    }

    @Test
    void expiryBeforeDonationReturns400() throws Exception {
        String unit = """
                {"bloodGroup":"O_NEG","component":"PLASMA","donationDate":"2026-12-01",
                 "expiryDate":"2026-11-01","location":"Bizkaia"}""";
        expectError(mvc, postJson("/units", unit), 400, "Bad Request", "/units")
                .andExpect(jsonPath("$.message").value("expiryDate must be after donationDate"));
    }

    @Test
    void malformedOrMissingJsonReturns400() throws Exception {
        for (String body : new String[] {"{\"hospital\": ", ""}) {
            expectError(mvc, postJson("/requests", body), 400, "Bad Request", "/requests")
                    .andExpect(jsonPath("$.message").value("Request body is missing or malformed"))
                    .andExpect(jsonPath("$.details").isEmpty());
        }
    }

    @Test
    void invalidQueryParameterReturns400() throws Exception {
        expectError(mvc, get("/stock").param("group", "Z_NEG"), 400, "Bad Request", "/stock")
                .andExpect(jsonPath("$.message", containsString("group")));
    }

    @Test
    void unknownResourceReturns404() throws Exception {
        expectError(mvc, get("/requests/999999"), 404, "Not Found", "/requests/999999")
                .andExpect(jsonPath("$.message").value("Request 999999 not found"));
        expectError(mvc, get("/units/999999"), 404, "Not Found", "/units/999999")
                .andExpect(jsonPath("$.message").value("Unit 999999 not found"));
        expectError(mvc, get("/nope"), 404, "Not Found", "/nope");
    }

    @Test
    void unsupportedMethodKeepsTheFormat() throws Exception {
        expectError(mvc, patch("/units"), 405, "Method Not Allowed", "/units");
    }

    @Test
    void conflictReturns409() throws Exception {
        expectError(failingMvc(), get("/conflict"), 409, "Conflict", "/conflict")
                .andExpect(jsonPath("$.message").value("wrong state"));
    }

    @Test
    void unexpectedErrorReturns500WithoutInternals() throws Exception {
        expectError(failingMvc(), get("/crash"), 500, "Internal Server Error", "/crash")
                .andExpect(content().string(not(containsString("secret"))));
    }

    private static ResultActions expectError(MockMvc mvc, MockHttpServletRequestBuilder request,
                                             int status, String error, String path) throws Exception {
        return mvc.perform(request)
                .andExpect(status().is(status))
                .andExpect(jsonPath("$.length()").value(6))
                .andExpect(jsonPath("$.timestamp").isNotEmpty())
                .andExpect(jsonPath("$.status").value(status))
                .andExpect(jsonPath("$.error").value(error))
                .andExpect(jsonPath("$.message").isNotEmpty())
                .andExpect(jsonPath("$.path").value(path))
                .andExpect(jsonPath("$.details").isArray());
    }

    private static MockHttpServletRequestBuilder postJson(String path, String body) {
        return post(path).contentType(MediaType.APPLICATION_JSON).content(body);
    }

    private static MockMvc failingMvc() {
        return MockMvcBuilders.standaloneSetup(new FailingController())
                .setControllerAdvice(new ApiExceptionHandler()).build();
    }

    @RestController
    static class FailingController {
        @GetMapping("/conflict")
        void conflict() { throw new ConflictException("wrong state"); }

        @GetMapping("/crash")
        void crash() { throw new IllegalStateException("secret"); }
    }
}
