import React from 'react';
import { RefreshCw, AlertCircle, Info } from 'lucide-react';

export function HeroSkeleton() {
  return (
    <div className="kb-card-elevated p-6 sm:p-8 animate-pulse space-y-4">
      <div className="h-5 w-44 rounded bg-stadium-700" />
      <div className="h-10 w-3/4 rounded bg-stadium-700" />
      <div className="h-4 w-1/2 rounded bg-stadium-800" />
      <div className="flex gap-3 pt-2">
        <div className="h-10 w-40 rounded-lg bg-stadium-700" />
        <div className="h-10 w-36 rounded-lg bg-stadium-800" />
      </div>
    </div>
  );
}

export function CarouselSkeleton() {
  return (
    <div className="flex gap-4 overflow-hidden">
      {[1, 2, 3, 4].map((i) => (
        <div key={i} className="w-72 shrink-0 kb-card p-4 animate-pulse space-y-3">
          <div className="h-4 w-24 rounded bg-stadium-700" />
          <div className="h-5 w-48 rounded bg-stadium-700" />
          <div className="h-12 w-full rounded bg-stadium-800" />
        </div>
      ))}
    </div>
  );
}

export function ErrorBanner({ title = 'Unable to load live data', message, onRetry }) {
  return (
    <div className="kb-card p-5 border-rose-500/40 bg-rose-950/20 flex flex-col sm:flex-row sm:items-center justify-between gap-4">
      <div className="flex items-start gap-3">
        <AlertCircle className="w-5 h-5 text-rose-400 shrink-0 mt-0.5" />
        <div>
          <div className="text-sm font-bold text-white">{title}</div>
          <p className="text-xs text-slate-300 mt-0.5">
            {message || 'Make sure the Spring Boot backend (port 8080) and PostgreSQL are running.'}
          </p>
        </div>
      </div>
      {onRetry && (
        <button onClick={onRetry} className="kb-btn-secondary text-xs shrink-0">
          <RefreshCw className="w-3.5 h-3.5" />
          Retry
        </button>
      )}
    </div>
  );
}

export function EmptyState({ title, description, action }) {
  return (
    <div className="kb-card p-6 text-center space-y-2.5">
      <Info className="w-6 h-6 text-limepulse-400 mx-auto" />
      <div className="text-sm font-bold text-white">{title}</div>
      <p className="text-xs text-slate-400 max-w-md mx-auto">{description}</p>
      {action && <div className="pt-2">{action}</div>}
    </div>
  );
}
