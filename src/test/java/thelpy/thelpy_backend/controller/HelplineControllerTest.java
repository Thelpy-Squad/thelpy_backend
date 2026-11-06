package thelpy.thelpy_backend.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import thelpy.thelpy_backend.entity.Helpline;
import thelpy.thelpy_backend.repository.HelplineRepository;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class HelplineControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private HelplineRepository helplineRepository;

    @BeforeEach
    void setUp() {
        helplineRepository.save(Helpline.builder()
                .name("Kryzysowy Telefon Zaufania")
                .number("116 123")
                .availability("24/7")
                .sortOrder(1)
                .build());
    }

    @Test
    void shouldReturnPublicHelplinesWithoutAuth() throws Exception {
        mockMvc.perform(get("/helplines"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$[0].name", is("Kryzysowy Telefon Zaufania")))
                .andExpect(jsonPath("$[0].number", is("116 123")));
    }
}
