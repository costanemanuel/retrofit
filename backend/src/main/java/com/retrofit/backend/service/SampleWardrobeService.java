package com.retrofit.backend.service;

import com.retrofit.backend.entity.WardrobeItem;
import com.retrofit.backend.exception.ApiException;
import com.retrofit.backend.repository.WardrobeItemRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Garderoba demo: cine vrea să încerce aplicația fără să-și fotografieze hainele primește
 * o garderobă clasică de bărbat (~26 de piese, fără poze, cu iconițe și culori).
 * Fiecare piesă are sample = true, deci:
 *  - se vede cu eticheta SAMPLE (nu se amestecă cu hainele tale),
 *  - toate funcțiile merg imediat (Today, Should I buy it?, Recreate, Stylist, Insights),
 *  - „Remove sample pieces” le șterge pe toate odată, fără să atingă piesele tale.
 */
@Service
public class SampleWardrobeService {

    /** nume, categorie, culori (prima = principală), material, model, croială/tip, sezoane, preț (lei) */
    private record Sample(String name, String category, List<String> colors, String fabric, String pattern,
                          String fit, String season, double price) {}

    private static final String ALL = "All-Season";
    private static final List<Sample> SAMPLES = List.of(
            // --- Tops ---
            new Sample("White oxford shirt", "Tops", List.of("Ivory White"), "Cotton", "Solid", "Slim Fit", ALL, 189),
            new Sample("Light blue oxford shirt", "Tops", List.of("Light Blue"), "Cotton", "Solid", "Regular Fit", ALL, 179),
            new Sample("Cream merino crewneck", "Tops", List.of("Cream"), "Merino Wool", "Solid", "Regular Fit", "Autumn, Winter", 259),
            new Sample("Charcoal merino turtleneck", "Tops", List.of("Charcoal"), "Merino Wool", "Solid", "Slim Fit", "Autumn, Winter", 239),
            new Sample("Navy knitted polo", "Tops", List.of("Navy"), "Cotton", "Solid", "Slim Fit", "Spring, Summer, Autumn", 199),
            new Sample("Sand linen shirt", "Tops", List.of("Sand Beige"), "Linen", "Solid", "Relaxed Fit", "Spring, Summer", 199),
            new Sample("White heavyweight T-shirt", "Tops", List.of("Ivory White"), "Cotton", "Solid", "Regular Fit", "Spring, Summer", 89),
            new Sample("Olive cashmere sweater", "Tops", List.of("Olive"), "Cashmere", "Solid", "Regular Fit", "Autumn, Winter", 449),
            // --- Tailoring ---
            new Sample("Navy wool blazer", "Tailoring", List.of("Navy"), "Wool", "Solid", "Slim Fit", ALL, 699),
            new Sample("Brown tweed sport coat", "Tailoring", List.of("Chocolate Brown"), "Tweed", "Herringbone", "Regular Fit", "Autumn, Winter", 799),
            // --- Outerwear ---
            new Sample("Camel wool overcoat", "Outerwear", List.of("Camel"), "Wool", "Solid", "Regular Fit", "Autumn, Winter", 999),
            new Sample("Olive field jacket", "Outerwear", List.of("Olive"), "Cotton", "Solid", "Regular Fit", "Spring, Autumn", 449),
            new Sample("Brown suede jacket", "Outerwear", List.of("Espresso Brown"), "Suede", "Solid", "Regular Fit", "Spring, Autumn", 899),
            // --- Bottoms ---
            new Sample("Charcoal wool trousers", "Bottoms", List.of("Charcoal"), "Wool", "Solid", "Straight Fit", ALL, 349),
            new Sample("Sand chinos", "Bottoms", List.of("Sand Beige"), "Cotton", "Solid", "Tapered Fit", "Spring, Summer, Autumn", 229),
            new Sample("Dark navy jeans", "Bottoms", List.of("Navy"), "Denim", "Solid", "Straight Fit", ALL, 299),
            new Sample("Cream pleated trousers", "Bottoms", List.of("Cream"), "Linen", "Solid", "Wide Leg Fit", "Spring, Summer", 329),
            // --- Footwear ---
            new Sample("Brown suede Chelsea boots", "Footwear", List.of("Chocolate Brown"), "Suede", "Solid", "Chelsea Boots", "Autumn, Winter", 599),
            new Sample("Dark brown penny loafers", "Footwear", List.of("Espresso Brown"), "Leather", "Solid", "Penny Loafers", "Spring, Summer, Autumn", 499),
            new Sample("White leather sneakers", "Footwear", List.of("Ivory White"), "Leather", "Solid", "Minimalist Leather Sneakers", "Spring, Summer, Autumn", 449),
            new Sample("Black oxford shoes", "Footwear", List.of("Black"), "Leather", "Solid", "Oxford / Dress Shoes", ALL, 549),
            // --- Accessories ---
            new Sample("Brown leather belt", "Accessories", List.of("Espresso Brown"), "Leather", "Solid", "Classic Belt", ALL, 149),
            new Sample("Leather strap dress watch", "Accessories", List.of("Espresso Brown", "Cream"), "Leather", "Solid", "Dress Watch (Strap)", ALL, 899),
            new Sample("Burgundy wool scarf", "Accessories", List.of("Burgundy"), "Wool", "Solid", "Scarf / Winter Muffler", "Autumn, Winter", 129),
            new Sample("Tortoiseshell sunglasses", "Accessories", List.of("Espresso Brown"), "Stainless Steel / Metal", "Solid", "Classic Sunglasses", "Spring, Summer", 249),
            // --- Activewear ---
            new Sample("Heather grey hoodie", "Activewear", List.of("Heather Grey"), "French Terry", "Solid", "Relaxed Fit", ALL, 199)
    );

