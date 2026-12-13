package com.myproject.core.models;

import com.adobe.cq.export.json.ComponentExporter;
import java.util.List;
import java.util.Map;

public interface PortfolioGrid extends ComponentExporter {
    String getId();
    String getSectionTitle();
    String getSectionSubtitle();
    boolean isEnableFilter();
    String getAllFilterLabel();
    List<PortfolioItem> getItems();
    Map<String, String> getCategories();
    boolean isEmpty();
}