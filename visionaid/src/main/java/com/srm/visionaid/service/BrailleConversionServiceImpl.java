package com.srm.visionaid.service;

import com.srm.visionaid.entity.ConversionRecord;
import com.srm.visionaid.repository.ConversionRecordRepository;
import org.springframework.stereotype.Service;

import java.util.*;

@Service
public class BrailleConversionServiceImpl implements BrailleConversionService {

    private final ConversionRecordRepository repo;

    public BrailleConversionServiceImpl(ConversionRecordRepository repo) {
        this.repo = repo;
    }

    // Letter -> 6-dot pattern (arrays of 0/1). Matches the frontend mapping previously used.
    private static final Map<Character, int[]> LETTER_DOTS = new HashMap<>();
    private static final Map<Character, int[]> DIGIT_DOTS = new HashMap<>();
    private static final Map<Character, int[]> PUNCT_DOTS = new HashMap<>();
    private static final int[] SPACE_DOTS = new int[]{0,0,0,0,0,0};
    private static final int[] CAPITAL_SIGN_DOTS = new int[]{0,0,0,0,0,1};
    private static final int[] NUMBER_SIGN_DOTS = new int[]{0,0,1,1,1,1};

    static {
        // letters a-z mapping (copied from frontend brailleMap)
        LETTER_DOTS.put('a', new int[]{1,0,0,0,0,0});
        LETTER_DOTS.put('b', new int[]{1,1,0,0,0,0});
        LETTER_DOTS.put('c', new int[]{1,0,0,1,0,0});
        LETTER_DOTS.put('d', new int[]{1,0,0,1,1,0});
        LETTER_DOTS.put('e', new int[]{1,0,0,0,1,0});
        LETTER_DOTS.put('f', new int[]{1,1,0,1,0,0});
        LETTER_DOTS.put('g', new int[]{1,1,0,1,1,0});
        LETTER_DOTS.put('h', new int[]{1,1,0,0,1,0});
        LETTER_DOTS.put('i', new int[]{0,1,0,1,0,0});
        LETTER_DOTS.put('j', new int[]{0,1,0,1,1,0});
        LETTER_DOTS.put('k', new int[]{1,0,1,0,0,0});
        LETTER_DOTS.put('l', new int[]{1,1,1,0,0,0});
        LETTER_DOTS.put('m', new int[]{1,0,1,1,0,0});
        LETTER_DOTS.put('n', new int[]{1,0,1,1,1,0});
        LETTER_DOTS.put('o', new int[]{1,0,1,0,1,0});
        LETTER_DOTS.put('p', new int[]{1,1,1,1,0,0});
        LETTER_DOTS.put('q', new int[]{1,1,1,1,1,0});
        LETTER_DOTS.put('r', new int[]{1,1,1,0,1,0});
        LETTER_DOTS.put('s', new int[]{0,1,1,1,0,0});
        LETTER_DOTS.put('t', new int[]{0,1,1,1,1,0});
        LETTER_DOTS.put('u', new int[]{1,0,1,0,0,1});
        LETTER_DOTS.put('v', new int[]{1,1,1,0,0,1});
        LETTER_DOTS.put('w', new int[]{0,1,0,1,1,1});
        LETTER_DOTS.put('x', new int[]{1,0,1,1,0,1});
        LETTER_DOTS.put('y', new int[]{1,0,1,1,1,1});
        LETTER_DOTS.put('z', new int[]{1,0,1,0,1,1});

        // digits mapping: copy from frontend brailleDigits for 0-9
        DIGIT_DOTS.put('0', new int[]{0,1,0,1,1,0});
        DIGIT_DOTS.put('1', new int[]{1,0,0,0,0,0});
        DIGIT_DOTS.put('2', new int[]{1,1,0,0,0,0});
        DIGIT_DOTS.put('3', new int[]{1,0,0,1,0,0});
        DIGIT_DOTS.put('4', new int[]{1,0,0,1,1,0});
        DIGIT_DOTS.put('5', new int[]{1,0,0,0,1,0});
        DIGIT_DOTS.put('6', new int[]{1,1,0,1,0,0});
        DIGIT_DOTS.put('7', new int[]{1,1,0,1,1,0});
        DIGIT_DOTS.put('8', new int[]{1,1,0,0,1,0});
        DIGIT_DOTS.put('9', new int[]{0,1,0,1,0,0});

        // Basic punctuation mapped to simple patterns (use space for unknown)
        PUNCT_DOTS.put('.', new int[]{0,1,0,0,1,1});
        PUNCT_DOTS.put(',', new int[]{0,1,0,0,0,0});
        PUNCT_DOTS.put('?', new int[]{0,1,1,0,0,1});
        PUNCT_DOTS.put('!', new int[]{0,1,1,0,1,0});
        PUNCT_DOTS.put('-', new int[]{0,0,1,0,0,1});
        PUNCT_DOTS.put(';', new int[]{0,1,1,0,0,0});
        PUNCT_DOTS.put(':', new int[]{0,1,0,0,1,0});
        PUNCT_DOTS.put('\'', new int[]{0,0,1,0,0,0});
        PUNCT_DOTS.put('"', new int[]{0,1,1,0,0,1});
        PUNCT_DOTS.put('“', new int[]{0,1,1,0,0,1});
        PUNCT_DOTS.put('”', new int[]{0,0,1,0,1,1});
        PUNCT_DOTS.put('‘', new int[]{0,0,1,0,0,0});
        PUNCT_DOTS.put('’', new int[]{0,0,1,0,0,0});
        PUNCT_DOTS.put('(', new int[]{0,1,1,0,1,1});
        PUNCT_DOTS.put(')', new int[]{0,1,1,0,1,1});
    }