    private final WardrobeItemRepository items;
    private final WardrobeService wardrobe;
    private final UserService users;

    public SampleWardrobeService(WardrobeItemRepository items, WardrobeService wardrobe, UserService users) {
        this.items = items;
        this.wardrobe = wardrobe;
        this.users = users;
    }

    /** Adaugă garderoba demo (o singură dată). Întoarce câte piese demo are acum userul. */
    @Transactional
    public int add(Long userId) {
        List<WardrobeItem> mine = items.findByUserIdOrderByIdDesc(userId);
        long existing = mine.stream().filter(WardrobeItem::getSample).count();
        if (existing > 0) return (int) existing;
        if (mine.size() + SAMPLES.size() > 500) {
            throw ApiException.badRequest("Your archive is too full to add the sample wardrobe.");
        }
        var user = users.getById(userId);
        LocalDateTime now = LocalDateTime.now();
        // în ordine inversă, ca în garderobă (cele mai noi primele) să apară în ordinea din listă
        for (int i = SAMPLES.size() - 1; i >= 0; i--) {
            Sample s = SAMPLES.get(i);
            WardrobeItem item = new WardrobeItem();
            item.setUser(user);
            item.setAddedAt(now);
            item.setCustomName(s.name());
            item.setCategory(s.category());
            item.setColor(colour(s.colors()));
            item.setFabric(s.fabric());
            item.setPattern(s.pattern());
            item.setFit(s.fit());
            item.setSeason(s.season());
            item.setPrice(s.price());
            item.setSample(true);
            items.save(item);
        }
        return SAMPLES.size();
    }

    /** Șterge toate piesele demo (și le scoate din ținutele din jurnal). Piesele tale rămân. */
    @Transactional
    public int remove(Long userId) {
        int n = 0;
        for (WardrobeItem item : items.findByUserIdOrderByIdDesc(userId)) {
            if (item.getSample()) {
                wardrobe.delete(userId, item.getId());
                n++;
            }
        }
        return n;
    }

    /** „Navy (#1F2A44) + Cream (#F2EBDD)”, formatul folosit de formular. */
    private static String colour(List<String> names) {
        return names.stream().map(n -> n + " (" + BuyCheckService.PALETTE.getOrDefault(n, "#BFB3A0") + ")")
                .collect(Collectors.joining(" + "));
    }
}
