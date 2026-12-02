package com.retrofit.backend.config;

import com.retrofit.backend.entity.Category;
import com.retrofit.backend.entity.Role;
import com.retrofit.backend.entity.StyleRule;
import com.retrofit.backend.entity.User;
import com.retrofit.backend.repository.CategoryRepository;
import com.retrofit.backend.repository.RoleRepository;
import com.retrofit.backend.repository.StyleRuleRepository;
import com.retrofit.backend.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Map;


@Configuration
public class DataSeeder {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

       /** Aceleași categorii ca în pagina My Wardrobe: { nume, descriere }, în ordinea de afișare. */
    private static final List<String[]> CATEGORIES = List.of(
            new String[]{"Tops", "Shirts, polos, knitwear and t-shirts."},
            new String[]{"Tailoring", "Blazers, suit jackets and waistcoats."},
            new String[]{"Outerwear", "Overcoats, trench coats, jackets."},
            new String[]{"Bottoms", "Trousers, chinos, jeans and shorts."},
            new String[]{"Activewear", "Gym, training and lounge pieces."},
            new String[]{"Footwear", "Loafers, boots, derbies and sneakers."},
            new String[]{"Accessories", "Belts, watches, scarves, ties and bags."},
            new String[]{"One-pieces", "Suits worn as a set, overalls and dresses."}
        );

    @Bean
    CommandLineRunner seedDatabase(RoleRepository roles, CategoryRepository categories,
                                   StyleRuleRepository rules, UserRepository users, PasswordEncoder encoder) {
        return args -> {
            seedRoles(roles);
            seedCategories(categories);
            seedRules(rules);
            migrateLegacyUsers(users, roles, encoder);
        };
    }

        private void seedRoles(RoleRepository roles) {
        Map<String, String> descriptions = Map.of(
                Role.USER, "Manages their own wardrobe, outfit journal and AI stylist conversations.",
                Role.ADMIN, "Can also edit the style rules, the garment catalog and the categories.");
        descriptions.forEach((name, description) -> {
            Role role = roles.findByName(name).orElseGet(() -> new Role(name));
            if (role.getDescription() == null) {
                role.setDescription(description);
                roles.save(role);
            }
        });
    }

    /** Creează categoriile lipsă și completează descrierea/ordinea la cele existente. */
    private void seedCategories(CategoryRepository categories) {
        List<Category> existing = categories.findAll();
        for (int i = 0; i < CATEGORIES.size(); i++) {
            String[] entry = CATEGORIES.get(i);
            Category c = existing.stream()
                    .filter(cat -> entry[0].equalsIgnoreCase(cat.getName()))
                    .findFirst()
                    .orElseGet(Category::new);
            if (c.getId() != null && c.getDescription() != null && c.getSortOrder() != null) continue;
            c.setName(entry[0]);
            c.setDescription(entry[1]);
            c.setSortOrder(i + 1);
            categories.save(c);
        }
    }

    /**
     * Conturile create înainte de login aveau parola în clar (ex. "secret") și uneori niciun rol.
     * Le criptăm parola ca să se poată loga în continuare cu aceeași parolă.
     */
    private void migrateLegacyUsers(UserRepository users, RoleRepository roles, PasswordEncoder encoder) {
        Role userRole = roles.findByName(Role.USER).orElseThrow();
        for (User u : users.findAll()) {
            boolean changed = false;
            String pw = u.getPassword();
            if (pw == null || pw.isBlank()) {
                continue;
            }
            if (!pw.startsWith("$2")) { // nu e încă hash BCrypt
                u.setPassword(encoder.encode(pw));
                changed = true;
            }
            if (u.getRole() == null) { u.setRole(userRole); changed = true; }
            if (u.getCreatedAt() == null) { u.setCreatedAt(LocalDateTime.now()); changed = true; }
            if (changed) {
                users.save(u);
                log.info("Migrated legacy account {} to encrypted password", u.getEmail());
            }
        }
    }

