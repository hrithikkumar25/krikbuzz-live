import React from 'react';

const TEAM_COLORS = {
  IND: 'border-blue-500/60 bg-blue-500/15 text-blue-300',
  AUS: 'border-amber-400/60 bg-amber-400/15 text-amber-300',
  ENG: 'border-rose-500/60 bg-rose-500/15 text-rose-300',
  RSA: 'border-emerald-500/60 bg-emerald-500/15 text-emerald-300',
};

export default function TeamBadge({ code, size = 'md' }) {
  const safeCode = (code || 'TM').toUpperCase();
  const logoSrc = `/teams/${safeCode.toLowerCase()}.svg`;
  const dims = size === 'lg' ? 'w-11 h-11' : size === 'sm' ? 'w-7 h-7' : 'w-9 h-9';

  return (
    <div className={`relative ${dims} rounded-full overflow-hidden shrink-0 border flex items-center justify-center font-black text-[10px] ${TEAM_COLORS[safeCode] || 'border-stadium-600 bg-stadium-800 text-white'}`}>
      <img
        src={logoSrc}
        alt={safeCode}
        className="w-full h-full object-cover"
        onError={(e) => {
          e.currentTarget.style.display = 'none';
        }}
      />
    </div>
  );
}
