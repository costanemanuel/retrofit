package com.retrofit.backend.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "style_rules")
public class StyleRule {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    private String ruleNumber; // ex: "01"
    private String title;
    
    @Column(columnDefinition = "TEXT")
    private String shortText;
    
    @Column(columnDefinition = "TEXT")
    private String detailedText;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getRuleNumber() { return ruleNumber; }
    public void setRuleNumber(String ruleNumber) { this.ruleNumber = ruleNumber; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public String getShortText() { return shortText; }
    public void setShortText(String shortText) { this.shortText = shortText; }
    public String getDetailedText() { return detailedText; }
    public void setDetailedText(String detailedText) { this.detailedText = detailedText; }
}