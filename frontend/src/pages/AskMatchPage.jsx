import React, { useState } from 'react';
import { useParams } from 'react-router-dom';
import { Bot, Send } from 'lucide-react';
import api from '../api/client';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';

const SAMPLE_QUESTIONS = [
  'Who is the highest scorer?',
  'What is the current run rate?',
  'How many runs are required?',
  'Who took the most wickets?',
  'What happened in the previous over?',
];

export default function AskMatchPage() {
  const { id = 'demo' } = useParams();
  const { scoreboard, connected } = useMatchData(id);
  const [question, setQuestion] = useState('');
  const [qaList, setQaList] = useState([]);
  const [loading, setLoading] = useState(false);

  const ask = async (qText) => {
    const q = (qText ?? question).trim();
    if (!q) return;
    setLoading(true);
    try {
      const res = await api.post(`/matches/${id}/ask`, { question: q });
      setQaList((prev) => [{ q, a: res.data.answer, source: res.data.source }, ...prev]);
      if (!qText) setQuestion('');
    } catch (err) {
      setQaList((prev) => [{ q, a: err.response?.data?.message || 'Unable to answer right now', source: 'ERROR' }, ...prev]);
    } finally {
      setLoading(false);
    }
  };

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="kb-card p-6 space-y-5">
        <div>
          <h2 className="text-lg font-bold text-white flex items-center gap-2">
            <Bot className="w-5 h-5 text-limepulse-400" />
            Ask the Match Assistant
          </h2>
          <p className="text-xs text-slate-400">Answers are grounded strictly in verified PostgreSQL match records.</p>
        </div>

        <div className="flex flex-wrap gap-2">
          {SAMPLE_QUESTIONS.map((q) => (
            <button
              key={q}
              onClick={() => ask(q)}
              disabled={loading}
              className="px-3 py-1.5 rounded-full bg-stadium-950 border border-stadium-700 hover:border-limepulse-400 text-xs text-slate-200 transition"
            >
              {q}
            </button>
          ))}
        </div>

        <form onSubmit={(e) => { e.preventDefault(); ask(); }} className="flex gap-2">
          <input
            type="text"
            value={question}
            onChange={(e) => setQuestion(e.target.value)}
            placeholder="Ask about scorers, wickets, run rate, or recent overs..."
            className="kb-input flex-1"
          />
          <button type="submit" disabled={loading} className="kb-btn-primary px-5">
            <Send className="w-4 h-4" />
            {loading ? 'Asking...' : 'Ask'}
          </button>
        </form>

        <div className="space-y-3">
          {qaList.map((item, idx) => (
            <div key={idx} className="p-4 rounded bg-stadium-950 border border-stadium-800 space-y-1.5">
              <div className="text-xs font-bold text-limepulse-400">Q: {item.q}</div>
              <p className="text-sm text-slate-100">{item.a}</p>
              <div className="text-[10px] font-mono text-slate-500">Source: {item.source}</div>
            </div>
          ))}
        </div>
      </div>
    </div>
  );
}
