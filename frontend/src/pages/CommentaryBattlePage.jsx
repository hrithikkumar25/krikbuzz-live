import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { ThumbsUp, Award } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useMatchData } from '../hooks/useMatchData';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import ScoreboardBanner from '../components/ScoreboardBanner';

export default function CommentaryBattlePage() {
  const { id = 'demo' } = useParams();
  const { isAuthenticated } = useAuth();
  const { scoreboard, connected } = useMatchData(id);
  const [items, setItems] = useState([]);
  const [text, setText] = useState('');
  const [error, setError] = useState('');

  const currentOver = scoreboard ? Math.floor(scoreboard.legalBalls / 6) + 1 : 1;

  const load = () => {
    api.get(`/matches/${id}/commentary`).then((r) => setItems(r.data || [])).catch(() => {});
  };

  useEffect(() => {
    load();
  }, [id]);

  useMatchWebSocket(id, {
    onCommentaryEvent: () => load(),
  });

  const submit = async (e) => {
    e.preventDefault();
    setError('');
    try {
      await api.post(`/matches/${id}/commentary`, { overNumber: currentOver, text });
      setText('');
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Submission failed');
    }
  };

  const vote = async (commentaryId) => {
    setError('');
    try {
      await api.post(`/matches/${id}/commentary/${commentaryId}/vote`);
      load();
    } catch (err) {
      setError(err.response?.data?.message || 'Could not vote');
    }
  };

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="kb-card p-5 space-y-4">
          <h2 className="text-base font-bold text-white">Submit Your Commentary</h2>
          <p className="text-xs text-slate-400">Writing for Over {currentOver}. AI-moderated before publishing.</p>
          {error && <div className="p-2.5 rounded bg-rose-500/15 border border-rose-500/40 text-xs text-rose-300">{error}</div>}
          {isAuthenticated ? (
            <form onSubmit={submit} className="space-y-3">
              <textarea
                rows={3}
                maxLength={300}
                required
                value={text}
                onChange={(e) => setText(e.target.value)}
                placeholder="Describe the action like a pro broadcaster..."
                className="kb-input"
              />
              <button type="submit" className="kb-btn-primary w-full">Publish Commentary</button>
            </form>
          ) : (
            <Link to="/login" className="kb-btn-primary w-full">Login to Participate</Link>
          )}
        </div>

        <div className="lg:col-span-2 kb-card p-5 space-y-3">
          <h3 className="text-base font-bold text-white flex items-center gap-2">
            <Award className="w-4 h-4 text-amber-300" />
            Top Fan Commentary
          </h3>
          {items.length === 0 ? (
            <p className="text-xs text-slate-400">No fan commentary submitted yet.</p>
          ) : (
            items.map((c, idx) => (
              <div key={c.id} className={`p-3.5 rounded border flex items-start justify-between gap-4 ${
                idx === 0 ? 'bg-limepulse-400/10 border-limepulse-400/40' : 'bg-stadium-950 border-stadium-800'
              }`}>
                <div>
                  <div className="text-xs font-bold text-limepulse-400 mb-1">
                    {c.userName} • Over {c.overNumber} {idx === 0 && '• LEADER'}
                  </div>
                  <p className="text-sm text-slate-100">{c.text}</p>
                </div>
                <button
                  disabled={!isAuthenticated}
                  onClick={() => vote(c.id)}
                  className="kb-btn-secondary py-1.5 px-3 text-xs shrink-0"
                >
                  <ThumbsUp className="w-3.5 h-3.5 text-limepulse-400" />
                  <span className="font-mono">{c.votesCount}</span>
                </button>
              </div>
            ))
          )}
        </div>
      </div>
    </div>
  );
}
