package com.retrofit.backend.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.retrofit.backend.dto.WardrobeDtos.ScanResult;
import com.retrofit.backend.exception.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * "Scan a piece": faci o poză la o haină, iar AI-ul (Gemini, model multimodal = înțelege imagini)
 * îți spune ce e: nume, categorie, culori, material, model, croială, anotimpuri.
 *
 * Nu antrenăm noi un model de machine learning: folosim un model deja antrenat de Google pe miliarde
 * de imagini. Partea noastră e "prompt engineering" + validare:
 *   1. îi dăm EXACT listele de opțiuni din aplicație (aceleași ca în formular),
 *   2. îi cerem răspunsul ca JSON (responseMimeType = application/json),
 *   3. verificăm fiecare câmp: ce nu e în liste e aruncat, deci formularul primește doar valori valide.
 */
@Service
public class GarmentScanService {

    private static final int DAILY_SCANS = 30;

    // --- Aceleași liste ca pe site (MyWardrobeView.vue) și în aplicația mobilă (lib/wardrobe.ts) ---
    static final List<String> CATEGORIES = List.of(
            "Tops", "Tailoring", "Outerwear", "Bottoms", "Activewear", "Footwear", "Accessories", "One-pieces");
    static final List<String> COLORS = List.of(
            "Cream", "Ivory White", "Sand Beige", "Camel", "Taupe", "Espresso Brown", "Chocolate Brown", "Olive",
            "Sage Green", "Forest Green", "Navy", "Slate Blue", "Light Blue", "Charcoal", "Heather Grey", "Burgundy",
            "Terracotta", "Mustard Ochre", "Black");
    static final List<String> FABRICS = List.of(
            "Wool", "Cashmere", "Merino Wool", "Cotton", "Cotton-Elastane Blend", "Heavyweight Cotton / Fleece",
            "French Terry", "Polyester / Dry-Fit", "Performance / Technical Knit", "Linen", "Tweed", "Flannel",
            "Denim", "Corduroy", "Leather", "Suede", "Silk", "Stainless Steel / Metal", "Canvas");
    static final List<String> PATTERNS = List.of(
            "Solid", "Pinstripe", "Striped", "Checked", "Herringbone", "Houndstooth", "Floral");
    static final List<String> GARMENT_FITS = List.of(
            "Slim Fit", "Regular Fit", "Relaxed Fit", "Loose Fit", "Oversized Fit", "Boxy Fit", "Straight Fit",
            "Wide Leg Fit", "Barrel Fit", "Balloon Fit", "Skinny Fit", "Tapered Fit");
    static final List<String> FOOTWEAR_STYLES = List.of(
            "Penny Loafers", "Tassel Loafers", "Horsebit Loafers", "Oxford / Dress Shoes", "Derby / Brogues",
            "Chelsea Boots", "Chukka / Desert Boots", "Minimalist Leather Sneakers", "Retro / Athletic Sneakers",
            "Running / Gym Trainers");
    static final List<String> ACCESSORY_TYPES = List.of(
            "Dress Watch (Strap)", "Classic Watch (Bracelet)", "Sport / Smartwatch", "Classic Belt",
            "Braided / Casual Belt", "Gloves", "Driving Gloves", "Necktie / Bowtie", "Pocket Square",
            "Scarf / Winter Muffler", "Classic Sunglasses", "Briefcase / Weekender Bag", "Cardholder / Wallet",
            "Hat / Flat Cap");
    static final List<String> SEASONS = List.of("Spring", "Summer", "Autumn", "Winter");

    private final GeminiClient gemini;
    /** Câte scanări a făcut fiecare user azi (în memorie; se resetează la restart, suficient ca protecție). */
    private final Map<Long, int[]> usage = new ConcurrentHashMap<>();
    private final Map<Long, LocalDate> usageDay = new ConcurrentHashMap<>();

    public GarmentScanService(GeminiClient gemini) {
        this.gemini = gemini;
    }

