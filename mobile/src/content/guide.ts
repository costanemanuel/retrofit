import type { ImageSourcePropType } from 'react-native';

/**
 * The style guide, copied from the website (RulesView.vue and ColorTheoryView.vue)
 * so the app and the site teach exactly the same things.
 * The "Tips" tab is loaded live from the backend (/api/rules), like on the website.
 */

export type GuideChapter = {
  kicker: string;
  title: string;
  lead: string;
  body: string[];
  practice: string;
  image: ImageSourcePropType;
};

export const RULES: GuideChapter[] = [
  {
    kicker: "Being fit and in shape",
    title: "The Ultimate Canvas",
    lead: "Tailoring is often misunderstood as the art of hiding imperfections, when in fact its highest purpose is to drape over a well-constructed frame.",
    body: ["The golden age of menswear relied on the natural geometry of the wearer. Without a developed back and a defined waist, clothes have no structure to fall on. A disciplined regimen built on progressive overload, with the emphasis on back density and shoulder width, creates the classic V-taper.", "When the shoulders are broad and the waist is lean, knitted polos and pleated high-waisted trousers sit exactly where they were designed to. True sartorial elegance is not just worn; it is earned."],
    practice: "Train the back and shoulders, keep the waist lean. Every garment you own will improve.",
    image: require('../../assets/photos/rule-canvas.jpg'),
  },
  {
    kicker: "The fit and proportions",
    title: "The Fit & Proportions",
    lead: "A $5000 bespoke suit will look cheap if it doesn’t fit properly, while a $200 thrifted jacket can look like luxury if tailored to perfection.",
    body: ["Every sartorial aesthetic begins with proportion: the alignment of the shoulder seam, the drape across the chest, the break of the trousers. No expensive fabric can compensate for a garment that ignores the geometry of your body.", "Understanding your own geometry is the difference between wearing a garment and letting the garment wear you. Precision in tailoring makes every line complement your natural structure."],
    practice: "Check three points first: the shoulder seam, the sleeve length and the trouser break. A good tailor fixes the rest.",
    image: require('../../assets/photos/rule-fit.jpg'),
  },
  {
    kicker: "The rule of 2/3",
    title: "The Rule of Two-Thirds",
    lead: "Where the eye divides the body decides how tall the man looks.",
    body: ["Cut the body in two, visually. High-waisted trousers should claim two thirds of the figure and leave the top, whether a tee, a knit or a shirt, the remaining third. The longer line of the leg stretches the whole silhouette.", "Low-slung trousers do the opposite: they push the waistline down, shorten the legs and stretch the torso. Raise the waist to its natural place and the proportions correct themselves."],
    practice: "Trousers rise to the natural waist; the top ends at the belt. One third above, two thirds below.",
    image: require('../../assets/photos/rule-twothirds.jpg'),
  },
  {
    kicker: "Material and texture",
    title: "Fabric & Texture",
    lead: "Cloth decides how a garment falls, and texture gives an outfit its depth.",
    body: ["A good fabric moves with the body and holds its line. It has weight, drape and a surface that catches the light unevenly and quietly. Wool, flannel, tweed, linen, suede and heavy cotton do this; thin synthetics rarely do.", "In a restrained palette, texture does the work that color would otherwise do. A cable knit beside smooth flannel, suede beside leather: contrast you can feel before you see it."],
    practice: "Judge cloth with your hands first: its weight, its grain, and how it recovers after you crease it.",
    image: require('../../assets/photos/rule-texture.jpg'),
  },
  {
    kicker: "Neutral and earthy tones",
    title: "The Earth Palette",
    lead: "Neutral tones are the quietest form of confidence, and the most versatile.",
    body: ["Cream, camel, navy, olive, charcoal, forest green, burgundy and taupe: shades drawn from earth, stone and old leather. They combine without effort and they never date, which is why every lasting wardrobe is built on them.", "Within these tones, choose by undertone. Warm skin tends to suit camel, olive and cream; cooler skin carries navy, charcoal and burgundy. The right shade looks as if it belongs to you."],
    practice: "Start from one neutral base, navy, olive or camel, before you add anything else.",
    image: require('../../assets/photos/rule-earth.jpg'),
  },
  {
    kicker: "Max 3 colors",
    title: "Three Colors, No More",
    lead: "Restraint is what makes an outfit look composed rather than assembled.",
    body: ["Limit every outfit to three colors. Past three, the eye stops reading a look and starts counting pieces. A short palette keeps the whole figure cohesive and lets the cut and the cloth speak.", "Tonal dressing makes it easy: ivory, cream and stone, or olive, tan and brown, sit together because they share a temperature. The result looks calm, deliberate and expensive."],
    practice: "Choose a main color, a supporting one and an accent. If a fourth appears, take it off.",
    image: require('../../assets/photos/rule-three.jpg'),
  },
  {
    kicker: "Layering",
    title: "The Art of Layering",
    lead: "Layers add dimension: a collar here, a knit there, a jacket to hold it all together.",
    body: ["A cable knit over an Oxford shirt, a jacket over the knit. Each layer shows a little of the one beneath it, a collar edge, a cuff, a different texture. That small reveal gives a depth no single piece can.", "Order matters as much as choice. Go from fine to heavy and from smooth to coarse, and keep every layer slim enough to sit under the next. Layering should add dimension, not bulk."],
    practice: "Let the collar and cuff of the base layer show, and change texture, not only color, between layers.",
    image: require('../../assets/photos/rule-layers.jpg'),
  },
  {
    kicker: "No logos, no graphic tees",
    title: "No Logos, No Prints",
    lead: "Authentic luxury is discreet. Refusing to be a billboard is a sign of refinement.",
    body: ["Logos and graphic prints turn a man into advertising, and they date a look faster than anything else. Quality speaks through cut, cloth and finish, to those who know how to read it.", "A plain linen shirt, pleated trousers and suede loafers say more than any monogram. People remember how an outfit looked on you, not whose name was stitched on it."],
    practice: "Choose plain surfaces and solid colors. If a label can be read from across the room, leave it in the shop.",
    image: require('../../assets/photos/rule-logos.jpg'),
  },
  {
    kicker: "Accessories",
    title: "The Final Touch",
    lead: "Accessories are the last stroke, never the foundation.",
    body: ["A fine watch, a leather belt, good loafers or a silk pocket square complete a look that is already solid. Worn over a weak base, they only draw attention to what is missing.", "Keep them few, simple and well made. Match your leathers, let your metals agree, and let one piece lead while the others support. The best accessory is noticed only on a second look."],
    practice: "Match belt and shoes, choose one metal, and stop at two or three pieces.",
    image: require('../../assets/photos/rule-accessories.jpg'),
  },
];

