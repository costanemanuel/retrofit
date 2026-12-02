/**
 * The STOMP library needs TextEncoder/TextDecoder (UTF-8 <-> bytes).
 * Browsers have them; some React Native engines don't, so we add a tiny version only if missing.
 */
const g = globalThis as any;

if (typeof g.TextEncoder === 'undefined') {
  g.TextEncoder = class {
    encoding = 'utf-8';
    encode(input = '') {
      const bytes: number[] = [];
      for (let i = 0; i < input.length; i++) {
        let code = input.charCodeAt(i);
        if (code >= 0xd800 && code <= 0xdbff && i + 1 < input.length) {
          const next = input.charCodeAt(i + 1);
          if (next >= 0xdc00 && next <= 0xdfff) {
            code = 0x10000 + ((code - 0xd800) << 10) + (next - 0xdc00);
            i++;
          }
        }
        if (code < 0x80) bytes.push(code);
        else if (code < 0x800) bytes.push(0xc0 | (code >> 6), 0x80 | (code & 63));
        else if (code < 0x10000) bytes.push(0xe0 | (code >> 12), 0x80 | ((code >> 6) & 63), 0x80 | (code & 63));
        else
          bytes.push(0xf0 | (code >> 18), 0x80 | ((code >> 12) & 63), 0x80 | ((code >> 6) & 63), 0x80 | (code & 63));
      }
      return new Uint8Array(bytes);
    }
  };
}

if (typeof g.TextDecoder === 'undefined') {
  g.TextDecoder = class {
    encoding = 'utf-8';
    decode(input?: ArrayBuffer | ArrayBufferView) {
      if (!input) return '';
      const bytes =
        input instanceof Uint8Array
          ? input
          : ArrayBuffer.isView(input)
            ? new Uint8Array(input.buffer, input.byteOffset, input.byteLength)
            : new Uint8Array(input);
      let out = '';
      for (let i = 0; i < bytes.length; ) {
        const b = bytes[i++];
        let code: number;
        if (b < 0x80) code = b;
        else if (b < 0xe0) code = ((b & 31) << 6) | (bytes[i++] & 63);
        else if (b < 0xf0) code = ((b & 15) << 12) | ((bytes[i++] & 63) << 6) | (bytes[i++] & 63);
        else code = ((b & 7) << 18) | ((bytes[i++] & 63) << 12) | ((bytes[i++] & 63) << 6) | (bytes[i++] & 63);
        out += String.fromCodePoint(code);
      }
      return out;
    }
  };
}

export {};
