import React from 'react';

export default function PlayerAvatar({ name, jerseyNumber, teamColor = '#A3E635', size = 'md' }) {
  const initials = (name || 'PL')
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const dims = size === 'lg' ? 'w-14 h-14 text-base' : size === 'sm' ? 'w-8 h-8 text-[11px]' : 'w-11 h-11 text-xs';

  return (
    <div
      className={`relative ${dims} rounded-xl flex items-center justify-center font-black text-white bg-stadium-950 border shrink-0 shadow-inner`}
      style={{ borderColor: teamColor || '#A3E635' }}
    >
      <span>{initials}</span>
      {jerseyNumber != null && (
        <span
          className="absolute -bottom-1.5 -right-1.5 px-1.5 py-0.2 rounded text-[9px] font-mono font-black text-stadium-950"
          style={{ backgroundColor: teamColor || '#A3E635' }}
        >
          #{jerseyNumber}
        </span>
      )}
    </div>
  );
}
