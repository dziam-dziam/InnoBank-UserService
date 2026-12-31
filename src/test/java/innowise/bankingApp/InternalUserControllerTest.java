package innowise.bankingApp;

import innowise.bankingApp.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.RequestPostProcessor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class InternalUserControllerTest {

    private static final String USER = """
            {"name": "Jan", "surname": "Kowalski", "birthDate": "1990-05-20", "email": "jan@example.com"}
            """;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserRepository users;

    @BeforeEach
    void clean() {
        users.deleteAll();
    }

    @Test
    void gatewayCreatesAndDeletesUser() throws Exception {
        mockMvc.perform(post("/internal/users").with(gateway())
                        .contentType(MediaType.APPLICATION_JSON).content(USER))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.active").value(true));

        Long id = users.findAll().getFirst().getId();
        mockMvc.perform(delete("/internal/users/{id}", id).with(gateway()))
                .andExpect(status().isNoContent());
        assertEquals(0, users.count());
    }

    @Test
    void duplicateEmail_returns409() throws Exception {
        mockMvc.perform(post("/internal/users").with(gateway())
                .contentType(MediaType.APPLICATION_JSON).content(USER)).andExpect(status().isCreated());

        mockMvc.perform(post("/internal/users").with(gateway())
                .contentType(MediaType.APPLICATION_JSON).content(USER)).andExpect(status().isConflict());
    }

    @Test
    void otherCallersCannotCreateOrDeleteUsers() throws Exception {
        mockMvc.perform(post("/internal/users")
                .contentType(MediaType.APPLICATION_JSON).content(USER)).andExpect(status().isUnauthorized());
        mockMvc.perform(post("/internal/users").with(orderService())
                .contentType(MediaType.APPLICATION_JSON).content(USER)).andExpect(status().isForbidden());
        mockMvc.perform(delete("/internal/users/1").with(orderService())).andExpect(status().isForbidden());
    }

    @Test
    void orderServiceGetsUserByIdAndByEmail() throws Exception {
        Long id = createUser();

        mockMvc.perform(get("/internal/users/{id}/details", id).with(orderService()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.name").value("Jan"))
                .andExpect(jsonPath("$.surname").value("Kowalski"))
                .andExpect(jsonPath("$.birthDate").value("1990-05-20"))
                .andExpect(jsonPath("$.email").value("jan@example.com"))
                .andExpect(jsonPath("$.active").value(true));
        mockMvc.perform(get("/internal/users/by-email").param("email", "jan@example.com").with(orderService()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id));
    }

    @Test
    void missingUser_returns404() throws Exception {
        mockMvc.perform(get("/internal/users/999999/details").with(orderService()))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/internal/users/by-email").param("email", "nobody@example.com").with(orderService()))
                .andExpect(status().isNotFound());
    }

    @Test
    void invalidParameters_return400() throws Exception {
        mockMvc.perform(get("/internal/users/abc/details").with(orderService()))
                .andExpect(status().isBadRequest());
        mockMvc.perform(get("/internal/users/by-email").with(orderService()))
                .andExpect(status().isBadRequest());
    }

    @Test
    void onlyOrderServiceCanReadUserDetails() throws Exception {
        Long id = createUser();
        RequestPostProcessor authService = httpBasic("authentication-service", "test-auth-password");

        for (String path : new String[]{"/internal/users/" + id + "/details", "/internal/users/by-email?email=jan@example.com"}) {
            mockMvc.perform(get(path)).andExpect(status().isUnauthorized());
            mockMvc.perform(get(path).with(authService)).andExpect(status().isForbidden());
            mockMvc.perform(get(path).with(gateway())).andExpect(status().isForbidden());
        }
        mockMvc.perform(get("/internal/users/{id}", id).with(authService)).andExpect(status().isOk());
        mockMvc.perform(get("/internal/users/{id}", id).with(orderService())).andExpect(status().isOk());
    }

    private Long createUser() throws Exception {
        mockMvc.perform(post("/internal/users").with(gateway())
                .contentType(MediaType.APPLICATION_JSON).content(USER)).andExpect(status().isCreated());
        return users.findAll().getFirst().getId();
    }

    private static RequestPostProcessor orderService() {
        return httpBasic("order-service", "test-order-password");
    }

    private static RequestPostProcessor gateway() {
        return httpBasic("api-gateway", "test-gateway-password");
    }
}
