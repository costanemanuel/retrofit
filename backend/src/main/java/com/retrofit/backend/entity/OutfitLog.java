package com.retrofit.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "outfit_logs")
public class OutfitLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String title;
    private String occasion;
    private LocalDate wornDate;
    private LocalDateTime createdAt;

    @Column(columnDefinition = "TEXT")
    private String notes;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "user_id")
    private User user;

    @ManyToMany
    @JoinTable(
        name = "outfit_log_items",
        joinColumns = @JoinColumn(name = "outfit_log_id"),
        inverseJoinColumns = @JoinColumn(name = "wardrobe_item_id")
    )
    private List<WardrobeItem> items = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getOccasion() { return occasion; }
    public void setOccasion(String occasion) { this.occasion = occasion; }

    public LocalDate getWornDate() { return wornDate; }
    public void setWornDate(LocalDate wornDate) { this.wornDate = wornDate; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getNotes() { return notes; }
    public void setNotes(String notes) { this.notes = notes; }

    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }

    public List<WardrobeItem> getItems() { return items; }
    public void setItems(List<WardrobeItem> items) { this.items = items; }
}