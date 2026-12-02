import { Image } from 'expo-image';
import { useLocalSearchParams } from 'expo-router';
import { useEffect, useRef, useState } from 'react';
import { ActivityIndicator, Image as RNImage, LayoutAnimation, Pressable, ScrollView, StyleSheet, Text, View } from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { GlassCard, Kicker, Segmented } from '../../components/glossy';
import { Icon } from '../../components/Icon';
import { StatusBarShield } from '../../components/ui';
import { COLOR_THEORY, RULES, type GuideChapter } from '../../content/guide';
import { api } from '../../lib/api';
import { colors, fonts, space, tabSpace } from '../../theme';

/**
 * Style Guide — the website's Rules of Fashion, Color Theory and Tips, in one tab.
 * Rules and Colors are bundled with the app; Tips come live from the backend (GET /api/rules),
 * so when the admin edits them on the website, the app shows the new text too.
 */

type Section = 'rules' | 'colors' | 'tips';
type StyleTip = { id: number; ruleNumber: string; title: string; shortText: string; detailedText: string };

const NUMERALS = ['I', 'II', 'III', 'IV', 'V', 'VI', 'VII', 'VIII', 'IX', 'X'];

export default function GuideScreen() {
  const insets = useSafeAreaInsets();
  const params = useLocalSearchParams<{ section?: Section }>();
  const [section, setSection] = useState<Section>(params.section ?? 'rules');
  const scrollRef = useRef<ScrollView>(null);

  // Coming from a Home card ("The Palette" → Colors): switch to that section.
  useEffect(() => {
    if (params.section) {
      setSection(params.section);
      scrollRef.current?.scrollTo({ y: 0, animated: false });
    }
  }, [params.section]);

  return (
    <View style={{ flex: 1 }}>
      <StatusBarShield />
      <ScrollView
        ref={scrollRef}
        contentContainerStyle={{ paddingTop: insets.top + 14, paddingHorizontal: space.screen, paddingBottom: tabSpace(insets.bottom), gap: 18 }}
        showsVerticalScrollIndicator={false}
      >
        <View style={{ gap: 6 }}>
          <Kicker>The gentleman's handbook</Kicker>
          <Text style={styles.pageTitle}>Style Guide</Text>
        </View>

        <Segmented
          value={section}
          onChange={(v) => {
            setSection(v);
            scrollRef.current?.scrollTo({ y: 0, animated: true });
          }}
          options={[
            { value: 'rules', label: 'Rules' },
            { value: 'colors', label: 'Colors' },
            { value: 'tips', label: 'Tips' },
          ]}
        />

        {section === 'rules' && <Chapters intro="Nine principles every well-dressed man learns first." chapters={RULES} />}
        {section === 'colors' && <Chapters intro="How to combine colours with confidence — and why it works." chapters={COLOR_THEORY} />}
        {section === 'tips' && <Tips />}
      </ScrollView>
    </View>
  );
}

function Chapters({ intro, chapters }: { intro: string; chapters: GuideChapter[] }) {
  return (
    <View style={{ gap: 18 }}>
      <Text style={styles.intro}>{intro}</Text>
      {chapters.map((c, i) => (
        <ChapterCard key={c.title} chapter={c} numeral={NUMERALS[i]} />
      ))}
    </View>
  );
}

/** Width ÷ height of a bundled picture, so it is shown whole (infographics must not be cropped). */
function ratioOf(source: GuideChapter['image']) {
  const info = RNImage.resolveAssetSource(source as number);
  return info?.width && info?.height ? info.width / info.height : 4 / 5;
}

function ChapterCard({ chapter, numeral }: { chapter: GuideChapter; numeral: string }) {
  const [open, setOpen] = useState(false);
  return (
    <GlassCard style={{ padding: 0, overflow: 'hidden' }}>
      <View style={[styles.chapterImage, { aspectRatio: ratioOf(chapter.image) }]}>
        <Image source={chapter.image} style={StyleSheet.absoluteFill} contentFit="cover" transition={250} />
        <View style={styles.numeralBadge}>
          <Text style={styles.numeral}>{numeral}</Text>
        </View>
      </View>
      <View style={{ padding: 18, gap: 8 }}>
        <Kicker>{chapter.kicker}</Kicker>
        <Text style={styles.chapterTitle}>{chapter.title}</Text>
        <Text style={styles.chapterLead}>{chapter.lead}</Text>

        {open && (
          <View style={{ gap: 10, marginTop: 4 }}>
            {chapter.body.map((p) => (
              <Text key={p.slice(0, 24)} style={styles.paragraph}>
                {p}
              </Text>
            ))}
            <View style={styles.practice}>
              <Text style={styles.practiceLabel}>IN PRACTICE</Text>
              <Text style={styles.practiceText}>{chapter.practice}</Text>
            </View>
          </View>
        )}

        <Pressable
          onPress={() => {
            LayoutAnimation.configureNext(LayoutAnimation.Presets.easeInEaseOut);
            setOpen((o) => !o);
          }}
          style={styles.readMore}
          hitSlop={6}
        >
          <Text style={styles.readMoreText}>{open ? 'Show less' : 'Read the chapter'}</Text>
          <Icon name="chevron-right" size={16} color={colors.ink} style={{ transform: [{ rotate: open ? '-90deg' : '90deg' }] }} />
        </Pressable>
      </View>
    </GlassCard>
  );
}

