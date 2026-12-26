import { useState, useEffect, useCallback } from 'react';
import api from '../api/client';
import { useMatchWebSocket } from './useMatchWebSocket';

export function useMatchData(matchId = 'demo') {
  const [scoreboard, setScoreboard] = useState(null);
  const [deliveries, setDeliveries] = useState([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState(null);

  const fetchInitial = useCallback(async () => {
    try {
      setLoading(true);
      const [sbRes, ballsRes] = await Promise.all([
        api.get(`/matches/${matchId}/scoreboard`),
        api.get(`/matches/${matchId}/balls?since=0`),
      ]);
      setScoreboard(sbRes.data);
      setDeliveries((ballsRes.data.balls || []).slice().reverse());
      setError(null);
    } catch (err) {
      setError(err.response?.data?.message || 'Failed to load match data');
    } finally {
      setLoading(false);
    }
  }, [matchId]);

  useEffect(() => {
    fetchInitial();
  }, [fetchInitial]);

  const { connected } = useMatchWebSocket(matchId, {
    onBall: (event) => {
      if (event.scoreboard) {
        setScoreboard(event.scoreboard);
      } else {
        api.get(`/matches/${matchId}/scoreboard`).then((r) => setScoreboard(r.data)).catch(() => {});
      }
      if (event.delivery) {
        setDeliveries((prev) => {
          if (prev.some((d) => d.seqNo === event.delivery.seqNo)) {
            return prev;
          }
          return [event.delivery, ...prev];
        });
      }
    },
    onAiCommentary: (event) => {
      setDeliveries((prev) =>
        prev.map((d) => (d.seqNo === event.seqNo ? { ...d, aiCommentary: event.text } : d))
      );
    },
    onMatchReset: (event) => {
      setDeliveries([]);
      if (event.scoreboard) {
        setScoreboard(event.scoreboard);
      }
    },
  });

  return { scoreboard, deliveries, loading, error, connected, refresh: fetchInitial };
}
