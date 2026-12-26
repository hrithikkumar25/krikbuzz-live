import React, { useEffect, useState, useCallback, useRef } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import { motion } from 'framer-motion';
import {
  Radio, Trophy, Sparkles, MessageSquare, Clock, ArrowRight, Flame,
  ChevronLeft, ChevronRight, Zap, ShieldCheck, Play, Bot, Send, Box
} from 'lucide-react';
import api from '../api/client';
import { useAuth } from '../context/AuthContext';
import { useToast } from '../context/ToastContext';
import { useMatchWebSocket } from '../hooks/useMatchWebSocket';
import TeamBadge from '../components/TeamBadge';
import PlayerAvatar from '../components/PlayerAvatar';
import PlayerProfileModal from '../components/PlayerProfileModal';
import { HeroSkeleton, CarouselSkeleton, ErrorBanner, EmptyState } from '../components/UiStates';

function HorizontalShelf({ title, subtitle, actionLink, actionLabel, children }) {
  const scrollRef = useRef(null);

  const scroll = (dir) => {
    if (!scrollRef.current) return;
    scrollRef.current.scrollBy({ left: dir * 340, behavior: 'smooth' });
  };

  return (
    <section className="space-y-3">
      <div className="flex items-end justify-between gap-4">
        <div>
          <h2 className="text-base sm:text-lg font-black tracking-tight text-white uppercase">{title}</h2>
          {subtitle && <p className="text-xs text-slate-400 mt-0.5">{subtitle}</p>}
        </div>
        <div className="flex items-center gap-2">
          {actionLink && (
            <Link to={actionLink} className="text-xs font-bold text-limepulse-400 hover:underline mr-1">
              {actionLabel || 'View All'}
            </Link>
          )}
          <button
            onClick={() => scroll(-1)}
            aria-label="Scroll left"
            className="hidden sm:flex p-1.5 rounded-lg bg-stadium-900 border border-stadium-700 text-slate-300 hover:text-white hover:border-limepulse-400/50"
          >
            <ChevronLeft className="w-4 h-4" />
          </button>
          <button
            onClick={() => scroll(1)}
            aria-label="Scroll right"
            className="hidden sm:flex p-1.5 rounded-lg bg-stadium-900 border border-stadium-700 text-slate-300 hover:text-white hover:border-limepulse-400/50"
          >
            <ChevronRight className="w-4 h-4" />
          </button>
        </div>
      </div>

      <div ref={scrollRef} className="flex gap-4 overflow-x-auto no-scrollbar pb-2 snap-x snap-mandatory">
        {children}
      </div>
    </section>
  );
}

