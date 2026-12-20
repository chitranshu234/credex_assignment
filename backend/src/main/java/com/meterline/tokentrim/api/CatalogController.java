package com.meterline.tokentrim.api;

import com.meterline.tokentrim.catalog.ModelCatalogService;
import com.meterline.tokentrim.catalog.ModelSpec;
import com.meterline.tokentrim.catalog.ProviderId;
import com.meterline.tokentrim.catalog.QualityRequirement;
import com.meterline.tokentrim.catalog.TaskType;
import java.util.Arrays;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/catalog")
public class CatalogController {

    private final ModelCatalogService catalog;

    public CatalogController(ModelCatalogService catalog) {
        this.catalog = catalog;
    }

    public record EnumOption(String value, String label) {
    }

    public record CatalogResponse(
            String pricingCheckedDate,
            List<EnumOption> providers,
            List<EnumOption> taskTypes,
            List<EnumOption> qualityRequirements,
            List<ModelSpec> models
    ) {
    }

    @GetMapping
    public CatalogResponse getCatalog() {
        List<EnumOption> providers = Arrays.stream(ProviderId.values())
                .map(p -> new EnumOption(p.name(), p.getDisplayName()))
                .toList();
        List<EnumOption> tasks = Arrays.stream(TaskType.values())
                .map(t -> new EnumOption(t.name(), t.getLabel()))
                .toList();
        List<EnumOption> quality = Arrays.stream(QualityRequirement.values())
                .map(q -> new EnumOption(q.name(), q.getLabel()))
                .toList();

        return new CatalogResponse("2026-12-20", providers, tasks, quality, catalog.listAllModels());
    }
}
