package com.retrofit.backend.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "ai_messages")
public class AiMessage {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    
    public static final String SENDER_USER = "USER";
    public static final String SENDER_AI = "AI";

    private String sender; // "USER" sau "AI"
    
    @Column(columnDefinition = "TEXT")
    private String content;
    
    private LocalDateTime timestamp;

    /** true dacă userul a atașat o poză la mesaj (poza nu se salvează, doar faptul că a existat). */
    private Boolean imageAttached;

    @JsonIgnore
    @ManyToOne
    @JoinColumn(name = "session_id")
    private AiSession session;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getSender() { return sender; }
    public void setSender(String sender) { this.sender = sender; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public LocalDateTime getTimestamp() { return timestamp; }
    public void setTimestamp(LocalDateTime timestamp) { this.timestamp = timestamp; }
    public Boolean getImageAttached() { return imageAttached; }
    public void setImageAttached(Boolean imageAttached) { this.imageAttached = imageAttached; }
    public AiSession getSession() { return session; }
    public void setSession(AiSession session) { this.session = session; }
}