    public ScanResult scan(Long userId, String base64) {
        if (!gemini.isConfigured()) {
            throw new ApiException(HttpStatus.SERVICE_UNAVAILABLE, "The AI is not configured on the server.");
        }
        countScan(userId);

        // Micșorăm poza înainte (max 1000px): upload mai rapid la Gemini, același rezultat.
        byte[] small = WardrobePhotoService.toSmallJpeg(WardrobePhotoService.decode(base64));
        String image = Base64.getEncoder().encodeToString(small);

        JsonNode json = gemini.generateJson(prompt(), new GeminiClient.Image("image/jpeg", image))
                .orElseThrow(() -> new ApiException(HttpStatus.SERVICE_UNAVAILABLE,
                        "The AI is busy right now. Try again in a minute."));

        if (!json.path("isGarment").asBoolean(true)) {
            throw ApiException.badRequest("I couldn't find a clothing piece in this photo. Try a clearer photo of one piece.");
        }

        String category = pick(json.path("category").asText(""), CATEGORIES, "Tops");
        List<String> fits = category.equals("Footwear") ? FOOTWEAR_STYLES
                : category.equals("Accessories") ? ACCESSORY_TYPES : GARMENT_FITS;

        List<String> colors = new ArrayList<>();
        for (JsonNode c : json.path("colors")) {
            String color = pick(c.asText(""), COLORS, null);
            if (color != null && !colors.contains(color) && colors.size() < 3) colors.add(color);
        }
        List<String> seasons = new ArrayList<>();
        for (JsonNode s : json.path("seasons")) {
            String season = pick(s.asText(""), SEASONS, null);
            if (season != null && !seasons.contains(season)) seasons.add(season);
        }

        String name = json.path("name").asText("").trim();
        if (name.isEmpty()) name = "New piece";
        if (name.length() > 100) name = name.substring(0, 100);
        String notes = json.path("notes").asText("").trim();
        if (notes.length() > 300) notes = notes.substring(0, 300);

        return new ScanResult(
                name,
                category,
                colors,
                pick(json.path("fabric").asText(""), FABRICS, category.equals("Footwear") ? "Leather" : "Cotton"),
                pick(json.path("pattern").asText(""), PATTERNS, "Solid"),
                pick(json.path("fit").asText(""), fits, fits.get(category.equals("Footwear") || category.equals("Accessories") ? 0 : 1)),
                seasons,
                notes);
    }

    void countScan(Long userId) {
        LocalDate today = LocalDate.now();
        if (!today.equals(usageDay.get(userId))) {
            usageDay.put(userId, today);
            usage.put(userId, new int[]{0});
        }
        int[] count = usage.computeIfAbsent(userId, k -> new int[]{0});
        synchronized (count) {
            if (count[0] >= DAILY_SCANS) {
                throw new ApiException(HttpStatus.TOO_MANY_REQUESTS,
                        "You have used today's " + DAILY_SCANS + " scans. Come back tomorrow.");
            }
            count[0]++;
        }
    }

    /** Valoarea din listă care se potrivește (fără să conteze literele mari/mici), altfel valoarea implicită. */
    static String pick(String value, List<String> options, String fallback) {
        String v = value == null ? "" : value.trim();
        for (String o : options) if (o.equalsIgnoreCase(v)) return o;
        for (String o : options) if (!v.isEmpty() && o.toLowerCase().contains(v.toLowerCase())) return o;
        return fallback;
    }

    private static String prompt() {
        return """
                You are a menswear expert cataloguing a wardrobe. Look at the photo and identify the ONE main
                clothing item or accessory (ignore the background, hangers, the person and other items).

                Answer ONLY with a JSON object with exactly these keys:
                {
                  "isGarment": true | false,      // false if there is no clothing item / accessory in the photo
                  "name": string,                 // short, specific, elegant, e.g. "Cream cable-knit turtleneck", "Dark-wash slim jeans"
                  "category": one of %s,
                  "colors": array of 1 to 3 values from %s, main color first, choose the closest ones,
                  "fabric": one of %s,
                  "pattern": one of %s,
                  "fit": for Footwear one of %s; for Accessories one of %s; otherwise one of %s,
                  "seasons": array of values from %s (all four if it works all year),
                  "notes": one short sentence with useful details you can see (e.g. collar, buttons, texture)
                }
                Use the values exactly as written in the lists. Do not add other keys or text.
                """.formatted(CATEGORIES, COLORS, FABRICS, PATTERNS, FOOTWEAR_STYLES, ACCESSORY_TYPES,
                GARMENT_FITS, SEASONS);
    }
}
