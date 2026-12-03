import React from 'react';
import { ConnectionStatus, EyeExpression } from '../types/minicast';

/**
 * 5x5 Nothing-style dot matrix grid for Bluetooth status and loaders.
 * Lit when connected, dim when offline, animated pattern when pairing.
 */
export const DotGrid5x5: React.FC<{
  status: ConnectionStatus;
  size?: number;
}> = ({ status, size = 34 }) => {
  const cells = 25;
  const litIndices = new Set([2, 6, 7, 8, 10, 11, 12, 13, 14, 16, 17, 18, 22]);
  const centerIndex = 12;

  return (
    <div
      aria-hidden="true"
      className="grid grid-cols-5 gap-1 shrink-0"
      style={{ width: size, height: size }}
    >
      {Array.from({ length: cells }).map((_, idx) => {
        const isCenter = idx === centerIndex;
        const isLit = status === 'CONNECTED' && litIndices.has(idx);
        const isPairingHighlight = status === 'PAIRING' && idx % 2 === 0;

        let colorClass = 'bg-[#D0D0D0] dark:bg-[#262626]';
        if (status === 'CONNECTED') {
          colorClass = isCenter
            ? 'bg-[#D71921]'
            : isLit
              ? 'bg-[#0A0A0A] dark:bg-white'
              : 'bg-[#D0D0D0]/60 dark:bg-[#262626]';
        } else if (status === 'PAIRING') {
          colorClass = isCenter
            ? 'bg-[#D71921]'
            : isPairingHighlight
              ? 'bg-[#6E6E6E] dark:bg-[#8C8C8C]'
              : 'bg-[#D0D0D0] dark:bg-[#262626]';
        } else if (isCenter) {
          colorClass = 'bg-[#D71921]/70';
        }

        return (
          <span
            key={idx}
            className={`rounded-full transition-colors duration-200 ${colorClass}`}
          />
        );
      })}
    </div>
  );
};

export const DotGridLoader: React.FC<{ size?: number }> = ({ size = 28 }) => (
  <div
    aria-hidden="true"
    className="grid grid-cols-5 gap-1 shrink-0"
    style={{ width: size, height: size }}
  >
    {Array.from({ length: 25 }).map((_, idx) => (
      <span
        key={idx}
        className={`rounded-full ${
          idx === 12
            ? 'bg-[#D71921]'
            : idx % 2 === 0
              ? 'bg-[#6E6E6E] dark:bg-[#8C8C8C]'
              : 'bg-[#D0D0D0] dark:bg-[#262626]'
        }`}
      />
    ))}
  </div>
);

/**
 * Minimalist monochrome thin line icons for the 8 original EyeExpression presets.
 */
export const ExpressionLineGlyph: React.FC<{ expr: EyeExpression }> = ({ expr }) => {
  return (
    <svg
      width="32"
      height="16"
      viewBox="0 0 32 16"
      fill="none"
      aria-hidden="true"
      className="shrink-0"
    >
      {expr === 'NEUTRAL' && (
        <>
          <circle cx="9" cy="8" r="2.8" stroke="currentColor" strokeWidth="1.5" />
          <circle cx="23" cy="8" r="2.8" stroke="currentColor" strokeWidth="1.5" />
        </>
      )}
      {expr === 'HAPPY' && (
        <>
          <path d="M4 10 Q9 4 14 10" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
          <path d="M18 10 Q23 4 28 10" stroke="currentColor" strokeWidth="1.6" strokeLinecap="round" />
        </>
      )}
      {expr === 'EXCITED' && (
        <>
          <circle cx="9" cy="8" r="4.2" stroke="currentColor" strokeWidth="1.5" />
          <circle cx="9" cy="8" r="1.4" fill="currentColor" />
          <circle cx="23" cy="8" r="4.2" stroke="currentColor" strokeWidth="1.5" />
          <circle cx="23" cy="8" r="1.4" fill="currentColor" />
        </>
      )}
      {expr === 'CURIOUS' && (
        <>
          <circle cx="9" cy="9" r="2.4" stroke="currentColor" strokeWidth="1.4" />
          <circle cx="23" cy="7.5" r="4.2" stroke="currentColor" strokeWidth="1.5" />
          <circle cx="24" cy="7.5" r="1.2" fill="currentColor" />
        </>
      )}
      {expr === 'SLEEPY' && (
        <>
          <path d="M4 8.5 Q9 12 14 8.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          <path d="M18 8.5 Q23 12 28 8.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
        </>
      )}
      {expr === 'SURPRISED' && (
        <>
          <circle cx="9" cy="8" r="4.5" stroke="currentColor" strokeWidth="1.5" />
          <circle cx="9" cy="8" r="1.1" fill="currentColor" />
          <circle cx="23" cy="8" r="4.5" stroke="currentColor" strokeWidth="1.5" />
          <circle cx="23" cy="8" r="1.1" fill="currentColor" />
        </>
      )}
      {expr === 'SAD' && (
        <>
          <line x1="4" y1="6" x2="13" y2="3.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          <line x1="28" y1="6" x2="19" y2="3.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          <circle cx="9" cy="10.5" r="2.2" stroke="currentColor" strokeWidth="1.4" />
          <circle cx="23" cy="10.5" r="2.2" stroke="currentColor" strokeWidth="1.4" />
        </>
      )}
      {expr === 'ANGRY' && (
        <>
          <line x1="4" y1="3.5" x2="13" y2="6.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          <line x1="28" y1="3.5" x2="19" y2="6.5" stroke="currentColor" strokeWidth="1.5" strokeLinecap="round" />
          <circle cx="9" cy="10.5" r="2.2" stroke="currentColor" strokeWidth="1.4" />
          <circle cx="23" cy="10.5" r="2.2" stroke="currentColor" strokeWidth="1.4" />
        </>
      )}
    </svg>
  );
};
