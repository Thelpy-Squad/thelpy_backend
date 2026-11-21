package thelpy.thelpy_backend.controller;

import tools.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.dto.auth.LinkDeviceRequestDto;
import thelpy.thelpy_backend.dto.auth.LoginRequestDto;
import thelpy.thelpy_backend.dto.auth.TokenRefreshRequestDto;
import thelpy.thelpy_backend.dto.patient.CreatePatientDto;
import thelpy.thelpy_backend.dto.patient.PatientDraftDto;
import thelpy.thelpy_backend.entity.Therapist;
import thelpy.thelpy_backend.repository.TherapistRepository;
import thelpy.thelpy_backend.service.PatientService;
import thelpy.thelpy_backend.service.TherapistService;
import thelpy.thelpy_backend.service.helper.JwtTokenService;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TherapistService therapistService;

    @Autowired
    private PatientService patientService;

    @Autowired
    private TherapistRepository therapistRepository;

    @Autowired
    private JwtTokenService jwtTokenService;

    private Therapist therapist;

    @BeforeEach
    void setUp() {
        therapistService.register(
                "terapeuta.auth@example.com",
                "Haslo123!",
                "Marta",
                "Wiśniewska",
                "dr"
        );
        therapist = therapistRepository.findByEmail("terapeuta.auth@example.com").orElseThrow();
    }

    @Test
    void shouldLoginTherapistSuccessfullyAndSetCookie() throws Exception {
        LoginRequestDto request = LoginRequestDto.builder()
                .email("terapeuta.auth@example.com")
                .password("Haslo123!")
                .build();

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ok", is(true)))
                .andExpect(jsonPath("$.therapist.displayName", is("dr Marta Wiśniewska")))
                .andExpect(jsonPath("$.token", notNullValue()))
                .andExpect(cookie().exists("thelpy_session"));
    }

    @Test
    void shouldRejectInvalidCredentials() throws Exception {
        LoginRequestDto request = LoginRequestDto.builder()
                .email("terapeuta.auth@example.com")
                .password("ZleHaslo!")
                .build();

        mockMvc.perform(post("/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.code", is("INVALID_CREDENTIALS")));
    }

    @Test
    void shouldGetMeWithTherapistToken() throws Exception {
        String token = jwtTokenService.generateTherapistToken(therapist.getId());

        mockMvc.perform(get("/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email", is("terapeuta.auth@example.com")))
                .andExpect(jsonPath("$.displayName", is("dr Marta Wiśniewska")));
    }

    @Test
    void shouldLinkPatientDeviceAndRotateToken() throws Exception {
        PatientDraftDto draft = patientService.confirmNewPatient(
                CreatePatientDto.builder().alias("P-99").build(),
                therapist.getId()
        );

        LinkDeviceRequestDto linkRequest = LinkDeviceRequestDto.builder()
                .code(draft.getPairingCode())
                .build();

        // 1. Link device
        String linkResponseStr = mockMvc.perform(post("/patient/link")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(linkRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()))
                .andExpect(jsonPath("$.alias", is("P-99")))
                .andReturn().getResponse().getContentAsString();

        var linkResponse = objectMapper.readTree(linkResponseStr);
        String refreshToken = linkResponse.get("refreshToken").asText();

        // 2. Refresh token
        TokenRefreshRequestDto refreshRequest = TokenRefreshRequestDto.builder()
                .refreshToken(refreshToken)
                .build();

        mockMvc.perform(post("/patient/token/refresh")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(refreshRequest)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.accessToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", notNullValue()))
                .andExpect(jsonPath("$.refreshToken", not(equalTo(refreshToken))))
                .andExpect(jsonPath("$.patientId", notNullValue()))
                .andExpect(jsonPath("$.alias", is("P-99")));
    }
}
