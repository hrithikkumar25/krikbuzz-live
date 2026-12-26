import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Sparkles, Lock, CheckCircle2, Trophy } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';

const BUCKETS = [
  { id: '0-5', label: '0–5 Runs', desc: 'Tight over / wicket maiden' },
  { id: '6-10', label: '6–10 Runs', desc: 'Balanced accumulation' },
  { id: '11+', label: '11+ Runs', desc: 'Big boundary over' },
];

export default function PredictionsPage() {
  const { id = 'demo' } = useParams();
  const { isAuthenticated } = useAuth();
  const { addToast } = useToast();
  const { scoreboard, connected } = useMatchData(id);
  const [selectedOver, setSelectedOver] = useState(1);
  const [selectedBucket, setSelectedBucket] = useState('6-10');
  const [history, setHistory] = useState([]);
  const [myStats, setMyStats] = useState(null);
  const [statusMsg, setStatusMsg] = useState(null);
  const [submitting, setSubmitting] = useState(false);

  const nextOpenOver = scoreboard
    ? (scoreboard.legalBalls % 6 > 0 ? Math.floor(scoreboard.legalBalls / 6) + 2 : Math.floor(scoreboard.legalBalls / 6) + 1)
    : 1;
  const ballsUntilNextOver = scoreboard ? (6 - (scoreboard.legalBalls % 6)) : 6;

  useEffect(() => {
    setSelectedOver((prev) => (prev < nextOpenOver ? nextOpenOver : prev));
  }, [nextOpenOver]);

  const loadHistory = () => {
    if (!isAuthenticated) return;
    api.get(`/matches/${id}/predictions/me`).then((r) => setHistory(r.data || [])).catch(() => {});
    api.get('/users/me/stats').then((r) => setMyStats(r.data)).catch(() => {});
  };

  useEffect(() => {
    loadHistory();
  }, [id, isAuthenticated, scoreboard?.legalBalls]);

  const submitPrediction = async (e) => {
    e.preventDefault();
    setStatusMsg(null);
    setSubmitting(true);
    try {
      await api.post(`/matches/${id}/predictions`, {
        innings: scoreboard?.currentInnings || 1,
        over: Number(selectedOver),
        bucket: selectedBucket,
      });
      setStatusMsg({ type: 'ok', text: `Prediction locked in for Over ${selectedOver}: ${selectedBucket}` });
      addToast(`Prediction locked for Over ${selectedOver} (${selectedBucket})`, 'success');
      loadHistory();
    } catch (err) {
      const msg = err.response?.data?.message || 'Could not place prediction';
      setStatusMsg({ type: 'err', text: msg });
      addToast(msg, 'error');
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="grid grid-cols-1 lg:grid-cols-2 gap-6">
        <div className="kb-card p-5 space-y-4">
          <div className="flex items-center justify-between">
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <Sparkles className="w-4 h-4 text-limepulse-400" />
              Over Prediction Arena
            </h2>
            <div className="text-right">
              <div className="text-xs font-mono text-limepulse-400 font-bold">
                Next Open: Over {nextOpenOver}
              </div>
              <div className="text-[10px] font-mono text-slate-400">
                {ballsUntilNextOver} ball(s) until Over {nextOpenOver} locks
              </div>
            </div>
          </div>

          {isAuthenticated && myStats && (
            <div className="grid grid-cols-3 gap-2 p-3 rounded-lg bg-stadium-950 border border-stadium-800 text-xs">
              <div>
                <div className="text-[10px] text-slate-400 uppercase">Your Points</div>
                <div className="font-mono font-black text-limepulse-400">{myStats.totalPoints}</div>
              </div>
              <div>
                <div className="text-[10px] text-slate-400 uppercase">Streak</div>
                <div className="font-mono font-black text-amber-300">{myStats.currentStreak}</div>
              </div>
              <div>
                <div className="text-[10px] text-slate-400 uppercase">Global Rank</div>
                <div className="font-mono font-black text-white">{myStats.rank ? `#${myStats.rank}` : '—'}</div>
              </div>
            </div>
          )}

          <p className="text-xs text-slate-400">
            Exact match: <strong className="text-white">10 pts</strong> • Adjacent bucket: <strong className="text-white">3 pts</strong> • Locks automatically once the over starts.
          </p>

          {!isAuthenticated ? (
            <div className="p-4 rounded bg-stadium-950 border border-stadium-800 text-xs text-slate-300 flex items-center justify-between">
              <span>Sign in to place predictions and earn leaderboard points.</span>
              <Link to="/login" className="kb-btn-primary py-1.5 px-3 text-xs">Login</Link>
            </div>
          ) : (
            <form onSubmit={submitPrediction} className="space-y-4">
              <div>
                <label className="block text-xs font-semibold text-slate-300 mb-1.5">
                  Target Over (Innings {scoreboard?.currentInnings || 1})
                </label>
                <input
                  type="number"
                  min={nextOpenOver}
                  max={scoreboard?.oversLimit || 20}
                  value={selectedOver}
                  onChange={(e) => setSelectedOver(Number(e.target.value))}
                  className="kb-input font-mono"
                />
              </div>

              <div className="grid grid-cols-3 gap-3">
                {BUCKETS.map((b) => (
                  <button
                    key={b.id}
                    type="button"
                    onClick={() => setSelectedBucket(b.id)}
                    className={`p-3 rounded-lg border text-left transition ${
                      selectedBucket === b.id
                        ? 'bg-limepulse-400/15 border-limepulse-400 text-white'
                        : 'bg-stadium-950 border-stadium-800 text-slate-300 hover:border-stadium-600'
                    }`}
                  >
                    <div className="font-mono font-black text-sm">{b.label}</div>
                    <div className="text-[10px] text-slate-400 mt-0.5">{b.desc}</div>
                  </button>
                ))}
              </div>

              {statusMsg && (
                <div className={`p-3 rounded text-xs border ${
                  statusMsg.type === 'ok'
                    ? 'bg-pitch-500/15 border-pitch-500/40 text-pitch-400'
                    : 'bg-rose-500/15 border-rose-500/40 text-rose-300'
                }`}>
                  {statusMsg.text}
                </div>
              )}

              <button type="submit" disabled={submitting} className="kb-btn-primary w-full py-2.5">
                <Lock className="w-4 h-4" />
                {submitting ? 'Submitting...' : `Lock Prediction for Over ${selectedOver}`}
              </button>
            </form>
          )}
        </div>

        <div className="kb-card p-5 space-y-3">
          <h3 className="text-base font-bold text-white">Your Prediction History</h3>
          {!isAuthenticated ? (
            <p className="text-xs text-slate-400">Sign in to view your prediction history.</p>
          ) : history.length === 0 ? (
            <p className="text-xs text-slate-400">No predictions placed yet for this match.</p>
          ) : (
            <div className="space-y-2.5 max-h-96 overflow-y-auto">
              {history.map((p) => (
                <div key={p.id} className="p-3 rounded bg-stadium-950 border border-stadium-800 flex items-center justify-between text-xs">
                  <div>
                    <div className="font-bold text-white">
                      Innings {p.innings} • Over {p.over}
                    </div>
                    <div className="text-slate-400 font-mono">Picked: {p.bucket}</div>
                  </div>
                  <div className="text-right">
                    {p.settled ? (
                      <>
                        <div className="font-mono font-bold text-limepulse-400">+{p.pointsAwarded} pts ({p.outcome})</div>
                        <div className="text-slate-400">Actual: {p.actualRuns} ({p.actualBucket})</div>
                      </>
                    ) : (
                      <span className="inline-flex items-center gap-1 text-amber-300">
                        <CheckCircle2 className="w-3.5 h-3.5" /> Pending
                      </span>
                    )}
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </div>
  );
}
