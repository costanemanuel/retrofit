import { Fragment, type ReactNode } from 'react';
import { StyleSheet, Text, View } from 'react-native';

import { colors, fonts } from '../theme';

/**
 * The AI answers in simple Markdown (## titles, - lists, **bold**, *italic*).
 * The website turns it into HTML; on the phone we turn it into Text components.
 */

function inline(text: string, keyPrefix: string): ReactNode[] {
  // Split on **bold**, *italic* and `code`, keeping the markers so we know what each piece is.
  const parts = text.split(/(\*\*[^*]+\*\*|\*[^*\s][^*]*\*|`[^`]+`)/g).filter(Boolean);
  return parts.map((part, i) => {
    const key = `${keyPrefix}-${i}`;
    if (part.startsWith('**') && part.endsWith('**')) return <Text key={key} style={styles.bold}>{part.slice(2, -2)}</Text>;
    if (part.startsWith('`') && part.endsWith('`')) return <Text key={key} style={styles.code}>{part.slice(1, -1)}</Text>;
    if (part.startsWith('*') && part.endsWith('*') && part.length > 2)
      return <Text key={key} style={styles.italic}>{part.slice(1, -1)}</Text>;
    return <Fragment key={key}>{part}</Fragment>;
  });
}

export function Markdown({ text, color = colors.text, streaming }: { text: string; color?: string; streaming?: boolean }) {
  const lines = text.replace(/\r/g, '').split('\n');
  const blocks: ReactNode[] = [];
  let paragraph: string[] = [];

  const flush = (key: string) => {
    if (!paragraph.length) return;
    blocks.push(
      <Text key={key} style={[styles.p, { color }]}>
        {inline(paragraph.join('\n'), key)}
      </Text>,
    );
    paragraph = [];
  };

  lines.forEach((raw, i) => {
    const line = raw.trim();
    const heading = line.match(/^#{1,6}\s+(.*)$/);
    const bullet = line.match(/^[-*•]\s+(.*)$/);
    const numbered = line.match(/^(\d+)[.)]\s+(.*)$/);

    if (!line) return flush(`p${i}`);
    if (heading) {
      flush(`p${i}`);
      blocks.push(
        <Text key={`h${i}`} style={[styles.h, { color: color === colors.text ? colors.ink : color }]}>
          {inline(heading[1], `h${i}`)}
        </Text>,
      );
    } else if (bullet || numbered) {
      flush(`p${i}`);
      const marker = bullet ? '•' : `${numbered![1]}.`;
      const content = bullet ? bullet[1] : numbered![2];
      blocks.push(
        <View key={`l${i}`} style={styles.li}>
          <Text style={[styles.marker, { color }]}>{marker}</Text>
          <Text style={[styles.p, { color, flex: 1 }]}>{inline(content, `l${i}`)}</Text>
        </View>,
      );
    } else {
      paragraph.push(line);
    }
  });
  flush('end');

  if (streaming) blocks.push(<Text key="caret" style={[styles.caret, { color }]}>▍</Text>);

  return <View style={{ gap: 8 }}>{blocks}</View>;
}

const styles = StyleSheet.create({
  p: { fontFamily: fonts.sans, fontSize: 15, lineHeight: 23 },
  h: { fontFamily: fonts.serif, fontSize: 17, lineHeight: 24, marginTop: 4 },
  bold: { fontFamily: fonts.sansSemi },
  italic: { fontStyle: 'italic' },
  code: { fontFamily: fonts.sansMedium, backgroundColor: 'rgba(27,45,30,0.06)' },
  li: { flexDirection: 'row', gap: 8, paddingLeft: 2 },
  marker: { fontFamily: fonts.sansSemi, fontSize: 15, lineHeight: 23, minWidth: 14 },
  caret: { fontSize: 15, opacity: 0.5, marginTop: -6 },
});
