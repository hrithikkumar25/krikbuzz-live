import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import { Sparkles, Award, CheckCircle } from 'lucide-react';
import api from '../api/client';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';

export default function InsightsPage() {
  const { id = 'demo' } = useParams();
  const { scoreboard, connected } = useMatchData(id);
  const [insights, setInsights] = useState(null);

  useEffect(() => {
    api.get(`/matches/${id}/insights`).then((r) => setInsights(r.data)).catch(() => {});
  }, [id, scoreboard?.latestSeqNo]);

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="kb-card p-6 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <Award className="w-5 h-5 text-limepulse-400" />
              Hidden Hero Detector
            </h2>
            <span className="text-[11px] font-mono text-slate-400">Deterministic Impact</span>
          </div>

          {insights?.hiddenHero ? (
            <div className="p-4 rounded-lg bg-stadium-950 border border-limepulse-400/30 space-y-2">
              <div className="flex items-center justify-between">
                <div>
                  <div className="text-xs font-bold uppercase text-limepulse-400">{insights.hiddenHero.role}</div>
                  <div className="text-xl font-black text-white">{insights.hiddenHero.playerName}</div>
                </div>
                <div className="text-right">
                  <div className="text-[10px] uppercase text-slate-400">Impact Score</div>
                  <div className="text-2xl font-mono font-black text-pitch-400">{insights.hiddenHero.impactScore}</div>
                </div>
              </div>
              <div className="font-mono text-xs text-slate-200">{insights.hiddenHero.verifiedStatLine}</div>
              <p className="text-xs text-slate-400">{insights.hiddenHero.explanation}</p>
            </div>
          ) : (
            <p className="text-xs text-slate-400">Waiting for match data to detect high-impact performers.</p>
          )}
        </div>

        <div className="kb-card p-6 space-y-4">
          <h2 className="text-base font-bold text-white flex items-center gap-2">
            <Sparkles className="w-5 h-5 text-pitch-400" />
            AI Match Summary &amp; Highlights
          </h2>

          {insights && (
            <>
              <div className="p-3.5 rounded bg-stadium-950 border border-stadium-800">
                <div className="text-[10px] uppercase font-bold text-limepulse-400 mb-1">Verified Match Facts</div>
                <p className="text-xs text-slate-200">{insights.verifiedSummary}</p>
              </div>

              <div className="space-y-2">
                <div className="text-xs font-semibold text-slate-300">Three Key Highlights</div>
                {(insights.highlights || []).map((h, i) => (
                  <div key={i} className="flex items-start gap-2 text-xs text-slate-300">
                    <CheckCircle className="w-3.5 h-3.5 text-pitch-400 shrink-0 mt-0.5" />
                    <span>{h}</span>
                  </div>
                ))}
              </div>

              <div className="p-3.5 rounded bg-pitch-500/10 border border-pitch-500/20">
                <div className="text-[10px] uppercase font-bold text-pitch-400 mb-1">
                  {insights.aiConfigured ? 'Gemini Tactical Explanation' : 'Tactical Explanation'}
                </div>
                <p className="text-xs text-slate-200">{insights.aiExplanation}</p>
              </div>
            </>
          )}
        </div>
      </div>
    </div>
  );
}
