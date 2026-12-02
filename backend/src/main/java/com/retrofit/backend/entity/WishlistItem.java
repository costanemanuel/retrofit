package com.retrofit.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;

import java.time.LocalDateTime;

/**
 * O piesă salvată din "Should I buy it?" ca s-o cumperi (poate) mai târziu.
 * Are aceleași câmpuri ca o piesă din garderobă, plus prețul și verdictul primit.
 * Poza stă separat (WishlistPhoto), ca lista să rămână rapidă.
 */
@Entity
@Table(name = "wishlist_items")
public class WishlistItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    @OnDelete(action = OnDeleteAction.CASCADE)
    private User user;

    @Column(nullable = false, length = 120)
    private String name;
    @Column(length = 60) private String category;
    @Column(length = 255) private String color;
    @Column(length = 120) private String fabric;
    @Column(length = 60) private String pattern;
    @Column(length = 80) private String fit;
    @Column(length = 80) private String season;
    @Column(columnDefinition = "TEXT") private String notes;

    private Double price;
    private Integer score;
    @Column(length = 10) private String verdict;
    private boolean hasPhoto;
    private LocalDateTime createdAt;

    public Long getId() { return id; }
    public User getUser() { return user; }
    public void setUser(User user) { this.user = user; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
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
    public void setNotes(String notes) { this.notes = notes; }
    public Double getPrice() { return price; }
    public void setPrice(Double price) { this.price = price; }
    public Integer getScore() { return score; }
    public void setScore(Integer score) { this.score = score; }
    public String getVerdict() { return verdict; }
    public void setVerdict(String verdict) { this.verdict = verdict; }
    public boolean isHasPhoto() { return hasPhoto; }
    public void setHasPhoto(boolean hasPhoto) { this.hasPhoto = hasPhoto; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
