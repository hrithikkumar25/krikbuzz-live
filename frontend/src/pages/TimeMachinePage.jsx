import React, { useEffect, useState } from 'react';
import { useParams, useSearchParams } from 'react-router-dom';
import { Clock, ChevronLeft, ChevronRight, Radio } from 'lucide-react';
import api from '../api/client';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';

export default function TimeMachinePage() {
  const { id = 'demo' } = useParams();
  const [searchParams] = useSearchParams();
  const requestedSeq = Number(searchParams.get('seq') || 0);
  const { scoreboard, connected } = useMatchData(id);
  const [timeline, setTimeline] = useState([]);
  const [selectedIdx, setSelectedIdx] = useState(null);

  useEffect(() => {
    api.get(`/matches/${id}/timeline`).then((r) => {
      const list = r.data || [];
      setTimeline(list);
      if (requestedSeq > 0) {
        const found = list.findIndex((item) => item.seqNo === requestedSeq);
        if (found >= 0) {
          setSelectedIdx(found);
          return;
        }
      }
      setSelectedIdx((prev) => (prev === null || prev >= list.length - 1 ? Math.max(0, list.length - 1) : prev));
    }).catch(() => {});
  }, [id, scoreboard?.latestSeqNo, requestedSeq]);

  const current = timeline.length > 0 && selectedIdx !== null ? timeline[Math.min(selectedIdx, timeline.length - 1)] : null;
  const isAtLive = timeline.length > 0 && selectedIdx === timeline.length - 1;

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="kb-card p-6 space-y-6">
        <div className="flex flex-wrap items-center justify-between gap-4">
          <div>
            <h2 className="text-lg font-bold text-white flex items-center gap-2">
              <Clock className="w-5 h-5 text-limepulse-400" />
              Match Time Machine
            </h2>
            <p className="text-xs text-slate-400">Replay the match ball-by-ball from persisted delivery sequence numbers.</p>
          </div>

          <div className="flex items-center gap-2">
            <button
              disabled={!current || selectedIdx <= 0}
              onClick={() => setSelectedIdx((i) => Math.max(0, i - 1))}
              className="kb-btn-secondary py-1.5 px-3 text-xs"
            >
              <ChevronLeft className="w-4 h-4" /> Prev Ball
            </button>
            <button
              disabled={!current || selectedIdx >= timeline.length - 1}
              onClick={() => setSelectedIdx((i) => Math.min(timeline.length - 1, i + 1))}
              className="kb-btn-secondary py-1.5 px-3 text-xs"
            >
              Next Ball <ChevronRight className="w-4 h-4" />
            </button>
            <button
              disabled={timeline.length === 0 || isAtLive}
              onClick={() => setSelectedIdx(timeline.length - 1)}
              className="kb-btn-primary py-1.5 px-3 text-xs"
            >
              <Radio className="w-3.5 h-3.5" /> Return to Live
            </button>
          </div>
        </div>

        {timeline.length === 0 ? (
          <div className="p-6 rounded bg-stadium-950 border border-stadium-800 text-xs text-slate-400">
            No deliveries recorded yet to scrub through.
          </div>
        ) : (
          <>
            <div className="space-y-2">
              <input
                type="range"
                min={0}
                max={timeline.length - 1}
                value={selectedIdx ?? 0}
                onChange={(e) => setSelectedIdx(Number(e.target.value))}
                className="w-full accent-limepulse-400 cursor-pointer"
              />
              <div className="flex justify-between text-[11px] font-mono text-slate-400">
                <span>Seq #{timeline[0].seqNo} ({timeline[0].oversAtBall} ov)</span>
                <span>Selected: Seq #{current?.seqNo} ({current?.oversAtBall} ov)</span>
                <span>Live: Seq #{timeline[timeline.length - 1].seqNo}</span>
              </div>
            </div>

            {current && (
              <div className="p-5 rounded-lg bg-stadium-950 border border-limepulse-400/30 space-y-4">
                <div className="flex flex-wrap items-center justify-between gap-2">
                  <span className="px-2.5 py-1 rounded bg-limepulse-400/15 text-limepulse-400 font-mono text-xs font-bold">
                    {current.situationSummary}
                  </span>
                  <span className="font-mono text-xs text-slate-400">
                    {current.bowlerName} to {current.batsmanName}
                  </span>
                </div>
                <div className="text-2xl font-mono font-black text-white">
                  Score at Ball #{current.seqNo}: {current.scoreAtBall}/{current.wicketsAtBall} ({current.oversAtBall} ov)
                </div>
                <p className="text-sm text-slate-200">{current.commentaryText}</p>
                {current.aiCommentary && (
                  <p className="text-xs text-pitch-400 bg-pitch-500/10 border border-pitch-500/20 p-3 rounded">
                    AI Broadcast: {current.aiCommentary}
                  </p>
                )}
              </div>
            )}
          </>
        )}
      </div>
    </div>
  );
}
