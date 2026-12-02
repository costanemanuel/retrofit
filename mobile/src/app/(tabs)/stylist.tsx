import { Image as ExpoImage } from 'expo-image';
import * as ImagePicker from 'expo-image-picker';
import { LinearGradient } from 'expo-linear-gradient';
import { router, useLocalSearchParams } from 'expo-router';
import { useCallback, useEffect, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  Image,
  Keyboard,
  KeyboardAvoidingView,
  Modal,
  Pressable,
  StyleSheet,
  Text,
  TextInput,
  View,
} from 'react-native';
import { useSafeAreaInsets } from 'react-native-safe-area-context';

import { Icon } from '../../components/Icon';
import { Markdown } from '../../components/Markdown';
import { ErrorText, IconButton } from '../../components/ui';
import { aiApi } from '../../lib/api';
import { useAuth } from '../../lib/auth';
import { connectStylistSocket } from '../../lib/stylistSocket';
import type { AiMessage, AiSession, ChatResponse } from '../../lib/types';
import { colors, fonts, radius, space, tabSpace } from '../../theme';

/**
 * AI Stylist — the phone version of the website's chat.
 *
 * Sending a message: POST /api/ai/chat with the text (and optionally a photo as Base64).
 * The backend adds your wardrobe + outfit journal to the prompt and asks Gemini.
 * While Gemini writes, every new piece of text arrives through the WebSocket and is appended
 * to a temporary "streaming" bubble; when the HTTP response returns we swap in the saved messages.
 */

const SUGGESTIONS = [
  'What should I wear today?',
  'Build me an outfit for a wedding',
  'What is missing from my wardrobe?',
  'Ce piese n-am mai purtat de mult?',
  'Explain the rule of two-thirds',
];

type Attached = { mimeType: string; data: string; uri: string };

const newRequestId = () => `${Date.now()}-${Math.random().toString(16).slice(2)}`;

