package com.retrofit.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "wardrobe_items")
public class WardrobeItem {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private LocalDateTime addedAt;

    /** Proprietarul piesei. Nu se trimite în JSON (fiecare user își vede oricum doar piesele lui). */
    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToOne
    @JoinColumn(name = "garment_id", nullable = true)
    private Garment garment;

    private String customName;
    private String category;
    private String color;
    private String fabric;
    private String pattern;
    private String fit;
    private String season;

    @Column(columnDefinition = "TEXT")
    private String notes;

    /**
     * null = piesa nu are poză reală (se afișează iconița).
     * Altfel = momentul ultimului upload; clienții îl pun în URL-ul pozei (?v=...) ca să nu afișeze o poză veche din cache.
     */
    private Long photoVersion;

    /** Cât a costat piesa (lei), opțional — pentru cost per wear real în Insights. */
    private Double price;

    /** „In the laundry”: piesa e la spălat → Today nu o propune până o marchezi înapoi. */
    private Boolean inLaundry;

    /** Piesă din garderoba demo („Try a sample wardrobe”): se vede cu eticheta SAMPLE și se șterge dintr-o apăsare. */
    private Boolean sample;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public LocalDateTime getAddedAt() { return addedAt; }
    public void setAddedAt(LocalDateTime addedAt) { this.addedAt = addedAt; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public Garment getGarment() { return garment; }
    public void setGarment(Garment garment) { this.garment = garment; }

    public String getCustomName() { return customName; }
    public void setCustomName(String customName) { this.customName = customName; }

    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }

    public String getColor() { return color; }
    public void setColor(String color) { this.color = color; }

    public String getFabric() { return fabric; }
    public void setFabric(String fabric) { this.fabric = fabric; }

    public String getPattern() { return pattern; }
    public void setPattern(String pattern) { this.pattern = pattern; }

    public String getFit() { return fit; }
    public void setFit(String fit) { this.fit = fit; }

    public String getSeason() { return season; }
    public void setSeason(String season) { this.season = season; }

    public String getNotes() { return notes; }
    public Double getPrice() { return price; }
    public Boolean getInLaundry() { return Boolean.TRUE.equals(inLaundry); }
    public void setInLaundry(Boolean inLaundry) { this.inLaundry = inLaundry; }
    public Boolean getSample() { return Boolean.TRUE.equals(sample); }
    public void setSample(Boolean sample) { this.sample = sample; }
    public void setPrice(Double price) { this.price = price; }
    public void setNotes(String notes) { this.notes = notes; }

    public Long getPhotoVersion() { return photoVersion; }
    public void setPhotoVersion(Long photoVersion) { this.photoVersion = photoVersion; }

    public String getEffectiveName() {
        if (customName != null && !customName.isBlank()) return customName;
        return (garment != null && garment.getName() != null) ? garment.getName() : "Piesă vestimentară";
    }

    public String getEffectiveCategory() {
        if (category != null && !category.isBlank()) return category;
        return (garment != null && garment.getCategory() != null) ? garment.getCategory().getName() : "General";
    }

    public String getEffectiveColor() {
        if (color != null && !color.isBlank()) return color;
        return (garment != null && garment.getColor() != null) ? garment.getColor() : "Nespecificat";
    }

    public String getEffectiveFabric() {
        if (fabric != null && !fabric.isBlank()) return fabric;
        return (garment != null && garment.getFabric() != null) ? garment.getFabric() : "Wool";
    }

    public String getEffectivePattern() {
        if (pattern != null && !pattern.isBlank()) return pattern;
        return "Solid";
    }
}