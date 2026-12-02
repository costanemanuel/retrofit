package com.retrofit.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "users")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 40)
    private String username;

    @Column(nullable = false, unique = true, length = 120)
    private String email;

    /** Hash BCrypt, niciodată parola în clar. Nu apare niciodată în JSON. */
    @JsonIgnore
    @Column(nullable = false)
    private String password;

    private LocalDateTime createdAt;

    /** Id-ul contului Google ("sub" din token), dacă userul s-a logat vreodată cu Google. */
    @JsonIgnore
    @Column(unique = true, length = 64)
    private String googleId;

    /**
     * false = cont creat cu Google, fără parolă aleasă de user (parola din DB e una aleatoare).
     * null = cont vechi, tratat ca având parolă.
     */
    @JsonIgnore
    private Boolean hasPassword;

    /**
     * Onboarding (ghidul de la primul login).
     * false = cont nou care încă n-a terminat ghidul; true sau null (conturile vechi) = terminat.
     */
    @JsonIgnore
    private Boolean onboardingCompleted;

    /** Stilul ales în onboarding (ex. "Classic & Tailored"); îl primește și AI Stylist. */
    @Column(length = 60)
    private String preferredStyle;

    /** Ocaziile obișnuite alese în onboarding, separate prin virgulă. */
    @Column(length = 400)
    private String usualOccasions;

    @ManyToOne
    @JoinColumn(name = "role_id")
    private Role role;

    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<AiSession> aiSessions = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "user", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<WardrobeItem> wardrobeItems = new ArrayList<>();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public String getGoogleId() { return googleId; }
    public void setGoogleId(String googleId) { this.googleId = googleId; }
    public Boolean getHasPassword() { return hasPassword; }
    public void setHasPassword(Boolean hasPassword) { this.hasPassword = hasPassword; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
    public List<AiSession> getAiSessions() { return aiSessions; }
    public void setAiSessions(List<AiSession> aiSessions) { this.aiSessions = aiSessions; }
    public List<WardrobeItem> getWardrobeItems() { return wardrobeItems; }
    public void setWardrobeItems(List<WardrobeItem> wardrobeItems) { this.wardrobeItems = wardrobeItems; }

    /** Poate userul să se logheze cu email + parolă? */
    @JsonIgnore
    public Boolean getOnboardingCompleted() { return onboardingCompleted; }
    public void setOnboardingCompleted(Boolean onboardingCompleted) { this.onboardingCompleted = onboardingCompleted; }
    public String getPreferredStyle() { return preferredStyle; }
    public void setPreferredStyle(String preferredStyle) { this.preferredStyle = preferredStyle; }
    public String getUsualOccasions() { return usualOccasions; }
    public void setUsualOccasions(String usualOccasions) { this.usualOccasions = usualOccasions; }

    /** Conturile vechi (null) nu mai trec prin onboarding. */
    public boolean hasCompletedOnboarding() {
        return !Boolean.FALSE.equals(onboardingCompleted);
    }

    public boolean canUsePassword() {
        return hasPassword == null || hasPassword;
    }

    /** Numele rolului ("USER" / "ADMIN"); conturile vechi fără rol sunt tratate ca USER. */
    @JsonIgnore
    public String getRoleName() {
        return role != null && role.getName() != null ? role.getName() : Role.USER;
    }
}