export default function StylistScreen() {
  const insets = useSafeAreaInsets();
  const { token } = useAuth();
  const params = useLocalSearchParams<{ ask?: string }>();

  const [sessions, setSessions] = useState<AiSession[]>([]);
  const [sessionId, setSessionId] = useState<number | null>(null);
  const [messages, setMessages] = useState<AiMessage[]>([]);
  const [input, setInput] = useState('');
  const [image, setImage] = useState<Attached | null>(null);
  const [sending, setSending] = useState(false);
  const [loadingHistory, setLoadingHistory] = useState(true);
  const [error, setError] = useState<string | null>(null);
  const [remaining, setRemaining] = useState<number | null>(null);
  const [historyOpen, setHistoryOpen] = useState(false);

  const [keyboardOpen, setKeyboardOpen] = useState(false);

  const listRef = useRef<FlatList<AiMessage>>(null);
  const sessionIdRef = useRef<number | null>(null);
  const localRequests = useRef(new Set<string>());

  useEffect(() => {
    sessionIdRef.current = sessionId;
  }, [sessionId]);

  // The floating tab bar hides while typing, so the composer only needs room for it when the keyboard is closed.
  useEffect(() => {
    const show = Keyboard.addListener('keyboardDidShow', () => setKeyboardOpen(true));
    const hide = Keyboard.addListener('keyboardDidHide', () => setKeyboardOpen(false));
    return () => {
      show.remove();
      hide.remove();
    };
  }, []);

  const upsertSession = useCallback((s?: AiSession) => {
    if (!s) return;
    setSessions((list) => (list.some((x) => x.id === s.id) ? list : [s, ...list]));
  }, []);

  const addMessages = useCallback((...list: AiMessage[]) => {
    setMessages((ms) => {
      const next = [...ms];
      for (const m of list) if (m && !next.some((x) => x.id === m.id)) next.push(m);
      return next;
    });
  }, []);

  const openSession = useCallback(async (id: number | null) => {
    setError(null);
    setHistoryOpen(false);
    if (!id) {
      setSessionId(null);
      setMessages([]);
      return;
    }
    setLoadingHistory(true);
    try {
      const history = await aiApi.messages(id);
      setSessionId(id);
      setMessages(history);
    } catch (e: any) {
      setError(e?.message ?? 'Could not open the conversation.');
    } finally {
      setLoadingHistory(false);
    }
  }, []);

  // First load: past conversations + how many messages are left today. Continue the latest one.
  useEffect(() => {
    (async () => {
      try {
        const [list, quota] = await Promise.all([aiApi.sessions(), aiApi.quota()]);
        setSessions(list);
        setRemaining(quota.remainingToday);
        if (list.length && !params.ask) await openSession(list[0].id);
      } catch (e: any) {
        setError(e?.message ?? 'Could not reach the stylist.');
      } finally {
        setLoadingHistory(false);
      }
    })();
    // eslint-disable-next-line react-hooks/exhaustive-deps
  }, []);

  // Coming from a piece ("Ask the stylist…"): start a fresh conversation with the question typed in.
  useEffect(() => {
    if (params.ask) {
      void openSession(null);
      setInput(params.ask);
      router.setParams({ ask: undefined });
    }
  }, [params.ask, openSession]);

  // Live connection for streaming text and sync with other devices.
  useEffect(() => {
    if (!token) return;
    return connectStylistSocket(token, {
      onChunk: ({ clientRequestId, delta }) => {
        setMessages((ms) =>
          ms.map((m) => (m.id === `stream-${clientRequestId}` ? { ...m, content: m.content + delta } : m)),
        );
      },
      onReply: (res: ChatResponse) => {
        if (res.clientRequestId && localRequests.current.has(res.clientRequestId)) return; // sent from this phone
        upsertSession(res.session);
        setRemaining(res.remainingToday);
        if (res.session?.id === sessionIdRef.current) addMessages(res.userMessage, res.reply);
      },
    });
  }, [token, upsertSession, addMessages]);

  async function pickImage(source: 'camera' | 'library') {
    const permission =
      source === 'camera'
        ? await ImagePicker.requestCameraPermissionsAsync()
        : await ImagePicker.requestMediaLibraryPermissionsAsync();
    if (!permission.granted) {
      Alert.alert('Permission needed', `Allow access to the ${source === 'camera' ? 'camera' : 'photos'} in the phone settings.`);
      return;
    }
    const options: ImagePicker.ImagePickerOptions = { mediaTypes: ['images'], quality: 0.5, base64: true, allowsEditing: true };
    const result =
      source === 'camera' ? await ImagePicker.launchCameraAsync(options) : await ImagePicker.launchImageLibraryAsync(options);
    if (result.canceled || !result.assets?.[0]?.base64) return;
    const asset = result.assets[0];
    setImage({ mimeType: asset.mimeType ?? 'image/jpeg', data: asset.base64!, uri: asset.uri });
  }

  function choosePhoto() {
    Alert.alert('Add a photo', 'Show the stylist an outfit or a piece you want to buy.', [
      { text: 'Take a photo', onPress: () => void pickImage('camera') },
      { text: 'Choose from gallery', onPress: () => void pickImage('library') },
      { text: 'Cancel', style: 'cancel' },
    ]);
  }

  async function send(textOverride?: string) {
    const text = (textOverride ?? input).trim();
    if ((!text && !image) || sending) return;
    const photo = image;
    const requestId = newRequestId();
    const tempId = `pending-${requestId}`;
    const streamId = `stream-${requestId}`;
    setError(null);
    localRequests.current.add(requestId);

    setMessages((ms) => [
      ...ms,
      { id: tempId, sender: 'USER', content: text, imageAttached: !!photo, localImage: photo?.uri },
      { id: streamId, sender: 'AI', content: '', streaming: true },
    ]);
    setInput('');
    setImage(null);
    setSending(true);

    try {
      const res = await aiApi.chat({
        message: text,
        sessionId: sessionIdRef.current,
        image: photo ? { mimeType: photo.mimeType, data: photo.data } : null,
        clientRequestId: requestId,
      });
      setMessages((ms) => {
        const kept = ms.filter((m) => m.id !== tempId && m.id !== streamId);
        return [...kept, { ...res.userMessage, localImage: photo?.uri }, res.reply];
      });
      setSessionId(res.session.id);
      sessionIdRef.current = res.session.id;
      upsertSession(res.session);
      setRemaining(res.remainingToday);
    } catch (e: any) {
      setMessages((ms) => ms.filter((m) => m.id !== tempId && m.id !== streamId));
      setInput(text); // give the text and photo back so the user can retry
      setImage(photo);
      setError(e?.message ?? 'The stylist could not answer.');
    } finally {
      setSending(false);
      localRequests.current.delete(requestId);
    }
  }

  function deleteSession(s: AiSession) {
    Alert.alert('Delete conversation?', s.title, [
      { text: 'Cancel', style: 'cancel' },
      {
        text: 'Delete',
        style: 'destructive',
        onPress: async () => {
          try {
            await aiApi.deleteSession(s.id);
            setSessions((list) => list.filter((x) => x.id !== s.id));
            if (s.id === sessionIdRef.current) void openSession(null);
          } catch (e: any) {
            Alert.alert('Could not delete', e?.message ?? 'Try again.');
          }
        },
      },
    ]);
  }

  const canSend = (input.trim().length > 0 || !!image) && !sending;
  const isEmpty = messages.length === 0;

  return (
    <View style={{ flex: 1, backgroundColor: colors.bg }}>
      {/* The website's illustration behind the chat, softened so the text stays readable */}
      <ExpoImage
        source={require('../../../assets/photos/stylist-right.jpg')}
        style={StyleSheet.absoluteFill}
        contentFit="cover"
        contentPosition="top"
      />
      <LinearGradient
        colors={['rgba(244,238,228,0.55)', 'rgba(244,238,228,0.78)', 'rgba(244,238,228,0.93)']}
        locations={[0, 0.45, 1]}
        style={StyleSheet.absoluteFill}
      />

      {/* Header */}
      <View style={[styles.header, { paddingTop: insets.top + 10 }]}>
        <View style={styles.avatar}>
          <Icon name="sparkle" size={20} color={colors.gold} />
        </View>
        <View style={{ flex: 1 }}>
          <Text style={styles.headerTitle}>Stylist</Text>
          <Text style={styles.headerSub} numberOfLines={1}>
            {sending ? 'Writing…' : 'Knows your wardrobe and journal'}
          </Text>
        </View>
        <IconButton name="history" onPress={() => setHistoryOpen(true)} accessibilityLabel="Past conversations" />
        <IconButton name="compose" onPress={() => void openSession(null)} accessibilityLabel="New conversation" />
      </View>

      <KeyboardAvoidingView style={{ flex: 1 }} behavior="padding">
        {loadingHistory && isEmpty ? (
          <View style={styles.center}>
            <ActivityIndicator color={colors.ink} />
          </View>
        ) : isEmpty ? (
          <Welcome onPick={(s) => void send(s)} />
        ) : (
          <FlatList
            ref={listRef}
            data={messages}
            keyExtractor={(m) => String(m.id)}
            renderItem={({ item }) => <Bubble message={item} />}
            contentContainerStyle={{ padding: space.screen, gap: 14 }}
            onContentSizeChange={() => listRef.current?.scrollToEnd({ animated: true })}
            keyboardShouldPersistTaps="handled"
            keyboardDismissMode="interactive"
          />
        )}

        {/* Composer */}
        <View style={[styles.composerWrap, { paddingBottom: keyboardOpen ? 10 : tabSpace(insets.bottom) - 14 }]}>
          <ErrorText>{error}</ErrorText>
          {image && (
            <View style={styles.attached}>
              <Image source={{ uri: image.uri }} style={styles.attachedImg} />
              <Text style={styles.attachedText}>Photo attached</Text>
              <Pressable onPress={() => setImage(null)} hitSlop={8}>
                <Icon name="close" size={18} color={colors.muted} />
              </Pressable>
            </View>
          )}
          <View style={styles.composer}>
            <Pressable onPress={choosePhoto} hitSlop={6} style={styles.composerIcon} accessibilityLabel="Add a photo">
              <Icon name="camera" size={22} color={colors.ink} />
            </Pressable>
            <TextInput
              value={input}
              onChangeText={setInput}
              placeholder="Ask about any outfit…"
              placeholderTextColor="rgba(74,64,51,0.4)"
              multiline
              maxLength={4000}
              style={styles.input}
            />
            <Pressable
              onPress={() => void send()}
              disabled={!canSend}
              style={[styles.sendBtn, !canSend && { opacity: 0.35 }]}
              accessibilityLabel="Send"
            >
              {sending ? <ActivityIndicator size="small" color={colors.onInk} /> : <Icon name="send" size={20} color={colors.onInk} />}
            </Pressable>
          </View>
        </View>
      </KeyboardAvoidingView>

      {/* Past conversations */}
      <Modal visible={historyOpen} animationType="slide" transparent onRequestClose={() => setHistoryOpen(false)}>
        <Pressable style={styles.backdrop} onPress={() => setHistoryOpen(false)} />
        <View style={[styles.sheet, { paddingBottom: insets.bottom + 16 }]}>
          <View style={styles.sheetHandle} />
          <Text style={styles.sheetTitle}>Conversations</Text>
          <FlatList
            data={sessions}
            keyExtractor={(s) => String(s.id)}
            style={{ maxHeight: 420 }}
            ListEmptyComponent={<Text style={styles.headerSub}>No conversations yet.</Text>}
            renderItem={({ item }) => (
              <Pressable
                onPress={() => void openSession(item.id)}
                onLongPress={() => deleteSession(item)}
                style={({ pressed }) => [
                  styles.sessionRow,
                  item.id === sessionId && { backgroundColor: colors.surfaceAlt },
                  pressed && { opacity: 0.7 },
                ]}
              >
                <View style={{ flex: 1 }}>
                  <Text style={styles.sessionTitle} numberOfLines={1}>
                    {item.title || 'Conversation'}
                  </Text>
                  {item.startedAt && (
                    <Text style={styles.sessionDate}>
                      {new Date(item.startedAt).toLocaleDateString(undefined, { day: 'numeric', month: 'short' })}
                    </Text>
                  )}
                </View>
                <Pressable onPress={() => deleteSession(item)} hitSlop={10}>
                  <Icon name="trash" size={18} color={colors.muted} />
                </Pressable>
              </Pressable>
            )}
          />
        </View>
      </Modal>
    </View>
  );
}