export default function HomePage() {
  const navigate = useNavigate();
  const { isAuthenticated } = useAuth();
  const { addToast } = useToast();

  const [matches, setMatches] = useState([]);
  const [matchFilter, setMatchFilter] = useState('ALL');
  const [scoreboard, setScoreboard] = useState(null);
  const [leaderboard, setLeaderboard] = useState([]);
  const [insights, setInsights] = useState(null);
  const [players, setPlayers] = useState([]);
  const [moments, setMoments] = useState([]);
  const [reactions, setReactions] = useState({ roarPulsePercent: 15, totalReactions: 0, counts: {} });
  const [fanComments, setFanComments] = useState([]);
  const [selectedPlayerId, setSelectedPlayerId] = useState(null);
  const [quickQuestion, setQuickQuestion] = useState('');
  const [quickAnswer, setQuickAnswer] = useState('');
  const [askingAi, setAskingAi] = useState(false);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAll = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const results = await Promise.allSettled([
        api.get('/matches'),
        api.get('/matches/demo/scoreboard'),
        api.get('/leaderboard'),
        api.get('/matches/demo/insights'),
        api.get('/players'),
        api.get('/matches/demo/moments'),
        api.get('/matches/demo/reactions?seqNo=0'),
        api.get('/matches/demo/commentary'),
      ]);

      const [mRes, sbRes, lRes, iRes, pRes, momRes, rRes, cRes] = results;

      if (mRes.status === 'fulfilled') setMatches(mRes.value.data || []);
      if (sbRes.status === 'fulfilled') setScoreboard(sbRes.value.data);
      if (lRes.status === 'fulfilled') setLeaderboard((lRes.value.data || []).slice(0, 5));
      if (iRes.status === 'fulfilled') setInsights(iRes.value.data);
      if (pRes.status === 'fulfilled') {
        setPlayers((pRes.value.data || []).slice().sort((a, b) => b.impactRating - a.impactRating).slice(0, 10));
      }
      if (momRes.status === 'fulfilled') setMoments(momRes.value.data || []);
      if (rRes.status === 'fulfilled') setReactions(rRes.value.data || { roarPulsePercent: 15, totalReactions: 0, counts: {} });
      if (cRes.status === 'fulfilled') setFanComments((cRes.value.data || []).slice(0, 4));

      const primaryFailure = [mRes, sbRes].find((r) => r.status === 'rejected');
      if (primaryFailure) {
        const err = primaryFailure.reason;
        const status = err?.response?.status;
        const msg = err?.response?.data?.message || err?.message || 'Unable to reach backend on port 8080';
        setError(status ? `Backend returned HTTP ${status}: ${msg}` : msg);
      } else {
        const secondaryFailure = [lRes, iRes, pRes, momRes, rRes, cRes].find((r) => r.status === 'rejected');
        if (secondaryFailure) {
          const err = secondaryFailure.reason;
          const status = err?.response?.status;
          const msg = err?.response?.data?.message || err?.message || 'Secondary data request failed';
          setError(status ? `Some data failed to load (HTTP ${status}: ${msg})` : msg);
        }
      }
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadAll();
  }, [loadAll]);

  useMatchWebSocket('demo', {
    onBall: (event) => {
      if (event.scoreboard) {
        setScoreboard(event.scoreboard);
      }
      if (event.delivery && (event.delivery.wicket || event.delivery.six || event.delivery.four)) {
        api.get('/matches/demo/moments').then((r) => setMoments(r.data || [])).catch(() => {});
      }
    },
    onReaction: (event) => {
      if (event.summary) setReactions(event.summary);
    },
  });

  const nextOpenOver = scoreboard
    ? (scoreboard.legalBalls % 6 > 0 ? Math.floor(scoreboard.legalBalls / 6) + 2 : Math.floor(scoreboard.legalBalls / 6) + 1)
    : 1;

  const handleQuickPredict = async (bucket) => {
    if (!isAuthenticated) {
      addToast('Sign in to lock your over prediction!', 'info');
      navigate('/login');
      return;
    }
    try {
      await api.post('/matches/demo/predictions', {
        innings: scoreboard?.currentInnings || 1,
        over: nextOpenOver,
        bucket,
      });
      addToast(`Locked ${bucket} runs for Over ${nextOpenOver}!`, 'success');
    } catch (err) {
      addToast(err.response?.data?.message || 'Prediction failed', 'error');
    }
  };

  const handleQuickReact = async (reactionType) => {
    if (!isAuthenticated) {
      addToast('Sign in to send live stadium reactions!', 'info');
      navigate('/login');
      return;
    }
    try {
      const res = await api.post('/matches/demo/reactions', {
        seqNo: scoreboard?.latestSeqNo || 0,
        reactionType,
      });
      setReactions(res.data);
      addToast(`Sent ${reactionType} reaction!`, 'success');
    } catch (err) {
      addToast(err.response?.data?.message || 'Reaction failed', 'error');
    }
  };

  const handleQuickAsk = async (e) => {
    e.preventDefault();
    if (!quickQuestion.trim()) return;
    setAskingAi(true);
    try {
      const res = await api.post('/matches/demo/ask', { question: quickQuestion });
      setQuickAnswer(res.data.answer);
    } catch (err) {
      setQuickAnswer(err.response?.data?.message || 'Backend offline — start port 8080 to query AI Match Analyst.');
    } finally {
      setAskingAi(false);
    }
  };

  const filteredMatches = matchFilter === 'ALL' ? matches : matches.filter((m) => m.status === matchFilter);
  const liveMatches = matches.filter((m) => m.status === 'LIVE');
  const upcomingMatches = matches.filter((m) => m.status === 'UPCOMING');
  const completedMatches = matches.filter((m) => m.status === 'COMPLETED');
  const heroMatch = liveMatches[0] || matches[0];
  const winProb = scoreboard?.battingWinProbability ?? 50;

  return (
    <div className="space-y-8">
      {error && <ErrorBanner message={error} onRetry={loadAll} />}

      {/* CINEMATIC FEATURED MATCH HERO */}
      {loading ? (
        <HeroSkeleton />
      ) : (
        <motion.section
          initial={{ opacity: 0, y: 10 }}
          animate={{ opacity: 1, y: 0 }}
          className="relative rounded-2xl overflow-hidden border border-stadium-700/90 shadow-2xl min-h-[360px] flex items-end"
        >
          <img
            src="/images/stadium-hero.svg"
            alt="Krikbuzz Live Stadium"
            className="absolute inset-0 w-full h-full object-cover"
          />
          <div className="absolute inset-0 bg-gradient-to-t from-stadium-950 via-stadium-950/80 to-stadium-950/30" />
          <div className="absolute inset-0 bg-gradient-to-r from-stadium-950/95 via-stadium-950/60 to-transparent" />

          <div className="relative z-10 w-full p-6 sm:p-8 lg:p-10 grid grid-cols-1 lg:grid-cols-12 gap-6 items-end">
            <div className="lg:col-span-7 space-y-4">
              <div className="flex flex-wrap items-center gap-2">
                <span className="inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full bg-rose-500/20 border border-rose-500/50 text-rose-400 text-[11px] font-black uppercase tracking-wider">
                  <span className="w-2 h-2 rounded-full bg-rose-500 animate-pulse" />
                  {scoreboard?.status || heroMatch?.status || 'LIVE'}
                </span>
                <span className="px-2.5 py-1 rounded-full bg-limepulse-400/15 border border-limepulse-400/40 text-limepulse-400 text-[11px] font-bold uppercase tracking-wider">
                  DEMO MATCH STREAM
                </span>
                <span className="text-xs text-slate-300 font-medium">
                  {scoreboard?.venue || heroMatch?.venue || 'Melbourne Cricket Ground'}
                </span>
              </div>

              <div className="flex items-center gap-3 sm:gap-4">
                <TeamBadge code={heroMatch?.team1?.code || 'IND'} size="lg" />
                <div>
                  <h1 className="text-2xl sm:text-4xl font-black tracking-tight text-white">
                    {scoreboard?.title || heroMatch?.title || 'KRIKBUZZ LIVE — India vs Australia (DEMO)'}
                  </h1>
                  <p className="text-xs sm:text-sm text-slate-300 mt-1">
                    {insights?.verifiedSummary || 'Real-time ball-by-ball telemetry, AI match intelligence, and interactive fan battles.'}
                  </p>
                </div>
                <TeamBadge code={heroMatch?.team2?.code || 'AUS'} size="lg" />
              </div>

              <div className="flex flex-wrap items-center gap-3 pt-1">
                <Link to={`/matches/${heroMatch?.id || 'demo'}`} className="kb-btn-primary">
                  <Play className="w-4 h-4 fill-current" />
                  ENTER MATCH CENTRE
                </Link>
                <Link to={`/matches/${heroMatch?.id || 'demo'}/predictions`} className="kb-btn-secondary">
                  <Sparkles className="w-4 h-4 text-limepulse-400" />
                  PREDICT NOW
                </Link>
                <Link to={`/matches/${heroMatch?.id || 'demo'}/fanzone`} className="kb-btn-secondary">
                  <MessageSquare className="w-4 h-4 text-pitch-400" />
                  JOIN FAN ZONE
                </Link>
              </div>
            </div>

            {/* Live Broadcast Score Glass Card */}
            <div className="lg:col-span-5">
              <div className="p-5 rounded-xl bg-stadium-900/85 backdrop-blur-md border border-stadium-600/80 space-y-3.5">
                <div className="flex items-center justify-between text-xs text-slate-400">
                  <span className="uppercase font-bold tracking-wider">
                    Innings {scoreboard?.currentInnings || 1} • {scoreboard?.battingTeamCode || 'IND'} Batting
                  </span>
                  <span className="font-mono text-limepulse-400 font-bold">
                    CRR {scoreboard?.runRate?.toFixed(2) ?? '0.00'}
                  </span>
                </div>

                <div className="flex items-baseline justify-between">
                  <motion.div
                    key={`${scoreboard?.totalRuns}-${scoreboard?.wickets}`}
                    initial={{ scale: 1.05, color: '#A3E635' }}
                    animate={{ scale: 1, color: '#FFFFFF' }}
                    className="text-3xl sm:text-4xl font-mono font-black"
                  >
                    {scoreboard?.battingTeamCode || 'IND'} {scoreboard?.totalRuns ?? 0}/{scoreboard?.wickets ?? 0}
                  </motion.div>
                  <div className="text-base font-mono font-bold text-limepulse-400">
                    ({scoreboard?.overs || '0.0'} / {scoreboard?.oversLimit || 20} ov)
                  </div>
                </div>

                {scoreboard?.targetRuns != null && (
                  <div className="text-xs font-mono text-amber-300">
                    Target: {scoreboard.targetRuns} • RRR: {scoreboard.requiredRunRate?.toFixed(2) ?? '—'}
                  </div>
                )}

                <div className="space-y-1.5">
                  <div className="flex justify-between text-[11px] font-bold">
                    <span className="text-limepulse-400">{scoreboard?.battingTeamCode || 'IND'} {winProb}%</span>
                    <span className="text-slate-400 uppercase tracking-wider">Win Probability</span>
                    <span className="text-amber-300">{scoreboard?.bowlingTeamCode || 'AUS'} {(100 - winProb).toFixed(0)}%</span>
                  </div>
                  <div className="h-2 rounded-full bg-stadium-950 overflow-hidden flex">
                    <div
                      className="h-full bg-gradient-to-r from-pitch-500 to-limepulse-400 transition-all duration-500"
                      style={{ width: `${winProb}%` }}
                    />
                  </div>
                </div>

                {insights?.aiExplanation && (
                  <div className="text-xs text-slate-300 bg-stadium-950/70 border border-stadium-800 p-2.5 rounded-lg">
                    <span className="text-limepulse-400 font-bold">AI Pulse: </span>
                    {insights.aiExplanation}
                  </div>
                )}
              </div>
            </div>
          </div>
        </motion.section>
      )}

      {/* INTERACTIVE COMMAND STRIP: QUICK PREDICT + STADIUM ROAR + ASK MATCH */}
      <section className="grid grid-cols-1 lg:grid-cols-3 gap-4">
        {/* Quick Over Prediction */}
        <div className="kb-card p-5 space-y-3 border-limepulse-400/25">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-white flex items-center gap-2 uppercase">
              <Sparkles className="w-4 h-4 text-limepulse-400" />
              Quick Predict • Over {nextOpenOver}
            </h3>
            <span className="text-[11px] font-mono text-limepulse-400">10 pts exact</span>
          </div>
          <p className="text-xs text-slate-400">Tap a run bucket to lock your prediction before Over {nextOpenOver} starts:</p>
          <div className="grid grid-cols-3 gap-2">
            {['0-5', '6-10', '11+'].map((b) => (
              <button
                key={b}
                onClick={() => handleQuickPredict(b)}
                className="py-2.5 px-2 rounded-lg bg-stadium-950 border border-stadium-700 hover:border-limepulse-400 hover:bg-limepulse-400/10 font-mono font-black text-xs text-white transition"
              >
                {b} Runs
              </button>
            ))}
          </div>
        </div>

        {/* Live Stadium Roar Bar */}
        <div className="kb-card p-5 space-y-3 border-orange-400/25">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-white flex items-center gap-2 uppercase">
              <Flame className="w-4 h-4 text-orange-400" />
              Stadium Roar Pulse
            </h3>
            <span className="font-mono font-black text-limepulse-400 text-sm">{reactions.roarPulsePercent}%</span>
          </div>
          <div className="w-full h-2.5 rounded-full bg-stadium-950 border border-stadium-800 overflow-hidden">
            <div
              className="h-full bg-gradient-to-r from-pitch-500 via-limepulse-400 to-amber-400 transition-all duration-300"
              style={{ width: `${reactions.roarPulsePercent}%` }}
            />
          </div>
          <div className="grid grid-cols-5 gap-1.5">
            {[
              { k: 'FIRE', label: 'Fire' },
              { k: 'SHOCK', label: 'Shock' },
              { k: 'HEART', label: 'Love' },
              { k: 'LAUGH', label: 'Haha' },
              { k: 'SLEEPY', label: 'Slow' },
            ].map((r) => (
              <button
                key={r.k}
                onClick={() => handleQuickReact(r.k)}
                className="py-1.5 px-1 rounded-lg bg-stadium-950 border border-stadium-800 hover:border-limepulse-400 text-[11px] font-bold text-slate-200 transition"
              >
                {r.label}
                <div className="font-mono text-[10px] text-limepulse-400">{reactions.counts?.[r.k] ?? 0}</div>
              </button>
            ))}
          </div>
        </div>

        {/* Quick Ask the Match AI */}
        <div className="kb-card p-5 space-y-3 border-cyan-400/25">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-white flex items-center gap-2 uppercase">
              <Bot className="w-4 h-4 text-cyan-400" />
              Ask the Match AI
            </h3>
            <Link to="/matches/demo/ask" className="text-xs text-cyan-400 hover:underline">Full Chat</Link>
          </div>
          <form onSubmit={handleQuickAsk} className="flex gap-2">
            <input
              type="text"
              value={quickQuestion}
              onChange={(e) => setQuickQuestion(e.target.value)}
              placeholder="Who is the highest scorer?"
              className="kb-input py-2 text-xs flex-1"
            />
            <button type="submit" disabled={askingAi} className="kb-btn-primary py-2 px-3">
              <Send className="w-3.5 h-3.5" />
            </button>
          </form>
          {quickAnswer ? (
            <p className="text-xs text-pitch-400 bg-stadium-950 p-2 rounded border border-stadium-800 line-clamp-2">
              {quickAnswer}
            </p>
          ) : (
            <div className="flex flex-wrap gap-1.5">
              {['Highest scorer?', 'Current RR?'].map((q) => (
                <button
                  key={q}
                  type="button"
                  onClick={() => setQuickQuestion(q)}
                  className="text-[10px] px-2 py-1 rounded bg-stadium-950 border border-stadium-800 text-slate-300 hover:border-cyan-400"
                >
                  {q}
                </button>
              ))}
            </div>
          )}
        </div>
      </section>

      {/* FILTERABLE MATCHES SHELF */}
      <section className="space-y-3">
        <div className="flex flex-wrap items-center justify-between gap-3">
          <div>
            <h2 className="text-base sm:text-lg font-black text-white uppercase">MATCHES &amp; 3D BROADCAST</h2>
            <p className="text-xs text-slate-400">Filter live, upcoming, and completed demo fixtures</p>
          </div>
          <div className="flex gap-1.5">
            {['ALL', 'LIVE', 'UPCOMING', 'COMPLETED'].map((f) => (
              <button
                key={f}
                onClick={() => setMatchFilter(f)}
                className={`px-3 py-1.5 rounded-lg text-xs font-bold transition ${
                  matchFilter === f
                    ? 'bg-limepulse-400 text-stadium-950'
                    : 'bg-stadium-900 text-slate-300 border border-stadium-700 hover:border-slate-500'
                }`}
              >
                {f}
              </button>
            ))}
          </div>
        </div>

        {loading ? (
          <CarouselSkeleton />
        ) : filteredMatches.length === 0 ? (
          matches.length > 0 ? (
            <EmptyState
              title={`No ${matchFilter} Matches Right Now`}
              description={`There are currently no matches in the ${matchFilter} category. Switch to ALL to view all fixtures or wait for the next live demo innings.`}
              action={
                <button onClick={() => setMatchFilter('ALL')} className="kb-btn-primary text-xs">
                  Show All Matches
                </button>
              }
            />
          ) : (
            <EmptyState
              title="No Matches Loaded"
              description="Could not load match fixtures from the backend."
              action={
                <button onClick={loadAll} className="kb-btn-primary text-xs">Retry Connection</button>
              }
            />
          )
        ) : (
          <div className="flex gap-4 overflow-x-auto no-scrollbar pb-2 snap-x snap-mandatory">
            {filteredMatches.map((m) => (
              <Link
                key={m.id}
                to={`/matches/${m.id}`}
                className="w-80 shrink-0 snap-start kb-card p-4 hover:border-limepulse-400 hover:-translate-y-1 transition-all duration-200 space-y-3"
              >
                <div className="flex items-center justify-between text-[11px] font-bold">
                  <span className={m.status === 'LIVE' ? 'text-rose-400 inline-flex items-center gap-1' : m.status === 'COMPLETED' ? 'text-pitch-400' : 'text-amber-300'}>
                    {m.status === 'LIVE' && <Radio className="w-3 h-3 animate-pulse" />}
                    {m.status}
                  </span>
                  {m.demo && <span className="px-2 py-0.5 rounded bg-limepulse-400/15 text-limepulse-400">DEMO</span>}
                </div>
                <div className="font-bold text-white text-sm line-clamp-1">{m.title}</div>
                <div className="flex items-center justify-between p-3 rounded-lg bg-stadium-950 border border-stadium-800">
                  <div className="flex items-center gap-2">
                    <TeamBadge code={m.team1.code} size="sm" />
                    <span className="text-xs font-bold text-white">{m.team1.shortName} v {m.team2.shortName}</span>
                    <TeamBadge code={m.team2.code} size="sm" />
                  </div>
                  <span className="font-mono font-black text-limepulse-400 text-xs">
                    {m.status === 'LIVE' && scoreboard && m.id === 'demo'
                      ? `${scoreboard.totalRuns}/${scoreboard.wickets} (${scoreboard.overs})`
                      : m.status === 'LIVE'
                      ? `${m.score}/${m.wickets} (${m.overs})`
                      : m.format}
                  </span>
                </div>
                <div className="text-[11px] text-slate-400 flex items-center justify-between">
                  <span className="truncate max-w-[190px]">{m.resultSummary || m.venue}</span>
                  <span className="text-limepulse-400 font-semibold shrink-0">Open →</span>
                </div>
              </Link>
            ))}
          </div>
        )}
      </section>

      <HorizontalShelf
        title="TRENDING PLAYERS"
        subtitle="Click any player to inspect live batting, bowling, and impact telemetry"
      >
        {loading ? (
          <CarouselSkeleton />
        ) : (
          players.map((p) => (
            <button
              key={p.id}
              onClick={() => setSelectedPlayerId(p.id)}
              className="w-64 shrink-0 snap-start kb-card p-4 text-left hover:border-limepulse-400 hover:-translate-y-1 transition-all duration-200 space-y-3"
            >
              <div className="flex items-center gap-3">
                <PlayerAvatar name={p.name} jerseyNumber={p.jerseyNumber} teamColor={p.teamColor} />
                <div className="min-w-0">
                  <div className="text-sm font-bold text-white truncate">{p.name}</div>
                  <div className="text-[11px] text-slate-400">{p.teamCode} • {p.role.replace('_', ' ')}</div>
                </div>
              </div>
              <div className="grid grid-cols-2 gap-2 text-xs bg-stadium-950/80 p-2.5 rounded-lg border border-stadium-800">
                <div>
                  <div className="text-[10px] text-slate-500 uppercase">Runs</div>
                  <div className="font-mono font-bold text-white">{p.runsScored} ({p.ballsFaced})</div>
                </div>
                <div>
                  <div className="text-[10px] text-slate-500 uppercase">Wickets</div>
                  <div className="font-mono font-bold text-pitch-400">{p.wicketsTaken}/{p.runsConceded}</div>
                </div>
              </div>
              <div className="flex items-center justify-between text-[11px]">
                <span className="text-slate-400">Impact Rating</span>
                <span className="font-mono font-black text-limepulse-400">{p.impactRating}</span>
              </div>
            </button>
          ))
        )}
      </HorizontalShelf>

      <HorizontalShelf
        title="MOST EXCITING MOMENTS"
        subtitle="Boundaries and wickets from persisted deliveries — click any moment to replay in Time Machine"
        actionLink="/matches/demo/timemachine"
        actionLabel="Open Time Machine"
      >
        {moments.length === 0 ? (
          <div className="kb-card p-5 w-full text-xs text-slate-400">
            Exciting moments (sixes, fours, wickets) will appear here as deliveries are bowled in the demo match.
          </div>
        ) : (
          moments.map((mom) => (
            <button
              key={mom.seqNo}
              onClick={() => navigate(`/matches/demo/timemachine?seq=${mom.seqNo}`)}
              className="w-72 shrink-0 snap-start kb-card p-4 text-left hover:border-limepulse-400 hover:-translate-y-1 transition-all duration-200 space-y-2"
            >
              <div className="flex items-center justify-between text-[11px] font-bold">
                <span className={`px-2 py-0.5 rounded ${
                  mom.type === 'WICKET'
                    ? 'bg-rose-500/20 text-rose-400'
                    : mom.type === 'SIX'
                    ? 'bg-limepulse-400/20 text-limepulse-400'
                    : 'bg-sky-500/20 text-sky-300'
                }`}>
                  {mom.type}
                </span>
                <span className="font-mono text-slate-400">Ov {mom.oversAtBall} • #{mom.seqNo}</span>
              </div>
              <div className="text-sm font-bold text-white line-clamp-1">{mom.title}</div>
              <p className="text-xs text-slate-400 line-clamp-2">{mom.description}</p>
              <div className="text-[11px] font-mono text-limepulse-400 pt-1 flex items-center justify-between">
                <span>Score: {mom.scoreAtBall}/{mom.wicketsAtBall}</span>
                <span>Replay Ball →</span>
              </div>
            </button>
          ))
        )}
      </HorizontalShelf>

      {/* COMMUNITY & INTELLIGENCE LOWER GRID */}
      <section className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="kb-card p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-white flex items-center gap-2">
              <Trophy className="w-4 h-4 text-amber-300" /> Top Predictors
            </h3>
            <Link to="/leaderboard" className="text-xs text-limepulse-400 hover:underline">All</Link>
          </div>
          {leaderboard.length === 0 ? (
            <p className="text-xs text-slate-400">Predict the next over to claim #1 on the leaderboard.</p>
          ) : (
            <div className="space-y-2">
              {leaderboard.map((e) => (
                <div key={e.userId} className="flex items-center justify-between text-xs p-2 rounded bg-stadium-950 border border-stadium-800">
                  <span className="font-semibold text-white">#{e.rank} {e.name}</span>
                  <span className="font-mono font-bold text-limepulse-400">{e.totalPoints} pts</span>
                </div>
              ))}
            </div>
          )}
        </div>

        <Link to="/matches/demo" className="kb-card p-5 space-y-2 hover:border-cyan-400/50 transition block">
          <h3 className="text-sm font-bold text-white flex items-center gap-2">
            <Box className="w-4 h-4 text-cyan-400" /> 3D Stadium &amp; CV Tracking
          </h3>
          <p className="text-xs text-slate-400">
            Open the 3D ARENA tab inside Match Centre for 6 broadcast camera angles and neon ball trajectory overlays.
          </p>
          <div className="text-xs font-bold text-cyan-400 pt-1 inline-flex items-center gap-1">
            Launch 3D Arena <ArrowRight className="w-3.5 h-3.5" />
          </div>
        </Link>

        <div className="kb-card p-5 space-y-3">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-bold text-white flex items-center gap-2">
              <Zap className="w-4 h-4 text-limepulse-400" /> Fan Commentary
            </h3>
            <Link to="/matches/demo/battle" className="text-xs text-limepulse-400 hover:underline">Battle</Link>
          </div>
          {fanComments.length === 0 ? (
            <p className="text-xs text-slate-400">No fan commentary yet. Write the top-voted call of the over!</p>
          ) : (
            <div className="space-y-2">
              {fanComments.slice(0, 2).map((c) => (
                <div key={c.id} className="text-xs p-2 rounded bg-stadium-950 border border-stadium-800">
                  <div className="font-bold text-limepulse-400">{c.userName} • {c.votesCount} votes</div>
                  <p className="text-slate-300 line-clamp-1">{c.text}</p>
                </div>
              ))}
            </div>
          )}
        </div>

        <Link to="/matches/demo/timemachine" className="kb-card p-5 space-y-2 hover:border-limepulse-400/50 transition block">
          <h3 className="text-sm font-bold text-white flex items-center gap-2">
            <Clock className="w-4 h-4 text-pitch-400" /> Match Time Machine
          </h3>
          <p className="text-xs text-slate-400">
            Scrub back to any ball sequence number to inspect exact historical score, wickets, and commentary.
          </p>
          <div className="text-xs font-bold text-limepulse-400 pt-1 inline-flex items-center gap-1">
            Open Time Machine <ArrowRight className="w-3.5 h-3.5" />
          </div>
        </Link>
      </section>

      <PlayerProfileModal playerId={selectedPlayerId} onClose={() => setSelectedPlayerId(null)} />
    </div>
  );
}
