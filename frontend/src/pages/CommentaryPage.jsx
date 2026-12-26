import React from 'react';
import { useParams } from 'react-router-dom';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';

export default function CommentaryPage() {
  const { id = 'demo' } = useParams();
  const { scoreboard, deliveries, loading, connected } = useMatchData(id);

  if (loading) return <div className="kb-card p-8 text-sm text-slate-400">Loading commentary...</div>;

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="kb-card p-5 space-y-3">
        <div className="flex items-center justify-between">
          <h2 className="text-base font-bold text-white">Complete Ball-by-Ball Commentary</h2>
          <span className="text-xs font-mono text-slate-400">{deliveries.length} deliveries</span>
        </div>

        {deliveries.length === 0 ? (
          <p className="text-xs text-slate-400">Waiting for first delivery...</p>
        ) : (
          <div className="space-y-2.5">
            {deliveries.map((d) => (
              <div key={d.seqNo} className="p-3.5 rounded bg-stadium-950 border border-stadium-800">
                <div className="flex items-center justify-between text-xs mb-1">
                  <span className="font-mono font-bold text-limepulse-400">
                    Innings {d.inningsNumber} • {d.oversAtBall} ov (Seq #{d.seqNo})
                  </span>
                  <span className="font-mono font-bold text-slate-300">
                    Score: {d.scoreAtBall}/{d.wicketsAtBall}
                  </span>
                </div>
                <p className="text-sm text-slate-100">{d.commentaryText}</p>
                {d.aiCommentary && (
                  <p className="mt-1.5 text-xs text-pitch-400 bg-pitch-500/10 border border-pitch-500/20 px-2.5 py-1.5 rounded">
                    AI Insight: {d.aiCommentary}
                  </p>
                )}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
