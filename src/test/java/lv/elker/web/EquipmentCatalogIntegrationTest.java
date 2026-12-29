package lv.elker.web;

import lv.elker.web.repository.equipment.Equipment;
import lv.elker.web.repository.equipment.EquipmentRepository;
import lv.elker.web.service.RegistrationService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@Import(TestDatabase.class)
@AutoConfigureMockMvc
@Sql(scripts = "/catalog.sql", executionPhase = Sql.ExecutionPhase.BEFORE_TEST_CLASS)
class EquipmentCatalogIntegrationTest {

    @Autowired
    private EquipmentRepository repository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void repositoryReturnsOnlyActiveItemsInIdOrder() {
        assertThat(repository.findAllByActiveTrueOrderByIdAsc())
                .extracting(Equipment::getSku)
                .containsExactly("SPK-001", "LGT-001");
        assertThat(repository.findByIdAndActiveTrue(102L)).isEmpty();
    }

    @Test
    void categoryExcludesInactiveSpeakersAndOtherCategories() throws Exception {
        assertThat(repository.findAllByActiveTrueAndCategory_IdOrderByIdAsc(10L))
                .extracting(Equipment::getSku)
                .containsExactly("SPK-001");

        mockMvc.perform(get("/api/equipment").param("categoryId", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].sku").value("SPK-001"));
    }

    @Test
    void unknownCategoryReturnsEmptyList() throws Exception {
        mockMvc.perform(get("/api/equipment").param("categoryId", "999999"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    @Transactional
    @Sql(statements = "DELETE FROM equipment WHERE id IN (101, 102, 103)")
    void emptyCatalogReturnsEmptyList() throws Exception {
        // Spring rolls back the removal of the three catalog.sql rows after this test.
        assertThat(repository.count()).isZero();
        mockMvc.perform(get("/api/equipment"))
                .andExpect(status().isOk())
                .andExpect(content().json("[]"));
    }

    @Test
    void guestSeesTheSameActiveItemsOnThePageAndInTheApi() throws Exception {
        mockMvc.perform(get("/api/equipment"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].name").value("Portable PA Speaker"))
                .andExpect(jsonPath("$[1].name").value("Stage Light"));

        mockMvc.perform(get("/equipment"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Portable PA Speaker")))
                .andExpect(content().string(containsString("49.00 EUR per day")))
                .andExpect(content().string(containsString("Stage Light")))
                .andExpect(content().string(not(containsString("Inactive Speaker"))));
    }

    @Test
    void guestCanReadActiveEquipmentDetails() throws Exception {
        mockMvc.perform(get("/api/equipment/101"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.sku").value("SPK-001"))
                .andExpect(jsonPath("$.category.name").value("Speakers"))
                .andExpect(jsonPath("$.dailyRate").value(49.00))
                .andExpect(jsonPath("$.currency").value("EUR"));
    }

    @Test
    @Transactional
    void loginOpensTheCatalogPage(@Autowired RegistrationService registration) throws Exception {
        registration.register("catalog@example.test", "catalog-test-password");

        mockMvc.perform(formLogin().user("catalog@example.test").password("catalog-test-password"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/equipment"));
    }

    @Test
    void inactiveEquipmentReturnsNotFound() throws Exception {
        mockMvc.perform(get("/api/equipment/102"))
                .andExpect(status().isNotFound());
    }
}