function Welcome({ onPick }: { onPick: (s: string) => void }) {
  return (
    <View style={styles.welcome}>
      <View style={styles.welcomeBadge}>
        <Icon name="sparkle" size={30} color={colors.gold} />
      </View>
      <Text style={styles.welcomeTitle}>Your private fitting room</Text>
      <Text style={styles.welcomeText}>
        I know your wardrobe and your outfit journal. Ask for an outfit, send a photo of a look or of a piece you want to buy,
        or ask anything about style. Poți să-mi scrii și în română.
      </Text>
      <View style={{ gap: 8, alignSelf: 'stretch', marginTop: 8 }}>
        {SUGGESTIONS.map((s) => (
          <Pressable key={s} onPress={() => onPick(s)} style={({ pressed }) => [styles.suggestion, pressed && { opacity: 0.7 }]}>
            <Text style={styles.suggestionText}>{s}</Text>
            <Icon name="send" size={16} color={colors.muted} style={{ transform: [{ rotate: '90deg' }] }} />
          </Pressable>
        ))}
      </View>
    </View>
  );
}

function Bubble({ message }: { message: AiMessage }) {
  const mine = message.sender === 'USER';
  const waiting = message.streaming && !message.content;

  return (
    <View style={[styles.row, mine ? styles.rowMine : styles.rowAi]}>
      <View style={[styles.bubble, mine ? styles.bubbleMine : styles.bubbleAi]}>
        {message.localImage ? (
          <Image source={{ uri: message.localImage }} style={styles.bubbleImg} />
        ) : message.imageAttached ? (
          <View style={styles.photoChip}>
            <Icon name="image" size={14} color={mine ? colors.onInk : colors.muted} />
            <Text style={[styles.photoChipText, mine && { color: colors.onInk }]}>Photo attached</Text>
          </View>
        ) : null}
        {waiting ? (
          <View style={{ flexDirection: 'row', alignItems: 'center', gap: 8 }}>
            <ActivityIndicator size="small" color={colors.muted} />
            <Text style={styles.waitingText}>Looking through your wardrobe…</Text>
          </View>
        ) : message.content ? (
          mine ? (
            <Text style={styles.mineText}>{message.content}</Text>
          ) : (
            <Markdown text={message.content} streaming={message.streaming} />
          )
        ) : null}
      </View>
    </View>
  );
}