function Tips() {
  const [tips, setTips] = useState<StyleTip[] | null>(null);
  const [error, setError] = useState<string | null>(null);
  const [openId, setOpenId] = useState<number | null>(null);

  useEffect(() => {
    api<StyleTip[]>('/api/rules', { auth: false })
      .then((list) => setTips([...list].sort((a, b) => a.ruleNumber.localeCompare(b.ruleNumber))))
      .catch((e) => setError(e?.message ?? 'Could not load the tips.'));
  }, []);

  return (
    <View style={{ gap: 14 }}>
      <View style={styles.tipsHero}>
        <Image source={require('../../../assets/photos/tips-overcoat.jpg')} style={StyleSheet.absoluteFill} contentFit="cover" contentPosition="top" />
        <View style={styles.tipsHeroOverlay}>
          <Text style={styles.tipsHeroTitle}>Master them first.</Text>
          <Text style={styles.tipsHeroText}>Seven notes to study until they become instinct.</Text>
        </View>
      </View>

      {!tips && !error && <ActivityIndicator color={colors.ink} style={{ marginTop: 20 }} />}
      {error && <Text style={styles.error}>{error}</Text>}

      {tips?.map((t) => {
        const open = openId === t.id;
        return (
          <Pressable
            key={t.id}
            onPress={() => {
              LayoutAnimation.configureNext(LayoutAnimation.Presets.easeInEaseOut);
              setOpenId(open ? null : t.id);
            }}
          >
            <GlassCard style={{ flexDirection: 'row', gap: 14 }}>
              <Text style={styles.tipNumber}>{t.ruleNumber}</Text>
              <View style={{ flex: 1, gap: 6 }}>
                <Text style={styles.tipTitle}>{t.title}</Text>
                <Text style={styles.tipShort}>{t.shortText}</Text>
                {open && <Text style={[styles.paragraph, { marginTop: 4 }]}>{t.detailedText}</Text>}
              </View>
              <Icon name="chevron-right" size={16} color={colors.muted} style={{ transform: [{ rotate: open ? '-90deg' : '90deg' }], marginTop: 4 }} />
            </GlassCard>
          </Pressable>
        );
      })}
    </View>
  );
}

const styles = StyleSheet.create({
  pageTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 38, lineHeight: 46, color: colors.ink },
  intro: { fontFamily: fonts.sans, fontSize: 15, lineHeight: 23, color: colors.text },
  chapterImage: { width: '100%', backgroundColor: colors.surfaceAlt },
  numeralBadge: {
    position: 'absolute',
    left: 14,
    top: 14,
    minWidth: 44,
    height: 44,
    paddingHorizontal: 8,
    borderRadius: 22,
    backgroundColor: 'rgba(27,45,30,0.9)',
    borderWidth: 1,
    borderColor: 'rgba(229,201,155,0.5)',
    alignItems: 'center',
    justifyContent: 'center',
  },
  numeral: { fontFamily: fonts.serifItalic, fontSize: 18, color: colors.goldLight },
  chapterTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 26, lineHeight: 32, color: colors.ink },
  chapterLead: { fontFamily: fonts.sansMedium, fontSize: 15, lineHeight: 23, color: colors.text },
  paragraph: { fontFamily: fonts.sans, fontSize: 14.5, lineHeight: 23, color: colors.text },
  practice: {
    marginTop: 4,
    padding: 14,
    borderRadius: 14,
    backgroundColor: 'rgba(27,45,30,0.06)',
    borderLeftWidth: 3,
    borderLeftColor: colors.goldLight,
    gap: 4,
  },
  practiceLabel: { fontFamily: fonts.sansSemi, fontSize: 10, letterSpacing: 2.2, color: '#7A6048' },
  practiceText: { fontFamily: fonts.serifItalic, fontSize: 16, lineHeight: 23, color: colors.ink },
  readMore: { flexDirection: 'row', alignItems: 'center', gap: 6, alignSelf: 'flex-start', marginTop: 6, paddingVertical: 6 },
  readMoreText: { fontFamily: fonts.sansSemi, fontSize: 12.5, letterSpacing: 1.4, color: colors.ink, textTransform: 'uppercase' },
  tipsHero: { height: 260, borderRadius: 24, overflow: 'hidden', justifyContent: 'flex-end', backgroundColor: colors.surfaceAlt },
  tipsHeroOverlay: { padding: 18, backgroundColor: 'rgba(19,33,24,0.55)', gap: 4 },
  tipsHeroTitle: { fontFamily: fonts.serifBoldItalic, fontSize: 28, color: '#FFF8EC' },
  tipsHeroText: { fontFamily: fonts.sans, fontSize: 14, color: 'rgba(244,238,228,0.85)' },
  tipNumber: { fontFamily: fonts.serifItalic, fontSize: 30, color: '#A9823F', width: 42 },
  tipTitle: { fontFamily: fonts.serif, fontSize: 18, lineHeight: 24, color: colors.ink },
  tipShort: { fontFamily: fonts.sans, fontSize: 14, lineHeight: 21, color: colors.text },
  error: { fontFamily: fonts.sansMedium, fontSize: 13, color: colors.danger },
});
