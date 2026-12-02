package com.retrofit.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

import java.time.LocalDateTime;

/**
 * Poza reală a unei piese din garderobă (opțională).
 * E în tabel separat (wardrobe_photos), nu în wardrobe_items, ca lista garderobei să rămână mică și rapidă:
 * pozele se descarcă doar când chiar trebuie afișate, una câte una, prin GET /api/wardrobe/{id}/photo.
 * Cheia primară e chiar id-ul piesei (@MapsId), deci o piesă are cel mult o poză.
 * ON DELETE CASCADE: când se șterge piesa, baza de date șterge automat și poza.
 */
@Entity
@Table(name = "wardrobe_photos")
public class WardrobePhoto {

    @Id
    private Long itemId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private WardrobeItem item;

    /** Bytes JPEG (deja micșorat pe server la max 1000px). bytea în Postgres, mediumblob în MySQL. */
    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = 10_000_000)
    private byte[] data;

    private String contentType;
    private LocalDateTime updatedAt;

    public Long getItemId() { return itemId; }
    public WardrobeItem getItem() { return item; }
    public void setItem(WardrobeItem item) { this.item = item; }
    public byte[] getData() { return data; }
    public void setData(byte[] data) { this.data = data; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }
}