const styles = StyleSheet.create({
  center: { flex: 1, alignItems: 'center', justifyContent: 'center' },
  header: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    paddingHorizontal: space.screen,
    paddingBottom: 12,
    borderBottomWidth: 1,
    borderBottomColor: 'rgba(255,255,255,0.6)',
    backgroundColor: 'rgba(244,238,228,0.82)',
  },
  avatar: {
    width: 42,
    height: 42,
    borderRadius: 21,
    backgroundColor: colors.ink,
    alignItems: 'center',
    justifyContent: 'center',
  },
  headerTitle: { fontFamily: fonts.serifItalic, fontSize: 24, lineHeight: 30, color: colors.ink },
  headerSub: { fontFamily: fonts.sans, fontSize: 12.5, color: colors.muted },

  welcome: { flex: 1, alignItems: 'center', justifyContent: 'center', paddingHorizontal: 28, gap: 10 },
  welcomeBadge: {
    width: 64,
    height: 64,
    borderRadius: 32,
    backgroundColor: colors.ink,
    alignItems: 'center',
    justifyContent: 'center',
    marginBottom: 6,
  },
  welcomeTitle: { fontFamily: fonts.serifItalic, fontSize: 26, color: colors.ink, textAlign: 'center' },
  welcomeText: { fontFamily: fonts.sans, fontSize: 14, lineHeight: 21, color: colors.muted, textAlign: 'center' },
  suggestion: {
    flexDirection: 'row',
    alignItems: 'center',
    justifyContent: 'space-between',
    paddingHorizontal: 16,
    paddingVertical: 13,
    borderRadius: radius.md,
    backgroundColor: 'rgba(251,248,243,0.88)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.8)',
  },
  suggestionText: { fontFamily: fonts.sansMedium, fontSize: 14, color: colors.ink, flex: 1 },

  row: { flexDirection: 'row' },
  rowMine: { justifyContent: 'flex-end' },
  rowAi: { justifyContent: 'flex-start' },
  bubble: { maxWidth: '86%', borderRadius: 20, paddingHorizontal: 15, paddingVertical: 11, gap: 8 },
  bubbleMine: { backgroundColor: colors.ink, borderBottomRightRadius: 6 },
  bubbleAi: {
    backgroundColor: 'rgba(251,248,243,0.92)',
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.8)',
    borderBottomLeftRadius: 6,
    shadowColor: '#3A2E1C',
    shadowOpacity: 0.08,
    shadowRadius: 10,
    shadowOffset: { width: 0, height: 4 },
  },
  mineText: { fontFamily: fonts.sans, fontSize: 15, lineHeight: 22, color: colors.onInk },
  bubbleImg: { width: 200, height: 200, borderRadius: 14 },
  photoChip: { flexDirection: 'row', alignItems: 'center', gap: 6 },
  photoChipText: { fontFamily: fonts.sansMedium, fontSize: 12.5, color: colors.muted },
  waitingText: { fontFamily: fonts.sans, fontSize: 14, color: colors.muted },

  composerWrap: {
    paddingHorizontal: 12,
    paddingTop: 8,
    paddingBottom: 10,
    gap: 8,
  },
  attached: {
    flexDirection: 'row',
    alignItems: 'center',
    gap: 10,
    padding: 8,
    borderRadius: radius.md,
    backgroundColor: colors.surface,
    borderWidth: 1,
    borderColor: colors.line,
  },
  attachedImg: { width: 44, height: 44, borderRadius: 10 },
  attachedText: { flex: 1, fontFamily: fonts.sansMedium, fontSize: 13, color: colors.ink },
  composer: {
    flexDirection: 'row',
    alignItems: 'flex-end',
    gap: 6,
    backgroundColor: 'rgba(251,248,243,0.94)',
    borderRadius: 26,
    borderWidth: 1,
    borderColor: 'rgba(255,255,255,0.85)',
    padding: 5,
    shadowColor: '#3A2E1C',
    shadowOpacity: 0.12,
    shadowRadius: 14,
    shadowOffset: { width: 0, height: 6 },
  },
  composerIcon: { width: 42, height: 42, alignItems: 'center', justifyContent: 'center' },
  input: {
    flex: 1,
    maxHeight: 120,
    minHeight: 42,
    fontFamily: fonts.sans,
    fontSize: 15,
    color: colors.text,
    paddingTop: 11,
    paddingBottom: 11,
  },
  sendBtn: {
    width: 42,
    height: 42,
    borderRadius: 21,
    backgroundColor: colors.ink,
    alignItems: 'center',
    justifyContent: 'center',
  },

  backdrop: { flex: 1, backgroundColor: 'rgba(20,16,10,0.35)' },
  sheet: {
    backgroundColor: colors.bg,
    borderTopLeftRadius: 26,
    borderTopRightRadius: 26,
    paddingHorizontal: space.screen,
    paddingTop: 10,
    gap: 12,
  },
  sheetHandle: { alignSelf: 'center', width: 40, height: 4, borderRadius: 2, backgroundColor: colors.lineStrong },
  sheetTitle: { fontFamily: fonts.serifItalic, fontSize: 22, color: colors.ink },
  sessionRow: { flexDirection: 'row', alignItems: 'center', gap: 12, paddingVertical: 12, paddingHorizontal: 12, borderRadius: 12 },
  sessionTitle: { fontFamily: fonts.sansMedium, fontSize: 15, color: colors.ink },
  sessionDate: { fontFamily: fonts.sans, fontSize: 12, color: colors.muted, marginTop: 2 },
});
