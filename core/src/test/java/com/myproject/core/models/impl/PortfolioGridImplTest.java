package com.myproject.core.models.impl;

import com.myproject.core.models.PortfolioGrid;
import io.wcm.testing.mock.aem.junit5.AemContext;
import io.wcm.testing.mock.aem.junit5.AemContextExtension;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import static org.junit.jupiter.api.Assertions.*;

@ExtendWith(AemContextExtension.class)
class PortfolioGridImplTest {

    private final AemContext context = new AemContext();

    @BeforeEach
    void setUp() {
        context.addModelsForClasses(PortfolioGridImpl.class);

        context.create().resource("/content/myproject/en/jcr:content/root/portfolio",
                "sling:resourceType", PortfolioGridImpl.RESOURCE_TYPE,
                "sectionTitle", "Featured Work",
                "sectionSubtitle", "Enterprise AEM solutions and architectures",
                "enableFilter", true,
                "allFilterLabel", "All Projects");

        context.create().resource("/content/myproject/en/jcr:content/root/portfolio/items/item0",
                "title", "Global Commerce Platform",
                "category", "AEMaaCS",
                "summary", "Multi-region AEM Cloud Service implementation.",
                "imagePath", "/content/dam/myproject/commerce.jpg",
                "ctaLabel", "Read Case Study",
                "ctaLink", "/content/myproject/en/case-studies/commerce");

        context.create().resource("/content/myproject/en/jcr:content/root/portfolio/items/item1",
                "title", "Headless Mobile App",
                "category", "Headless",
                "summary", "GraphQL Content Fragments powering iOS and Android.",
                "ctaLink", "https://example.com/demo");
    }

    @Test
    void testPortfolioGridModel() {
        context.currentResource("/content/myproject/en/jcr:content/root/portfolio");
        PortfolioGrid model = context.request().adaptTo(PortfolioGrid.class);

        assertNotNull(model);
        assertFalse(model.isEmpty());
        assertEquals("Featured Work", model.getSectionTitle());
        assertEquals("All Projects", model.getAllFilterLabel());
        assertTrue(model.isEnableFilter());
        assertEquals(2, model.getItems().size());
        assertEquals(2, model.getCategories().size());
        assertEquals("/content/myproject/en/case-studies/commerce.html",
                model.getItems().get(0).getResolvedCtaLink());
        assertFalse(model.getItems().get(0).isExternalLink());
        assertTrue(model.getItems().get(1).isExternalLink());
        assertEquals(PortfolioGridImpl.RESOURCE_TYPE, model.getExportedType());
    }
}