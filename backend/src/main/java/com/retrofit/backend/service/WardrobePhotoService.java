package com.retrofit.backend.service;

import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.entity.WardrobePhoto;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.WardrobeItemRepository;
import com.retrofit.backend.repository.WardrobePhotoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.util.Base64;

/**
 * Poza reală a unei piese: primește poza (base64 de la telefon sau site), o micșorează, o salvează.
 * Micșorarea se face aici, pe server, cu Java ImageIO: oricât de mare ar fi poza de pe telefon,
 * în baza de date ajunge un JPEG de max 1000px (~100-200 KB), deci nu umplem Neon-ul.
 */
@Service
public class WardrobePhotoService {

    private static final int MAX_SIDE = 1000;
    private static final int MAX_UPLOAD_BYTES = 12 * 1024 * 1024;

    private final WardrobeService wardrobeService;
    private final WardrobeItemRepository items;
    private final WardrobePhotoRepository photos;

    public WardrobePhotoService(WardrobeService wardrobeService, WardrobeItemRepository items,
                                WardrobePhotoRepository photos) {
        this.wardrobeService = wardrobeService;
        this.items = items;
        this.photos = photos;
    }

    @Transactional
    public WardrobeItem upload(Long userId, Long itemId, String base64) {
        WardrobeItem item = wardrobeService.getOwned(userId, itemId);
        byte[] jpeg = toSmallJpeg(decode(base64));

        WardrobePhoto photo = photos.findById(itemId).orElseGet(() -> {
            WardrobePhoto p = new WardrobePhoto();
            p.setItem(item);
            return p;
        });
        photo.setData(jpeg);
        photo.setContentType("image/jpeg");
        photo.setUpdatedAt(LocalDateTime.now());
        photos.save(photo);

        // "Versiunea" pozei: se schimbă la fiecare upload, așa că aplicația știe să nu mai folosească poza veche din cache.
        item.setPhotoVersion(System.currentTimeMillis());
        return items.save(item);
    }

    @Transactional(readOnly = true)
    public WardrobePhoto get(Long userId, Long itemId) {
        wardrobeService.getOwned(userId, itemId); // verifică că piesa e a ta
        return photos.findById(itemId).orElseThrow(() -> ApiException.notFound("Photo"));
    }

    @Transactional
    public WardrobeItem remove(Long userId, Long itemId) {
        WardrobeItem item = wardrobeService.getOwned(userId, itemId);
        photos.findById(itemId).ifPresent(photos::delete);
        item.setPhotoVersion(null);
        return items.save(item);
    }

    static byte[] decode(String base64) {
        if (base64 == null || base64.isBlank()) throw ApiException.badRequest("No photo received.");
        String clean = base64.contains(",") ? base64.substring(base64.indexOf(',') + 1) : base64; // "data:image/jpeg;base64,..."
        try {
            byte[] bytes = Base64.getMimeDecoder().decode(clean);
            if (bytes.length > MAX_UPLOAD_BYTES) throw ApiException.badRequest("The photo is too large (max 12 MB).");
            return bytes;
        } catch (IllegalArgumentException e) {
            throw ApiException.badRequest("The photo could not be read.");
        }
    }

    /** Citește poza, o micșorează (latura cea mai mare = 1000px) și o salvează ca JPEG calitate 82%. */
    static byte[] toSmallJpeg(byte[] input) {
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(input));
            if (source == null) throw ApiException.badRequest("Unsupported image format. Use a JPG or PNG photo.");

            double scale = Math.min(1.0, (double) MAX_SIDE / Math.max(source.getWidth(), source.getHeight()));
            int w = Math.max(1, (int) Math.round(source.getWidth() * scale));
            int h = Math.max(1, (int) Math.round(source.getHeight() * scale));

            BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_RGB);
            Graphics2D g = out.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
            g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
            g.setColor(Color.WHITE); // fundal alb pentru PNG-uri transparente
            g.fillRect(0, 0, w, h);
            g.drawImage(source, 0, 0, w, h, null);
            g.dispose();

            ImageWriter writer = ImageIO.getImageWritersByFormatName("jpeg").next();
            ImageWriteParam param = writer.getDefaultWriteParam();
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(0.82f);
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (ImageOutputStream ios = ImageIO.createImageOutputStream(bytes)) {
                writer.setOutput(ios);
                writer.write(null, new IIOImage(out, null, null), param);
            } finally {
                writer.dispose();
            }
            return bytes.toByteArray();
        } catch (IOException e) {
            throw ApiException.badRequest("The photo could not be processed.");
        }
    }
}
