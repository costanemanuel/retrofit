package com.retrofit.backend.service;

import com.retrofit.backend.dto.BuyCheckDtos.WishlistRequest;
import com.retrofit.backend.dto.BuyCheckDtos.WishlistResponse;
import com.retrofit.backend.dto.WardrobeDtos.WardrobeItemRequest;
import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.entity.WardrobePhoto;
import com.retrofit.backend.entity.WishlistItem;
import com.retrofit.backend.entity.WishlistPhoto;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.WardrobeItemRepository;
import com.retrofit.backend.repository.WardrobePhotoRepository;
import com.retrofit.backend.repository.WishlistPhotoRepository;
import com.retrofit.backend.repository.WishlistRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Wishlist: piesele pe care te gândești să le cumperi.
 * "I bought it" mută piesa în garderobă (cu tot cu poză) și o scoate din Wishlist.
 */
@Service
public class WishlistService {

    private static final int MAX_ITEMS = 100;

    private final WishlistRepository wishlist;
    private final WishlistPhotoRepository photos;
    private final UserService users;
    private final WardrobeService wardrobe;
    private final WardrobeItemRepository wardrobeItems;
    private final WardrobePhotoRepository wardrobePhotos;

    public WishlistService(WishlistRepository wishlist, WishlistPhotoRepository photos, UserService users,
                           WardrobeService wardrobe, WardrobeItemRepository wardrobeItems,
                           WardrobePhotoRepository wardrobePhotos) {
        this.wishlist = wishlist;
        this.photos = photos;
        this.users = users;
        this.wardrobe = wardrobe;
        this.wardrobeItems = wardrobeItems;
        this.wardrobePhotos = wardrobePhotos;
    }

    @Transactional(readOnly = true)
    public List<WishlistResponse> list(Long userId) {
        return wishlist.findByUserIdOrderByCreatedAtDesc(userId).stream().map(WishlistService::toResponse).toList();
    }

    @Transactional
    public WishlistResponse add(Long userId, WishlistRequest req) {
        if (wishlist.countByUserId(userId) >= MAX_ITEMS) throw ApiException.badRequest("Your wishlist is full.");
        WardrobeItemRequest p = req.piece();
        WishlistItem item = new WishlistItem();
        item.setUser(users.getById(userId));
        item.setName(p.customName().trim());
        item.setCategory(p.category());
        item.setColor(p.color());
        item.setFabric(p.fabric());
        item.setPattern(p.pattern());
        item.setFit(p.fit());
        item.setSeason(p.season());
        item.setNotes(p.notes());
        item.setPrice(req.price());
        item.setScore(req.score());
        item.setVerdict(req.verdict());
        item.setCreatedAt(LocalDateTime.now());
        item = wishlist.save(item);

        if (req.photoData() != null && !req.photoData().isBlank()) {
            WishlistPhoto photo = new WishlistPhoto();
            photo.setItem(item);
            photo.setData(WardrobePhotoService.toSmallJpeg(WardrobePhotoService.decode(req.photoData())));
            photos.save(photo);
            item.setHasPhoto(true);
        }
        return toResponse(item);
    }

    @Transactional(readOnly = true)
    public byte[] photo(Long userId, Long id) {
        owned(userId, id);
        return photos.findById(id).map(WishlistPhoto::getData).orElseThrow(() -> ApiException.notFound("Photo"));
    }

    @Transactional
    public void remove(Long userId, Long id) {
        WishlistItem item = owned(userId, id);
        photos.findById(id).ifPresent(photos::delete);
        wishlist.delete(item);
    }

    /** "I bought it": piesa devine piesă de garderobă, cu tot cu poză, și dispare din Wishlist. */
    @Transactional
    public WardrobeItem bought(Long userId, Long id) {
        WishlistItem w = owned(userId, id);
        WardrobeItem created = wardrobe.create(userId, new WardrobeItemRequest(w.getName(), w.getCategory(), w.getColor(),
                w.getFabric(), w.getPattern(), w.getFit(), w.getSeason(), w.getNotes(), null, w.getPrice()));
        photos.findById(id).ifPresent(p -> {
            WardrobePhoto photo = new WardrobePhoto();
            photo.setItem(created);
            photo.setData(p.getData());
            photo.setContentType("image/jpeg");
            photo.setUpdatedAt(LocalDateTime.now());
            wardrobePhotos.save(photo);
            created.setPhotoVersion(System.currentTimeMillis());
            wardrobeItems.save(created);
            photos.delete(p);
        });
        wishlist.delete(w);
        return created;
    }

    private WishlistItem owned(Long userId, Long id) {
        return wishlist.findByIdAndUserId(id, userId).orElseThrow(() -> ApiException.notFound("Wishlist item"));
    }

    private static WishlistResponse toResponse(WishlistItem i) {
        return new WishlistResponse(i.getId(), i.getName(), i.getCategory(), i.getColor(), i.getFabric(), i.getPattern(),
                i.getFit(), i.getSeason(), i.getNotes(), i.getPrice(), i.getScore(), i.getVerdict(), i.isHasPhoto(),
                i.getCreatedAt());
    }
}
