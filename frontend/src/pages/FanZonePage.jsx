import React, { useEffect, useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { Send, Flame, MessageSquare } from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useMatchData } from '../hooks/useMatchData';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import ScoreboardBanner from '../components/ScoreboardBanner';

export default function FanZonePage() {
  const { id = 'demo' } = useParams();
  const { isAuthenticated } = useAuth();
  const { scoreboard, connected } = useMatchData(id);
  const [messages, setMessages] = useState([]);
  const [text, setText] = useState('');
  const [error, setError] = useState('');
  const [sending, setSending] = useState(false);

  useEffect(() => {
    api.get(`/matches/${id}/chat`).then((r) => setMessages(r.data || [])).catch(() => {});
  }, [id]);

  useMatchWebSocket(id, {
    onChat: (event) => {
      if (event.message) {
        setMessages((prev) => (prev.some((m) => m.id === event.message.id) ? prev : [...prev, event.message]));
      }
    },
  });

  const sendMessage = async (e) => {
    e.preventDefault();
    if (!text.trim()) return;
    setError('');
    setSending(true);
    try {
      await api.post(`/matches/${id}/chat`, { text });
      setText('');
    } catch (err) {
      setError(err.response?.data?.message || 'Message rejected');
    } finally {
      setSending(false);
    }
  };

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        <div className="lg:col-span-2 kb-card p-5 flex flex-col h-[500px]">
          <div className="flex items-center justify-between mb-3">
            <h2 className="text-base font-bold text-white flex items-center gap-2">
              <MessageSquare className="w-4 h-4 text-limepulse-400" />
              Live Fan Chat
            </h2>
            <span className="text-[11px] text-slate-400">AI Moderated • Max 5 msgs / 10s</span>
          </div>

          <div className="flex-1 overflow-y-auto space-y-2.5 pr-1 mb-3">
            {messages.length === 0 ? (
              <div className="text-xs text-slate-400 p-4">No messages yet. Start the stadium buzz!</div>
            ) : (
              messages.map((m) => (
                <div key={m.id} className="p-2.5 rounded bg-stadium-950 border border-stadium-800 text-xs">
                  <div className="flex items-center justify-between mb-1">
                    <span className="font-bold text-limepulse-400">{m.userName}</span>
                    <span className="text-[10px] text-slate-500">{m.userRole}</span>
                  </div>
                  <p className="text-slate-200">{m.text}</p>
                </div>
              ))
            )}
          </div>

          {error && (
            <div className="mb-2 p-2.5 rounded bg-rose-500/15 border border-rose-500/40 text-xs text-rose-300">
              {error}
            </div>
          )}

          {isAuthenticated ? (
            <form onSubmit={sendMessage} className="flex gap-2">
              <input
                type="text"
                maxLength={500}
                value={text}
                onChange={(e) => setText(e.target.value)}
                placeholder="Share your reaction with the stadium..."
                className="kb-input flex-1"
              />
              <button type="submit" disabled={sending} className="kb-btn-primary px-4">
                <Send className="w-4 h-4" />
              </button>
            </form>
          ) : (
            <div className="p-3 rounded bg-stadium-950 border border-stadium-800 text-xs text-slate-300 flex items-center justify-between">
              <span>Sign in to join the live chat.</span>
              <Link to="/login" className="kb-btn-primary py-1.5 px-3 text-xs">Login</Link>
            </div>
          )}
        </div>

        <div className="space-y-4">
          <Link to={`/matches/${id}/roar`} className="kb-card p-5 block hover:border-limepulse-400/50 transition">
            <div className="flex items-center gap-2 font-bold text-white text-sm mb-1">
              <Flame className="w-4 h-4 text-amber-400" />
              Stadium Roar Meter
            </div>
            <p className="text-xs text-slate-400">Send live Fire, Shock, Heart, Laugh, or Sleepy reactions to each delivery.</p>
          </Link>
          <Link to={`/matches/${id}/battle`} className="kb-card p-5 block hover:border-limepulse-400/50 transition">
            <div className="font-bold text-white text-sm mb-1">Fan Commentary Battle</div>
            <p className="text-xs text-slate-400">Write your own commentary line for the current over and vote on the best call.</p>
          </Link>
        </div>
      </div>
    </div>
  );
}
