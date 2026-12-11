package bd.khaodao;

import java.util.Set;
import java.util.stream.Collectors;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.servlet.mvc.method.annotation.RequestMappingHandlerMapping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:api-contract;MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1",
    "app.admin.password=contract-admin-password"
})
@AutoConfigureMockMvc
class ApiContractTest {
    @Autowired MockMvc mvc;
    @Autowired @Qualifier("requestMappingHandlerMapping") RequestMappingHandlerMapping mappings;

    @Test void preservesFrontendRouteMethods() {
        var routes = mappings.getHandlerMethods().keySet().stream()
            .flatMap(info -> info.getPatternValues().stream().filter(path -> path.startsWith("/api/"))
                .flatMap(path -> info.getMethodsCondition().getMethods().stream().map(method -> method + " " + path)))
            .collect(Collectors.toSet());
        assertEquals(Set.of(
            "GET /api/health", "POST /api/register", "POST /api/login", "POST /api/logout", "GET /api/me",
            "GET /api/users", "POST /api/users/{username}/{action:verify|reject}",
            "GET /api/donations", "POST /api/donations", "PUT /api/donations/{id}", "DELETE /api/donations/{id}",
            "GET /api/requests", "POST /api/requests", "GET /api/requests/{id}/track",
            "POST /api/requests/{id}/{action:accept|pickup|complete|cancel|location}",
            "POST /api/match", "GET /api/report"
        ), routes);
    }

    @Test void servesFrontendAndRetainsApiErrorShape() throws Exception {
        for (String path : Set.of("/", "/api.js", "/assets/js/app.js", "/assets/js/auth.js")) {
            mvc.perform(get(path)).andExpect(status().isOk());
        }
        mvc.perform(get("/api/health")).andExpect(status().isOk())
            .andExpect(header().string("Cache-Control", "no-store"))
            .andExpect(jsonPath("$.status").value("ok"));
        mvc.perform(get("/api/me")).andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.message").value("Please log in again."));
        mvc.perform(post("/api/register").contentType("application/json").content("{"))
            .andExpect(status().isBadRequest()).andExpect(jsonPath("$.message").value("Invalid JSON request."));
    }

    @Test void routesUseExtractedControllers() {
        var controllers = mappings.getHandlerMethods().entrySet().stream()
            .filter(entry -> entry.getKey().getPatternValues().stream().anyMatch(path -> path.startsWith("/api/")))
            .map(entry -> entry.getValue().getBeanType().getSimpleName())
            .collect(Collectors.toSet());
        assertEquals(Set.of("Api", "SessionController", "AccountReviewController",
            "DonationController", "RequestController", "OperationsController"), controllers);
    }
}
