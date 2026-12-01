package com.meterflow.catalogue.internal;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.meterflow.catalogue.BillingInterval;
import com.meterflow.catalogue.CatalogueService;
import com.meterflow.catalogue.ChargeBreakdownDto;
import com.meterflow.catalogue.PlanDto;
import com.meterflow.catalogue.PlanStatus;
import com.meterflow.catalogue.PriceQuoteDto;
import com.meterflow.catalogue.PricingModel;
import com.meterflow.common.Money;
import com.meterflow.config.GlobalExceptionHandler;
import com.meterflow.config.SecurityConfig;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = PlanController.class)
@Import({SecurityConfig.class, GlobalExceptionHandler.class})
class PlanControllerWebMvcTests {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CatalogueService catalogueService;

    @Test
    void createPlanReturnsCreatedOnValidPayload() throws Exception {
        given(catalogueService.createPlan(any())).willReturn(new PlanDto(
                1L, "starter", "Starter", "Starter plan",
                BillingInterval.MONTHLY, PlanStatus.DRAFT,
                Instant.now(), Instant.now(), List.of()
        ));

        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "starter",
                                  "name": "Starter",
                                  "description": "Starter plan",
                                  "billingInterval": "MONTHLY"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.code").value("starter"))
                .andExpect(jsonPath("$.status").value("DRAFT"));
    }

    @Test
    void createPlanReturnsProblemDetailOnValidationError() throws Exception {
        mockMvc.perform(post("/api/v1/plans")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "code": "INVALID CODE",
                                  "name": "",
                                  "billingInterval": "MONTHLY"
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.detail").value("Request validation failed"))
                .andExpect(jsonPath("$.errors.code").exists())
                .andExpect(jsonPath("$.errors.name").exists());
    }

    @Test
    void quoteEndpointReturnsCalculatedQuote() throws Exception {
        given(catalogueService.quotePrice(eq("starter"), eq(null), any()))
                .willReturn(new PriceQuoteDto(
                        "starter", 1, "USD",
                        List.of(new ChargeBreakdownDto(
                                "api", "api_calls", PricingModel.PER_UNIT,
                                1200L, 1000L, 200L, Money.of(new BigDecimal("2.00"), "USD"))),
                        Money.of(new BigDecimal("2.00"), "USD")
                ));

        mockMvc.perform(post("/api/v1/plans/starter/quote")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "usageByMetric": {
                                    "api_calls": 1200
                                  }
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total.amount").value(2.00))
                .andExpect(jsonPath("$.total.currency").value("USD"));
    }
}
