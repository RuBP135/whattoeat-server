package com.rubp.whattoeat.server.feature.dish.controller;

import com.rubp.whattoeat.server.feature.account.domain.Role;
import com.rubp.whattoeat.server.feature.auth.config.SecurityConfig;
import com.rubp.whattoeat.server.feature.auth.domain.JwtTokenType;
import com.rubp.whattoeat.server.feature.auth.service.JwtTokenService;
import com.rubp.whattoeat.server.feature.dish.domain.DishModerationPayload;
import com.rubp.whattoeat.server.feature.dish.exception.DishAlreadyExistsException;
import com.rubp.whattoeat.server.feature.dish.model.DishRequest;
import com.rubp.whattoeat.server.feature.dish.service.DishService;
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationOperation;
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationResourceType;
import com.rubp.whattoeat.server.feature.moderation.domain.ModerationStatus;
import com.rubp.whattoeat.server.feature.moderation.model.ModerationResponse;
import com.rubp.whattoeat.server.feature.stall.exception.StallNotFoundException;
import com.rubp.whattoeat.server.testsupport.JwtTestKeys;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.json.JsonMapper;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.List;

import static org.hamcrest.Matchers.nullValue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = DishController.class)
@ActiveProfiles("test")
@Import({JwtTokenService.class, SecurityConfig.class})
public class DishControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @Autowired
    private JsonMapper jsonMapper;

    @MockitoBean
    private DishService dishService;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) throws Exception {
        JwtTestKeys keys = JwtTestKeys.generatePemKeyPair();
        registry.add("jwt.private-key-location", keys::privateKey);
        registry.add("jwt.public-key-location", keys::publicKey);
    }

    @Test
    public void submitDish_shouldReturnAcceptedWithModerationAndTrimNameForUser() throws Exception {
        Instant createdAt = Instant.parse("2026-11-30T04:00:00Z");
        ModerationResponse response = createModerationResponse("红烧肉", 12L, createdAt);
        when(dishService.submitDish(eq(123L), eq(12L), any(DishRequest.class))).thenReturn(response);

        performSubmit(Role.USER, 123L, 12L, "{\"name\": \"  红烧肉  \"}")
                .andExpect(status().isAccepted())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
                .andExpect(jsonPath("$.id").value(55))
                .andExpect(jsonPath("$.status").value("PENDING"))
                .andExpect(jsonPath("$.operation").value("CREATE"))
                .andExpect(jsonPath("$.resourceType").value("DISH"))
                .andExpect(jsonPath("$.resourceId").value(nullValue()))
                .andExpect(jsonPath("$.payload.name").value("红烧肉"))
                .andExpect(jsonPath("$.payload.stallId").value(12))
                .andExpect(jsonPath("$.rejectReason").value(nullValue()))
                .andExpect(jsonPath("$.createdAt").value("2026-11-30T04:00:00Z"))
                .andExpect(jsonPath("$.moderatedAt").value(nullValue()));

        ArgumentCaptor<DishRequest> requestCaptor = ArgumentCaptor.forClass(DishRequest.class);
        verify(dishService).submitDish(eq(123L), eq(12L), requestCaptor.capture());
        assertEquals("红烧肉", requestCaptor.getValue().getName());
    }

    @Test
    public void submitDish_shouldAllowAdminUser() throws Exception {
        Instant createdAt = Instant.parse("2026-11-30T04:00:00Z");
        ModerationResponse response = createModerationResponse("宫保鸡丁", 99L, createdAt);
        when(dishService.submitDish(eq(456L), eq(99L), any(DishRequest.class))).thenReturn(response);

        performSubmit(Role.ADMIN, 456L, 99L, "{\"name\": \"宫保鸡丁\"}")
                .andExpect(status().isAccepted())
                .andExpect(jsonPath("$.id").value(55))
                .andExpect(jsonPath("$.payload.name").value("宫保鸡丁"))
                .andExpect(jsonPath("$.payload.stallId").value(99));

        verify(dishService).submitDish(eq(456L), eq(99L), any(DishRequest.class));
    }

    @Test
    public void submitDish_shouldRejectUnauthenticatedRequest() throws Exception {
        mockMvc.perform(post("/api/stalls/{stallId}/dishes", 12L)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"红烧肉\"}"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_ACCESS_TOKEN"));

        verifyNoInteractions(dishService);
    }

    @Test
    public void submitDish_shouldRejectInvalidRequestBody() throws Exception {
        List<String> invalidBodies = List.of(
                "{\"name\": \"   \"}",
                "{\"name\": \"" + "a".repeat(81) + "\"}",
                "{}",
                "{\"name\": 123}"
        );

        for (String body : invalidBodies) {
            performSubmit(Role.USER, 123L, 12L, body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.code").value("INVALID_REQUEST"));
        }

        verifyNoInteractions(dishService);
    }

    @Test
    public void submitDish_shouldReturnNotFoundWhenStallUnavailable() throws Exception {
        when(dishService.submitDish(eq(123L), eq(12L), any(DishRequest.class)))
                .thenThrow(new StallNotFoundException());

        performSubmit(Role.USER, 123L, 12L, "{\"name\": \"红烧肉\"}")
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("STALL_NOT_FOUND"));
    }

    @Test
    public void submitDish_shouldReturnConflictWhenDishAlreadyExists() throws Exception {
        when(dishService.submitDish(eq(123L), eq(12L), any(DishRequest.class)))
                .thenThrow(new DishAlreadyExistsException());

        performSubmit(Role.USER, 123L, 12L, "{\"name\": \"红烧肉\"}")
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("DISH_NAME_EXISTS"));
    }

    private ResultActions performSubmit(Role role, long userId, long stallId, String body) throws Exception {
        String accessToken = jwtTokenService.createToken(userId, role, JwtTokenType.ACCESS);
        return mockMvc.perform(post("/api/stalls/{stallId}/dishes", stallId)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content(body));
    }

    private ModerationResponse createModerationResponse(String dishName, long stallId, Instant createdAt) {
        JsonNode payloadNode = jsonMapper.valueToTree(new DishModerationPayload(dishName, stallId));
        return new ModerationResponse(
                55L,
                ModerationStatus.PENDING,
                ModerationOperation.CREATE,
                ModerationResourceType.DISH,
                null,
                payloadNode,
                null,
                createdAt,
                null
        );
    }

    @TestConfiguration(proxyBeanMethods = false)
    @EnableWebSecurity
    static class TestConfig {

        @Bean
        Clock clock() {
            return Clock.fixed(Instant.now(), ZoneOffset.UTC);
        }
    }
}
