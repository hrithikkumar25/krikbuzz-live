import React from 'react';

export default function BrandLogo({ compact = false }) {
  return (
    <div className="flex items-center gap-2.5 select-none">
      <div className="relative flex items-center justify-center w-9 h-9 rounded-md bg-stadium-800 border border-limepulse-400/50 shadow-sm">
        <svg viewBox="0 0 36 36" className="w-6 h-6" fill="none">
          <circle cx="18" cy="18" r="13" stroke="#A3E635" strokeWidth="2.2" />
          <path
            d="M8 18h4l2.5-6 3.5 12 3-8 2.5 2H28"
            stroke="#34D399"
            strokeWidth="2.2"
            strokeLinecap="round"
            strokeLinejoin="round"
          />
        </svg>
        <span className="absolute -top-1 -right-1 w-2.5 h-2.5 rounded-full bg-limepulse-400 animate-pulse" />
      </div>
      {!compact && (
        <div className="leading-tight">
          <div className="text-sm font-black tracking-wider text-white">
            KRIKBUZZ <span className="text-limepulse-400">LIVE</span>
          </div>
          <div className="text-[10px] font-medium uppercase tracking-widest text-slate-400">
            The Pulse of Cricket
          </div>
        </div>
      )}
    </div>
  );
}
