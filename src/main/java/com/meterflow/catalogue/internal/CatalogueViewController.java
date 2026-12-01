package com.meterflow.catalogue.internal;

import com.meterflow.catalogue.CatalogueService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/catalogue")
class CatalogueViewController {

    private final CatalogueService catalogueService;

    CatalogueViewController(CatalogueService catalogueService) {
        this.catalogueService = catalogueService;
    }

    @GetMapping
    String plansPage(Model model) {
        model.addAttribute("plans", catalogueService.listPlans());
        return "catalogue/plans";
    }
}
