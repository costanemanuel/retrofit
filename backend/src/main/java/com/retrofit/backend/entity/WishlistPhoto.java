package com.retrofit.backend.entity;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.annotations.OnDelete;
import org.hibernate.annotations.OnDeleteAction;
import org.hibernate.type.SqlTypes;

/** Poza unei piese din Wishlist (JPEG micșorat). Se șterge automat odată cu piesa. */
@Entity
@Table(name = "wishlist_photos")
public class WishlistPhoto {

    @Id
    private Long itemId;

    @MapsId
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "item_id")
    @OnDelete(action = OnDeleteAction.CASCADE)
    private WishlistItem item;

    @JdbcTypeCode(SqlTypes.VARBINARY)
    @Column(nullable = false, length = 10_000_000)
    private byte[] data;

    public Long getItemId() { return itemId; }
    public WishlistItem getItem() { return item; }
    public void setItem(WishlistItem item) { this.item = item; }
    public byte[] getData() { return data; }
    public void setData(byte[] data) { this.data = data; }
}
