import React, { useEffect, useState } from 'react';
import { motion, AnimatePresence } from 'framer-motion';
import { X, Award, Activity } from 'lucide-react';
import api from '../api/client';
import PlayerAvatar from './PlayerAvatar';
import TeamBadge from './TeamBadge';

export default function PlayerProfileModal({ playerId, onClose }) {
  const [player, setPlayer] = useState(null);
  const [loading, setLoading] = useState(false);

  useEffect(() => {
    if (!playerId) return;
    setLoading(true);
    api.get(`/players/${playerId}`)
      .then((r) => setPlayer(r.data))
      .catch(() => setPlayer(null))
      .finally(() => setLoading(false));
  }, [playerId]);

  if (!playerId) return null;

  return (
    <AnimatePresence>
      <div className="fixed inset-0 z-50 flex items-center justify-center p-4 bg-black/75 backdrop-blur-sm" onClick={onClose}>
        <motion.div
          initial={{ opacity: 0, scale: 0.95, y: 12 }}
          animate={{ opacity: 1, scale: 1, y: 0 }}
          exit={{ opacity: 0, scale: 0.95 }}
          onClick={(e) => e.stopPropagation()}
          className="w-full max-w-lg kb-card-elevated p-6 space-y-5 relative"
        >
          <button
            onClick={onClose}
            className="absolute top-4 right-4 p-1.5 rounded-lg bg-stadium-900 border border-stadium-700 text-slate-400 hover:text-white"
          >
            <X className="w-4 h-4" />
          </button>

          {loading || !player ? (
            <div className="py-10 text-center text-xs text-slate-400">
              {loading ? 'Loading player telemetry...' : 'Player data unavailable.'}
            </div>
          ) : (
            <>
              <div className="flex items-center gap-4">
                <PlayerAvatar
                  name={player.name}
                  jerseyNumber={player.jerseyNumber}
                  teamColor={player.teamColor}
                  size="lg"
                />
                <div>
                  <div className="flex items-center gap-2">
                    <TeamBadge code={player.teamCode} size="sm" />
                    <span className="text-xs font-bold text-limepulse-400 uppercase tracking-wider">
                      {player.teamName} • {player.role.replace('_', ' ')}
                    </span>
                  </div>
                  <h2 className="text-xl font-black text-white mt-1">{player.name}</h2>
                  <div className="text-xs text-slate-400 mt-0.5">
                    {player.battingStyle || 'Batter'} {player.bowlingStyle ? `• ${player.bowlingStyle}` : ''}
                  </div>
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div className="p-3.5 rounded-lg bg-stadium-950 border border-stadium-800 space-y-1">
                  <div className="text-[10px] uppercase font-bold text-slate-400 flex items-center gap-1">
                    <Activity className="w-3 h-3 text-limepulse-400" /> Batting Contribution
                  </div>
                  <div className="text-xl font-mono font-black text-white">
                    {player.runsScored} <span className="text-xs font-normal text-slate-400">({player.ballsFaced}b)</span>
                  </div>
                  <div className="text-[11px] font-mono text-slate-400">
                    4s: {player.fours} • 6s: {player.sixes} • SR: {player.strikeRate.toFixed(1)}
                  </div>
                </div>

                <div className="p-3.5 rounded-lg bg-stadium-950 border border-stadium-800 space-y-1">
                  <div className="text-[10px] uppercase font-bold text-slate-400 flex items-center gap-1">
                    <Award className="w-3 h-3 text-pitch-400" /> Bowling Contribution
                  </div>
                  <div className="text-xl font-mono font-black text-pitch-400">
                    {player.wicketsTaken}/{player.runsConceded} <span className="text-xs font-normal text-slate-400">({player.oversBowled} ov)</span>
                  </div>
                  <div className="text-[11px] font-mono text-slate-400">
                    Economy: {player.economy.toFixed(2)}
                  </div>
                </div>
              </div>

              <div className="p-3.5 rounded-lg bg-limepulse-400/10 border border-limepulse-400/30 flex items-center justify-between">
                <span className="text-xs font-bold text-white">Match Impact Rating</span>
                <span className="text-lg font-mono font-black text-limepulse-400">{player.impactRating}</span>
              </div>
            </>
          )}
        </motion.div>
      </div>
    </AnimatePresence>
  );
}
