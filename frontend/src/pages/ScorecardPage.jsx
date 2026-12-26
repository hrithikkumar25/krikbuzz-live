import React, { useEffect, useState } from 'react';
import { useParams } from 'react-router-dom';
import api from '../api/client';
import { useMatchData } from '../hooks/useMatchData';
import ScoreboardBanner from '../components/ScoreboardBanner';
import PlayerProfileModal from '../components/PlayerProfileModal';

export default function ScorecardPage() {
  const { id = 'demo' } = useParams();
  const { scoreboard, connected } = useMatchData(id);
  const [scorecard, setScorecard] = useState(null);
  const [selectedPlayerId, setSelectedPlayerId] = useState(null);

  useEffect(() => {
    api.get(`/matches/${id}/scorecard`).then((r) => setScorecard(r.data)).catch(() => {});
  }, [id, scoreboard?.latestSeqNo]);

  return (
    <div>
      <ScoreboardBanner matchId={id} scoreboard={scoreboard} connected={connected} />

      <div className="space-y-6">
        {(scorecard?.innings || []).map((inn) => (
          <div key={inn.inningsNumber} className="kb-card overflow-hidden">
            <div className="px-5 py-3 bg-stadium-800 border-b border-stadium-700 flex items-center justify-between">
              <h2 className="text-sm font-bold text-white">
                Innings {inn.inningsNumber}: {inn.battingTeamName} ({inn.battingTeamCode})
              </h2>
              <span className="font-mono font-bold text-limepulse-400">
                {inn.totalRuns}/{inn.wickets} ({inn.overs} ov, RR {inn.runRate.toFixed(2)})
              </span>
            </div>

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-stadium-950 text-slate-400 uppercase">
                  <tr>
                    <th className="px-4 py-2.5">Batter</th>
                    <th className="px-4 py-2.5">Status</th>
                    <th className="px-4 py-2.5 text-right">R</th>
                    <th className="px-4 py-2.5 text-right">B</th>
                    <th className="px-4 py-2.5 text-right">4s</th>
                    <th className="px-4 py-2.5 text-right">6s</th>
                    <th className="px-4 py-2.5 text-right">SR</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stadium-800">
                  {inn.batting.map((b) => (
                    <tr key={b.playerId} className="hover:bg-stadium-800/40">
                      <td className="px-4 py-2.5 font-semibold">
                        <button onClick={() => setSelectedPlayerId(b.playerId)} className="text-white hover:text-limepulse-400 hover:underline">
                          {b.name}
                        </button>
                      </td>
                      <td className="px-4 py-2.5 text-slate-400">{b.dismissal}</td>
                      <td className="px-4 py-2.5 text-right font-mono font-bold text-white">{b.runs}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{b.balls}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{b.fours}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{b.sixes}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-limepulse-400">{b.strikeRate.toFixed(1)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            <div className="px-4 py-2.5 bg-stadium-950/70 border-y border-stadium-800 text-xs text-slate-300 font-mono">
              Extras: {inn.extras} (Wd {inn.wides}, Nb {inn.noBalls}, B {inn.byes}, Lb {inn.legByes})
            </div>

            {inn.fallOfWickets?.length > 0 && (
              <div className="px-4 py-3 bg-stadium-950/50 border-b border-stadium-800 text-xs">
                <div className="font-bold text-slate-300 mb-1.5">Fall of Wickets</div>
                <div className="flex flex-wrap gap-2">
                  {inn.fallOfWickets.map((f) => (
                    <span key={f.seqNo} className="px-2.5 py-1 rounded bg-stadium-900 border border-stadium-700 font-mono text-[11px] text-slate-200">
                      {f.score}-{f.wicketNumber} ({f.playerName}, {f.overs} ov)
                    </span>
                  ))}
                </div>
              </div>
            )}

            <div className="overflow-x-auto">
              <table className="w-full text-left text-xs">
                <thead className="bg-stadium-950 text-slate-400 uppercase">
                  <tr>
                    <th className="px-4 py-2.5">Bowler</th>
                    <th className="px-4 py-2.5 text-right">O</th>
                    <th className="px-4 py-2.5 text-right">M</th>
                    <th className="px-4 py-2.5 text-right">R</th>
                    <th className="px-4 py-2.5 text-right">W</th>
                    <th className="px-4 py-2.5 text-right">Econ</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-stadium-800">
                  {inn.bowling.map((bw) => (
                    <tr key={bw.playerId} className="hover:bg-stadium-800/40">
                      <td className="px-4 py-2.5 font-semibold">
                        <button onClick={() => setSelectedPlayerId(bw.playerId)} className="text-white hover:text-limepulse-400 hover:underline">
                          {bw.name}
                        </button>
                      </td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{bw.overs}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{bw.maidens}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{bw.runs}</td>
                      <td className="px-4 py-2.5 text-right font-mono font-bold text-limepulse-400">{bw.wickets}</td>
                      <td className="px-4 py-2.5 text-right font-mono text-slate-300">{bw.economy.toFixed(2)}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          </div>
        ))}
      </div>

      <PlayerProfileModal playerId={selectedPlayerId} onClose={() => setSelectedPlayerId(null)} />
    </div>
  );
}
