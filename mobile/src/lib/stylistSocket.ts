import './textCodec';

import { Client } from '@stomp/stompjs';

import { API_BASE } from '../config';
import type { ChatResponse } from './types';

/**
 * The live connection to the backend (WebSocket + STOMP), the same one the website uses.
 *
 * Why: the AI answer is generated piece by piece. While the HTTP request is still waiting,
 * the server pushes every new piece of text on "/user/queue/stylist-stream", so the phone can show
 * the answer being written in real time. "/user/queue/stylist" brings complete answers sent
 * from another device (e.g. you wrote on the laptop) so both stay in sync.
 *
 * The website connects through SockJS; a phone can speak raw WebSocket, which Spring offers
 * on the same endpoint at "/ws-retrofit/websocket". The login token goes in the CONNECT frame.
 */
export type StreamChunk = { clientRequestId: string; delta: string };

export function connectStylistSocket(
  token: string,
  handlers: { onChunk: (c: StreamChunk) => void; onReply: (r: ChatResponse) => void },
) {
  const brokerURL = API_BASE.replace(/^http/, 'ws') + '/ws-retrofit/websocket';

  const client = new Client({
    brokerURL,
    connectHeaders: { Authorization: `Bearer ${token}` },
    reconnectDelay: 5000,
    heartbeatIncoming: 0,
    heartbeatOutgoing: 0,
    // Two known React Native quirks: send frames as binary, and fix frames that arrive without their final NULL byte.
    forceBinaryWSFrames: true,
    appendMissingNULLonIncoming: true,
    onConnect: () => {
      client.subscribe('/user/queue/stylist-stream', (frame) => handlers.onChunk(JSON.parse(frame.body)));
      client.subscribe('/user/queue/stylist', (frame) => handlers.onReply(JSON.parse(frame.body)));
    },
    onStompError: (frame) => console.warn('Stylist socket error:', frame.headers?.message),
  });

  client.activate();
  return () => {
    void client.deactivate();
  };
}
