import React from 'react';
import {
  BRAILLE_CAPITAL_SIGN,
  BRAILLE_DIGIT_DOTS,
  BRAILLE_LETTER_DOTS,
  BRAILLE_NUMBER_SIGN,
  dotsToUnicode,
} from '../braille';

function BrailleCard({ label, dots, description }) {
  return (
    <div className="braille-card braille-chart-card" aria-label={`${description} ${label}`}>
      <div className="braille-char">{label}</div>
      <div className="braille-symbol" aria-label={`Braille symbol ${dotsToUnicode(dots)}`}>
        {dotsToUnicode(dots)}
      </div>
      <div className="braille-dots" aria-hidden="true">
        {[0, 3, 1, 4, 2, 5].map((index) => (
          <div key={index} className={`dot${dots[index] ? ' filled' : ''}`} />
        ))}
      </div>
    </div>
  );
}

export default function BrailleChart({ onBack }) {
  const letters = Object.entries(BRAILLE_LETTER_DOTS);
  const digits = Object.entries(BRAILLE_DIGIT_DOTS);

  return (
    <div className="main-bg interactive-bg">
      <button
        onClick={onBack}
        style={{ position: 'absolute', left: 32, top: 32, zIndex: 2 }}
      >
        ← Back
      </button>
      <header className="centered-header">
        <h1>Braille Alphabet Chart</h1>
        <p className="subtitle">Explore letters, digits, Braille symbols, and dot positions.</p>
      </header>

      <section className="braille-chart-section" aria-labelledby="braille-letters-heading">
        <h2 id="braille-letters-heading">Letters</h2>
        <p className="braille-chart-note">
          Capital letters use the capital sign {dotsToUnicode(BRAILLE_CAPITAL_SIGN)} before the letter.
        </p>
        <div className="braille-grid braille-chart-grid">
          {letters.map(([letter, dots]) => (
            <BrailleCard key={letter} label={letter.toUpperCase()} dots={dots} description="Letter" />
          ))}
        </div>
      </section>

      <section className="braille-chart-section" aria-labelledby="braille-digits-heading">
        <h2 id="braille-digits-heading">Digits</h2>
        <p className="braille-chart-note">
          Write the number sign {dotsToUnicode(BRAILLE_NUMBER_SIGN)} before a number, then use these patterns.
        </p>
        <div className="braille-grid braille-chart-grid braille-digit-grid">
          {digits.map(([digit, dots]) => (
            <BrailleCard key={digit} label={digit} dots={dots} description="Digit" />
          ))}
        </div>
      </section>
    </div>
  );
}