export const COLOR_THEORY: GuideChapter[] = [
  {
    kicker: "The Basics",
    title: "The Colour Wheel",
    lead: "Mastering your wardrobe begins with understanding the wheel: primary, secondary, and intermediate shades.",
    body: ["The familiar red and blue are your primary anchors. Yellow is also primary but requires caution depending on your skin tone.", "Grey, of various shades, is not technically a colour, but rather a variation between black and white. Because it lacks a true hue, it acts as the perfect neutral canvas. Just about anything pairs flawlessly with grey."],
    practice: "Use grey as your foundational neutral when experimenting with brighter primary colours.",
    image: require('../../assets/photos/color-wheel.jpg'),
  },
  {
    kicker: "Analogous & Complementary",
    title: "Harmonious Combinations",
    lead: "Balance is achieved by knowing exactly when to blend in and when to contrast.",
    body: ["Analogous colours sit next to each other on the wheel (e.g., navy jacket with royal blue trousers, or charcoal with dove grey). They belong to the same family, creating a subtle and highly sophisticated harmony.", "Complementary colours sit opposite each other (e.g., deep burgundy tie with a forest green suit) and make a striking, bold statement. However, never combine shades that are almost identical—always ensure a clear contrast in lightness and darkness."],
    practice: "Stick to analogous shades for everyday elegance. Use complementary colours for bold statements.",
    image: require('../../assets/photos/color-harmony.jpg'),
  },
  {
    kicker: "Matching Your Complexion",
    title: "The Importance of Skin Tone",
    lead: "The level of contrast in your outfit should always mimic the natural contrast between your hair and skin.",
    body: ["High contrast features (dark hair, fair skin) allow for stark pairings like midnight blue and crisp white. Lower contrast features require richer, analogous combinations (mid-grey with pale blue) to keep the face centre-stage.", "If you have cool undertones, deep navy, charcoal, and olive will enhance your complexion. For warm undertones, earthy shades like camel, chocolate brown, and forest green are exceptionally flattering."],
    practice: "Match your outfit’s contrast to your face, and align your wardrobe with your warm or cool undertones.",
    image: require('../../assets/photos/color-skin.jpg'),
  },
];
