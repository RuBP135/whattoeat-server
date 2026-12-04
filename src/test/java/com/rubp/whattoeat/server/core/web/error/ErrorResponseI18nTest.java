package com.rubp.whattoeat.server.core.web.error;

import com.rubp.whattoeat.server.feature.account.domain.Role;
import com.rubp.whattoeat.server.feature.auth.config.SecurityConfig;
import com.rubp.whattoeat.server.feature.auth.domain.JwtTokenType;
import com.rubp.whattoeat.server.feature.auth.service.JwtTokenService;
import com.rubp.whattoeat.server.testsupport.JwtTestKeys;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ClassPathResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = ErrorResponseI18nTest.ProbeController.class)
@ActiveProfiles("test")
@Import({SecurityConfig.class, JwtTokenService.class, ErrorResponseI18nTest.ProbeController.class})
public class ErrorResponseI18nTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private JwtTokenService jwtTokenService;

    @DynamicPropertySource
    static void jwtProperties(DynamicPropertyRegistry registry) throws Exception {
        JwtTestKeys keys = JwtTestKeys.generatePemKeyPair();
        registry.add("jwt.private-key-location", keys::privateKey);
        registry.add("jwt.public-key-location", keys::publicKey);
    }

    @Test
    public void mvcException_shouldDefaultToChineseWhenHeaderAbsent() throws Exception {
        mockMvc.perform(get("/api/test/probe").param("id", "invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求参数无效"));
    }

    @Test
    public void mvcException_shouldReturnChineseForZhHeader() throws Exception {
        mockMvc.perform(get("/api/test/probe")
                        .param("id", "invalid")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "zh-CN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求参数无效"));
    }

    @Test
    public void mvcException_shouldReturnEnglishForEnHeader() throws Exception {
        mockMvc.perform(get("/api/test/probe")
                        .param("id", "invalid")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Invalid request parameters"));
    }

    @Test
    public void mvcException_shouldNegotiatePriorityAndFallbackToChineseForUnsupportedLanguage() throws Exception {
        mockMvc.perform(get("/api/test/probe")
                        .param("id", "invalid")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "fr-FR, en;q=0.8"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Invalid request parameters"));

        mockMvc.perform(get("/api/test/probe")
                        .param("id", "invalid")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "ja-JP"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求参数无效"));
    }

    @Test
    public void securityUnauthorized_shouldReturnLocalizedMessage() throws Exception {
        mockMvc.perform(post("/api/test/protected"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_ACCESS_TOKEN"))
                .andExpect(jsonPath("$.message").value("access token 无效或已过期"));

        mockMvc.perform(post("/api/test/protected")
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code").value("INVALID_ACCESS_TOKEN"))
                .andExpect(jsonPath("$.message").value("Access token is invalid or expired"));
    }

    @Test
    public void securityForbidden_shouldReturnLocalizedMessage() throws Exception {
        String accessToken = jwtTokenService.createToken(123L, Role.USER, JwtTokenType.ACCESS);

        mockMvc.perform(post("/api/admin/test/protected")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value("权限不足"));

        mockMvc.perform(post("/api/admin/test/protected")
                        .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                        .header(HttpHeaders.ACCEPT_LANGUAGE, "en-US"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ACCESS_DENIED"))
                .andExpect(jsonPath("$.message").value("Access denied"));
    }

    @Test
    public void validationCustomMessage_shouldReturnLocalizedCustomMessage() throws Exception {
        performValidationRequest("/api/test/validation/custom", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("该档口下已存在同名菜品"));

        performValidationRequest("/api/test/validation/custom", "en-US")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("A dish with this name already exists in this stall"));
    }

    @Test
    public void validationDefaultMessage_shouldFallbackToGenericInvalidParameter() throws Exception {
        performValidationRequest("/api/test/validation/default", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求参数无效"));

        performValidationRequest("/api/test/validation/default", "en-US")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Invalid request parameters"));
    }

    @Test
    public void validationLiteralOrUnknownKey_shouldFallbackToGenericInvalidParameter() throws Exception {
        performValidationRequest("/api/test/validation/literal", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求参数无效"));

        performValidationRequest("/api/test/validation/literal", "en-US")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Invalid request parameters"));

        performValidationRequest("/api/test/validation/missing-key", null)
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("请求参数无效"));

        performValidationRequest("/api/test/validation/missing-key", "en-US")
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("INVALID_REQUEST"))
                .andExpect(jsonPath("$.message").value("Invalid request parameters"));
    }

    @Test
    public void messageBundles_shouldHaveMatchingNonBlankEntries() throws IOException {
        Properties zhMessages = loadProperties("i18n/messages.properties");
        Properties enMessages = loadProperties("i18n/messages_en.properties");

        assertFalse(zhMessages.isEmpty());
        assertEquals(zhMessages.stringPropertyNames(), enMessages.stringPropertyNames());

        for (String key : zhMessages.stringPropertyNames()) {
            assertFalse(zhMessages.getProperty(key).isBlank(), "Blank zh message for key: " + key);
            assertFalse(enMessages.getProperty(key).isBlank(), "Blank en message for key: " + key);
        }
    }

    private Properties loadProperties(String path) throws IOException {
        Properties properties = new Properties();
        try (var reader = new InputStreamReader(new ClassPathResource(path).getInputStream(), StandardCharsets.UTF_8)) {
            properties.load(reader);
        }
        return properties;
    }

    private ResultActions performValidationRequest(String path, String acceptLanguage) throws Exception {
        String accessToken = jwtTokenService.createToken(123L, Role.USER, JwtTokenType.ACCESS);
        var request = post(path)
                .header(HttpHeaders.AUTHORIZATION, "Bearer " + accessToken)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"value\":\"\"}");
        if (acceptLanguage != null) {
            request.header(HttpHeaders.ACCEPT_LANGUAGE, acceptLanguage);
        }
        return mockMvc.perform(request);
    }

    @RestController
    static class ProbeController {

        @GetMapping("/api/test/probe")
        public String probe(@RequestParam("id") int id) {
            return Integer.toString(id);
        }

        @PostMapping("/api/test/protected")
        public void protectedEndpoint() {
        }

        @PostMapping("/api/admin/test/protected")
        public void adminProtectedEndpoint() {
        }

        @PostMapping("/api/test/validation/custom")
        public void validationCustom(@Valid @RequestBody CustomMessageRequest request) {
        }

        @PostMapping("/api/test/validation/default")
        public void validationDefault(@Valid @RequestBody DefaultMessageRequest request) {
        }

        @PostMapping("/api/test/validation/literal")
        public void validationLiteral(@Valid @RequestBody LiteralMessageRequest request) {
        }

        @PostMapping("/api/test/validation/missing-key")
        public void validationMissingKey(@Valid @RequestBody MissingKeyMessageRequest request) {
        }

        record CustomMessageRequest(@NotBlank(message = "{dish.name_exists}") String value) {
        }

        record DefaultMessageRequest(@NotBlank String value) {
        }

        record LiteralMessageRequest(@NotBlank(message = "raw literal") String value) {
        }

        record MissingKeyMessageRequest(@NotBlank(message = "{nonexistent.validation.key}") String value) {
        }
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