    private void seedRules(StyleRuleRepository repository) {
        if (repository.count() > 0) return;

        StyleRule r1 = new StyleRule();
        r1.setRuleNumber("01"); r1.setTitle("Dressing well is a skill.");
        r1.setShortText("It requires study, continuous practice, and a true understanding of the fundamental rules.");
        r1.setDetailedText("Dressing well is akin to learning a language. You must master the grammar—fit, proportion, and color harmony—before attempting poetry. A man who understands these foundational rules can build a wardrobe that works effortlessly for any occasion, removing the daily stress of deciding what to wear.");

        StyleRule r2 = new StyleRule();
        r2.setRuleNumber("02"); r2.setTitle("Timeless pieces first.");
        r2.setShortText("Build a foundational, timeless wardrobe before investing in seasonal or eccentric pieces.");
        r2.setDetailedText("Apply the \"cost-per-wear\" principle. A high-quality navy blazer or a perfectly fitted pair of worsted wool trousers might cost more upfront, but they will outlast fleeting trends. Quality fabrics age beautifully, while cheap materials degrade. Invest heavily in the pieces you will wear every week.");

        StyleRule r3 = new StyleRule();
        r3.setRuleNumber("03"); r3.setTitle("Matching the weather.");
        r3.setShortText("An impeccable outfit becomes ridiculous if you ignore the temperature or the environment.");
        r3.setDetailedText("Fabric dictates function. Linen, seersucker, and fresco wool breathe and keep you cool in July. Heavy flannel, tweed, and corduroy provide structure and warmth in December. Wearing a winter suit in summer, regardless of how well it fits, shows a lack of situational awareness and ruins your elegance.");

        StyleRule r4 = new StyleRule();
        r4.setRuleNumber("04"); r4.setTitle("Copying to develop style.");
        r4.setShortText("Start by replicating successful looks; your personal signature will emerge organically over time.");
        r4.setDetailedText("Find a style icon—be it Cary Grant, Gianni Agnelli, or a modern classicist—and study their proportions. Replicating classic looks provides a safe, proven framework. As you gain confidence and understand your own body, your personal signature will emerge naturally through small, deliberate details.");

        StyleRule r5 = new StyleRule();
        r5.setRuleNumber("05"); r5.setTitle("Visual correction.");
        r5.setShortText("Use clothing as a tool to enhance your natural proportions, like high-waisted pants for added height.");
        r5.setDetailedText("Tailoring is the art of optical illusion. High-rise trousers visually elongate the legs, while slightly wider lapels can broaden the shoulders and emphasize a masculine V-taper. Use clothing strategically to balance your natural geometry and frame your face, rather than trying to hide behind oversized garments.");

        StyleRule r6 = new StyleRule();
        r6.setRuleNumber("06"); r6.setTitle("Strategic contrast.");
        r6.setShortText("Contrast should provide overall structure to the outfit, not distract through a small, isolated point.");
        r6.setDetailedText("Contrast directs the eye. A dark jacket worn over a light shirt draws the viewer's attention straight up to your face—the most important part of any human interaction. Avoid stark, loud contrasts in small accessories (like bright neon socks or a loud belt), which scatter attention downwards.");

        StyleRule r7 = new StyleRule();
        r7.setRuleNumber("07"); r7.setTitle("Do not fear the new.");
        r7.setShortText("Taking sartorial risks and experimenting becomes necessary, but only after absolute mastery of the basics.");
        r7.setDetailedText("The Italians call it \"Sprezzatura\"—a studied, elegant carelessness. Leaving a cuff button undone, wearing a slightly asymmetric tie knot, or mixing formal and casual textures adds immense character. However, this nonchalance only works if your foundation (the fit and quality) is absolutely flawless.");

        repository.saveAll(Arrays.asList(r1, r2, r3, r4, r5, r6, r7));
        log.info("Seeded the 7 style rules");
    }
}
