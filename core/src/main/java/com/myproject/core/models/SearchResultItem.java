package com.myproject.core.models;

public class SearchResultItem {

    private final String title;
    private final String description;
    private final String path;
    private final String lastModified;

    public SearchResultItem(String title, String description, String path, String lastModified) {
        this.title = title;
        this.description = description;
        this.path = path;
        this.lastModified = lastModified;
    }

    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPath() { return path; }
    public String getLastModified() { return lastModified; }
}