    @Override
    public String convertToBraille(String input) {
        if (input == null || input.isBlank()) return "";
        StringBuilder result = new StringBuilder();
        boolean numberMode = false;
        boolean openingDoubleQuote = true;

        for (char c : input.toCharArray()) {
            if (c == '\r') continue;
            if (c == '\n') { result.append('\n'); numberMode = false; continue; }
            if (Character.isWhitespace(c)) { result.append(' '); numberMode = false; continue; }
            if (Character.isDigit(c)) {
                if (!numberMode) result.append(dotsToUnicode(NUMBER_SIGN_DOTS));
                numberMode = true;
                result.append(dotsToUnicode(DIGIT_DOTS.getOrDefault(c, SPACE_DOTS)));
                continue;
            }
            if (Character.isLetter(c)) {
                numberMode = false;
                if (Character.isUpperCase(c)) result.append(dotsToUnicode(CAPITAL_SIGN_DOTS));
                int[] dots = LETTER_DOTS.get(Character.toLowerCase(c));
                result.append(dots == null ? '?' : dotsToUnicode(dots));
            } else if (c == '"') {
                int[] dots = openingDoubleQuote
                        ? new int[]{0,1,1,0,0,1}
                        : new int[]{0,0,1,0,1,1};
                result.append(dotsToUnicode(dots));
                openingDoubleQuote = !openingDoubleQuote;
                numberMode = false;
            } else {
                int[] dots = PUNCT_DOTS.get(c);
                result.append(dots == null ? '?' : dotsToUnicode(dots));
                if (c != ',' && c != '.') numberMode = false;
            }
        }

        String braille = result.toString();
        repo.save(ConversionRecord.of(input, braille));

        return braille;
    }

    @Override
    public List<int[]> convertToDots(String input) {
        if (input == null || input.isBlank()) return Collections.emptyList();

        List<int[]> patterns = new ArrayList<>();
        for (char raw : input.toCharArray()) {
            if (raw == '\r') continue; // skip CR
            if (Character.isWhitespace(raw)) {
                patterns.add(Arrays.copyOf(SPACE_DOTS, SPACE_DOTS.length));
                continue;
            }

            if (Character.isDigit(raw)) {
                patterns.add(DIGIT_DOTS.getOrDefault(raw, Arrays.copyOf(SPACE_DOTS, SPACE_DOTS.length)));
                continue;
            }

            if (Character.isLetter(raw)) {
                char lower = Character.toLowerCase(raw);
                patterns.add(LETTER_DOTS.getOrDefault(lower, Arrays.copyOf(SPACE_DOTS, SPACE_DOTS.length)));
                continue;
            }

            patterns.add(PUNCT_DOTS.getOrDefault(raw, Arrays.copyOf(SPACE_DOTS, SPACE_DOTS.length)));
        }

        // Save a record with braille unicode string as well for historical logs
        StringBuilder unicode = new StringBuilder();
        for (int[] p : patterns) unicode.append(dotsToUnicode(p));
        repo.save(ConversionRecord.of(input, unicode.toString()));

        return patterns;
    }

    private String dotsToUnicode(int[] dots) {
        int codepoint = 0x2800;
        for (int dot = 0; dot < Math.min(dots.length, 6); dot++) {
            if (dots[dot] != 0) codepoint |= 1 << dot;
        }
        return String.valueOf((char) codepoint);
    }
}
