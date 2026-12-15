// Six-dot English Braille patterns use dot-number order: 1, 2, 3, 4, 5, 6.
export const BRAILLE_LETTER_DOTS = {
  a: [1, 0, 0, 0, 0, 0], b: [1, 1, 0, 0, 0, 0],
  c: [1, 0, 0, 1, 0, 0], d: [1, 0, 0, 1, 1, 0],
  e: [1, 0, 0, 0, 1, 0], f: [1, 1, 0, 1, 0, 0],
  g: [1, 1, 0, 1, 1, 0], h: [1, 1, 0, 0, 1, 0],
  i: [0, 1, 0, 1, 0, 0], j: [0, 1, 0, 1, 1, 0],
  k: [1, 0, 1, 0, 0, 0], l: [1, 1, 1, 0, 0, 0],
  m: [1, 0, 1, 1, 0, 0], n: [1, 0, 1, 1, 1, 0],
  o: [1, 0, 1, 0, 1, 0], p: [1, 1, 1, 1, 0, 0],
  q: [1, 1, 1, 1, 1, 0], r: [1, 1, 1, 0, 1, 0],
  s: [0, 1, 1, 1, 0, 0], t: [0, 1, 1, 1, 1, 0],
  u: [1, 0, 1, 0, 0, 1], v: [1, 1, 1, 0, 0, 1],
  w: [0, 1, 0, 1, 1, 1], x: [1, 0, 1, 1, 0, 1],
  y: [1, 0, 1, 1, 1, 1], z: [1, 0, 1, 0, 1, 1],
};

export const BRAILLE_DIGIT_DOTS = {
  0: BRAILLE_LETTER_DOTS.j,
  1: BRAILLE_LETTER_DOTS.a,
  2: BRAILLE_LETTER_DOTS.b,
  3: BRAILLE_LETTER_DOTS.c,
  4: BRAILLE_LETTER_DOTS.d,
  5: BRAILLE_LETTER_DOTS.e,
  6: BRAILLE_LETTER_DOTS.f,
  7: BRAILLE_LETTER_DOTS.g,
  8: BRAILLE_LETTER_DOTS.h,
  9: BRAILLE_LETTER_DOTS.i,
};

export const BRAILLE_NUMBER_SIGN = [0, 0, 1, 1, 1, 1];
export const BRAILLE_CAPITAL_SIGN = [0, 0, 0, 0, 0, 1];

export const BRAILLE_PUNCTUATION_DOTS = {
  ',': [0, 1, 0, 0, 0, 0],
  ';': [0, 1, 1, 0, 0, 0],
  ':': [0, 1, 0, 0, 1, 0],
  '.': [0, 1, 0, 0, 1, 1],
  '?': [0, 1, 1, 0, 0, 1],
  '!': [0, 1, 1, 0, 1, 0],
  "'": [0, 0, 1, 0, 0, 0],
  '-': [0, 0, 1, 0, 0, 1],
  '“': [0, 1, 1, 0, 0, 1],
  '”': [0, 0, 1, 0, 1, 1],
  '‘': [0, 0, 1, 0, 0, 0],
  '’': [0, 0, 1, 0, 0, 0],
  '(': [0, 1, 1, 0, 1, 1],
  ')': [0, 1, 1, 0, 1, 1],
};

export function dotsToUnicode(dots) {
  const value = dots.reduce((mask, filled, index) => (
    filled ? mask | (1 << index) : mask
  ), 0);
  return String.fromCharCode(0x2800 + value);
}

export function textToBrailleCells(input) {
  const cells = [];
  let numberMode = false;
  let openingDoubleQuote = true;

  for (const character of String(input || '')) {
    if (character === '\r') continue;
    if (/\s/.test(character)) {
      cells.push({ character, kind: 'space', dots: null });
      numberMode = false;
      continue;
    }

    if (/^[0-9]$/.test(character)) {
      if (!numberMode) {
        cells.push({ character: 'number sign', kind: 'indicator', dots: BRAILLE_NUMBER_SIGN });
      }
      cells.push({ character, kind: 'digit', dots: BRAILLE_DIGIT_DOTS[character] });
      numberMode = true;
      continue;
    }

    if (/^[a-z]$/i.test(character)) {
      numberMode = false;
      if (character !== character.toLowerCase()) {
        cells.push({ character: 'capital sign', kind: 'indicator', dots: BRAILLE_CAPITAL_SIGN });
      }
      cells.push({
        character,
        kind: 'letter',
        dots: BRAILLE_LETTER_DOTS[character.toLowerCase()],
      });
      continue;
    }

    if (character === '"') {
      const dots = openingDoubleQuote ? [0, 1, 1, 0, 0, 1] : [0, 0, 1, 0, 1, 1];
      cells.push({ character, kind: 'punctuation', dots });
      openingDoubleQuote = !openingDoubleQuote;
      numberMode = false;
      continue;
    }

    if (BRAILLE_PUNCTUATION_DOTS[character]) {
      cells.push({ character, kind: 'punctuation', dots: BRAILLE_PUNCTUATION_DOTS[character] });
      if (character !== ',' && character !== '.') numberMode = false;
    } else {
      numberMode = false;
      cells.push({ character, kind: 'unsupported', dots: null });
    }
  }

  return cells;
}

export function cellsToBrailleText(cells) {
  return cells.map(({ character, kind, dots }) => {
    if (kind === 'space') return character === '\n' ? '\n' : ' ';
    if (!dots) return '\uFFFD';
    return dotsToUnicode(dots);
  }).join('');
}
