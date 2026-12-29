package lv.elker.web.controller.equipment;


import lv.elker.web.dto.CategoryResponse;
import lv.elker.web.dto.EquipmentResponse;
import lv.elker.web.security.SecurityConfig;
import lv.elker.web.service.EquipmentService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpMethod;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;


@WebMvcTest(EquipmentController.class)
@Import(SecurityConfig.class)
public class EquipmentControllerTest {


    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private EquipmentService equipmentService;

    @Test
    void guestCanOpenEquipmentList() throws Exception {
        when(equipmentService.listEquipment(null)).thenReturn(List.of());

        mockMvc.perform(get("/api/equipment"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void categoryFilterPassesCategoryIdToService() throws Exception {
        EquipmentResponse speaker = new EquipmentResponse(
                2L,
                "DEMO-EQ-01",
                "Compact PA Speaker",
                null,
                new BigDecimal("29.00"),
                "EUR",
                new CategoryResponse(1L, "Speakers", null)
        );
        when(equipmentService.listEquipment(1L)).thenReturn(List.of(speaker));

        mockMvc.perform(get("/api/equipment").param("categoryId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].sku").value("DEMO-EQ-01"))
                .andExpect(jsonPath("$[0].category.id").value(1));

        verify(equipmentService).listEquipment(1L);
    }

    @Test
    void invalidEquipmentIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/equipment/abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(equipmentService);
    }

    @Test
    void invalidCategoryIdReturnsBadRequest() throws Exception {
        mockMvc.perform(get("/api/equipment").param("categoryId", "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        verifyNoInteractions(equipmentService);
    }

    @Test
    void missingEquipmentReturnsNotFound() throws Exception {
        when(equipmentService.findEquipmentById(999999L)).thenReturn(Optional.empty());

        mockMvc.perform(get("/api/equipment/999999"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Equipment not found."));
    }

    @Test
    void unexpectedErrorDoesNotExposeInternalDetails() throws Exception {
        when(equipmentService.listEquipment(null)).thenThrow(new IllegalStateException("internal details"));

        mockMvc.perform(get("/api/equipment"))
                .andExpect(status().isInternalServerError())
                .andExpect(jsonPath("$.status").value(500))
                .andExpect(content().string(not(containsString("internal details"))));
    }

    @ParameterizedTest
    @CsvSource({
            "POST, /api/equipment",
            "PUT, /api/equipment/1",
            "PATCH, /api/equipment/1",
            "DELETE, /api/equipment/1"
    })
    void guestCannotChangeEquipment(String method, String path) throws Exception {
        // A valid token lets us check the access rule instead of failing at the CSRF filter.
        mockMvc.perform(request(HttpMethod.valueOf(method), path).with(csrf()))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value(401));
    }

}
