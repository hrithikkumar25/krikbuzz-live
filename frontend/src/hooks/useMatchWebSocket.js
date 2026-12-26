import { useEffect, useRef, useState } from 'react';
import { getWsUrl } from '../api/client';

export function useMatchWebSocket(matchId, { onBall, onAiCommentary, onChat, onReaction, onPredictionSettled, onCommentaryEvent, onMatchReset } = {}) {
  const [connected, setConnected] = useState(false);
  const lastSeqRef = useRef(0);
  const seenSeqsRef = useRef(new Set());
  const callbacksRef = useRef({ onBall, onAiCommentary, onChat, onReaction, onPredictionSettled, onCommentaryEvent, onMatchReset });

  useEffect(() => {
    callbacksRef.current = { onBall, onAiCommentary, onChat, onReaction, onPredictionSettled, onCommentaryEvent, onMatchReset };
  });

  useEffect(() => {
    seenSeqsRef.current = new Set();
    lastSeqRef.current = 0;
    let ws = null;
    let retryTimer = null;
    let unmounted = false;
    let attempt = 0;

    const connect = () => {
      if (unmounted) return;
      const url = getWsUrl(matchId, lastSeqRef.current);
      ws = new WebSocket(url);

      ws.onopen = () => {
        if (!unmounted) {
          setConnected(true);
          attempt = 0;
        }
      };

      ws.onmessage = (event) => {
        try {
          const data = JSON.parse(event.data);
          if (data.type === 'ball' && data.delivery) {
            const seq = Number(data.seq ?? data.seqNo ?? data.delivery.seqNo);
            if (seenSeqsRef.current.has(seq)) {
              return;
            }
            seenSeqsRef.current.add(seq);
            if (seq > lastSeqRef.current) {
              lastSeqRef.current = seq;
            }
            callbacksRef.current.onBall?.(data);
          } else if (data.type === 'AI_COMMENTARY') {
            callbacksRef.current.onAiCommentary?.(data);
          } else if (data.type === 'CHAT') {
            callbacksRef.current.onChat?.(data);
          } else if (data.type === 'REACTION') {
            callbacksRef.current.onReaction?.(data);
          } else if (data.type === 'PREDICTION_SETTLED') {
            callbacksRef.current.onPredictionSettled?.(data);
          } else if (data.type === 'FAN_COMMENTARY' || data.type === 'COMMENTARY_VOTE') {
            callbacksRef.current.onCommentaryEvent?.(data);
          } else if (data.type === 'MATCH_RESET') {
            callbacksRef.current.onMatchReset?.(data);
          }
        } catch {
          // ignore malformed payload
        }
      };

      ws.onclose = () => {
        if (unmounted) return;
        setConnected(false);
        const delay = Math.min(8000, 1000 * Math.pow(1.5, attempt));
        attempt += 1;
        retryTimer = setTimeout(connect, delay);
      };

      ws.onerror = () => {
        ws?.close();
      };
    };

    connect();

    return () => {
      unmounted = true;
      if (retryTimer) clearTimeout(retryTimer);
      ws?.close();
    };
  }, [matchId]);

  return { connected };
}
