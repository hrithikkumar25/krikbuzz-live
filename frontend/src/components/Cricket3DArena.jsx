import React, { useMemo, useRef, useState, useEffect, useCallback } from 'react';
import { Canvas, useFrame, useThree } from '@react-three/fiber';
import { Line, OrbitControls, Environment } from '@react-three/drei';
import * as THREE from 'three';
import { Camera, AlertTriangle, Activity } from 'lucide-react';
import RiggedAthleteSlot from './RiggedAthleteSlot';

const CAMERA_PRESETS = {
  BROADCAST: { label: 'Broadcast', pos: [14, 11, 22], target: [0, 0.8, 0] },
  SIDE: { label: 'Side Cam', pos: [22, 4.5, 0], target: [0, 0.8, 0] },
  BEHIND_BOWLER: { label: 'Behind Bowler', pos: [0, 3.2, -17], target: [0, 0.9, 9] },
  BEHIND_BATSMAN: { label: 'Behind Batsman', pos: [0, 2.8, 16], target: [0, 0.9, -9] },
  TRAJECTORY: { label: 'Ball Trajectory', pos: [-10, 7, 13], target: [0, 1.0, 2] },
  REPLAY: { label: 'Replay Cam', pos: [8, 5, -14], target: [0, 0.8, 4] },
};

function CameraRig({ presetKey }) {
  const { camera } = useThree();
  const controlsRef = useRef();
  const preset = CAMERA_PRESETS[presetKey] || CAMERA_PRESETS.BROADCAST;
  const targetPos = useMemo(() => new THREE.Vector3(...preset.pos), [preset]);
  const lookTarget = useMemo(() => new THREE.Vector3(...preset.target), [preset]);

  useFrame((_, delta) => {
    camera.position.lerp(targetPos, Math.min(1, delta * 3.5));
    if (controlsRef.current) {
      controlsRef.current.target.lerp(lookTarget, Math.min(1, delta * 4));
      controlsRef.current.update();
    }
  });

  return <OrbitControls ref={controlsRef} enableDamping dampingFactor={0.08} maxPolarAngle={Math.PI / 2.05} />;
}

function estimateTelemetry(delivery) {
  if (!delivery) {
    return {
      speedKmh: '138.4',
      shotLabel: 'Awaiting Delivery',
      landingZ: 5.5,
      landingX: 0.1,
      endPos: [0, 0.4, 9.5],
    };
  }
  const seed = Number(delivery.seqNo || 1);
  const speed = (132 + ((seed * 7) % 16) + ((seed % 9) * 0.1)).toFixed(1);
  const landingX = ((seed % 5) - 2) * 0.22;
  const landingZ = delivery.extraType === 'WIDE' ? 6.5 : 4.2 + (seed % 4) * 0.9;

  let shotLabel = 'Defensive Block';
  let endPos = [landingX * 3, 0.3, 12];
  if (delivery.wicket) {
    shotLabel = `Dismissal (${delivery.wicketType || 'OUT'})`;
    endPos = [0, 0.7, 10.1];
  } else if (delivery.six) {
    shotLabel = 'Lofted Six (Estimated Arc)';
    endPos = [((seed % 2 === 0 ? 1 : -1) * 18), 6.5, 28];
  } else if (delivery.four) {
    shotLabel = 'Cover Drive Boundary (Estimated)';
    endPos = [((seed % 2 === 0 ? 1 : -1) * 20), 0.2, 18];
  } else if (delivery.runsBatter > 0) {
    shotLabel = `${delivery.runsBatter}-Run Placement`;
    endPos = [((seed % 3) - 1) * 9, 0.2, 14];
  }

  return { speedKmh: speed, shotLabel, landingZ, landingX, endPos };
}

function StadiumGround() {
  return (
    <group>
      {/* Lush Turf Outfield */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} receiveShadow>
        <circleGeometry args={[52, 64]} />
        <meshStandardMaterial color="#0f4d28" roughness={0.92} metalness={0.02} />
      </mesh>

      {/* 30-Yard Inner Circle */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.01, 0]}>
        <ringGeometry args={[24.8, 25.0, 64]} />
        <meshBasicMaterial color="#cbd5e1" opacity={0.35} transparent />
      </mesh>

      {/* Boundary Rope & Advertising Ring */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.02, 0]}>
        <ringGeometry args={[46.5, 47.0, 64]} />
        <meshStandardMaterial color="#a3e635" emissive="#a3e635" emissiveIntensity={0.25} />
      </mesh>
      <mesh position={[0, 0.7, 0]}>
        <cylinderGeometry args={[49, 49, 1.4, 64, 1, true]} />
        <meshStandardMaterial color="#0f172a" roughness={0.7} side={THREE.DoubleSide} />
      </mesh>

      {/* Stadium Bowl Tier */}
      <mesh position={[0, 5.5, 0]}>
        <cylinderGeometry args={[58, 50, 10, 48, 1, true]} />
        <meshStandardMaterial color="#111827" roughness={0.85} side={THREE.DoubleSide} />
      </mesh>

      {/* 22-Yard Cricket Pitch */}
      <mesh rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.015, 0]} receiveShadow>
        <planeGeometry args={[3.05, 22.5]} />
        <meshStandardMaterial color="#b48a5a" roughness={0.95} metalness={0.0} />
      </mesh>

      {/* Crease Lines */}
      {[-8.8, 8.8, -10.06, 10.06].map((z, i) => (
        <mesh key={i} rotation={[-Math.PI / 2, 0, 0]} position={[0, 0.02, z]}>
          <planeGeometry args={[3.2, 0.06]} />
          <meshBasicMaterial color="#f8fafc" />
        </mesh>
      ))}

      {/* Stumps at Bowler & Striker Ends */}
      {[-10.06, 10.06].map((z, endIdx) => (
        <group key={endIdx} position={[0, 0, z]}>
          {[-0.11, 0, 0.11].map((x, sIdx) => (
            <mesh key={sIdx} position={[x, 0.36, 0]} castShadow>
              <cylinderGeometry args={[0.018, 0.018, 0.72, 12]} />
              <meshStandardMaterial color="#e2e8f0" roughness={0.35} />
            </mesh>
          ))}
        </group>
      ))}

      {/* 4 Stadium Floodlight Towers */}
      {[[-38, -38], [38, -38], [-38, 38], [38, 38]].map(([x, z], i) => (
        <group key={i} position={[x, 0, z]}>
          <mesh position={[0, 14, 0]}>
            <cylinderGeometry args={[0.35, 0.55, 28, 12]} />
            <meshStandardMaterial color="#334155" metalness={0.6} roughness={0.4} />
          </mesh>
          <mesh position={[0, 28, 0]}>
            <boxGeometry args={[4.5, 1.8, 0.6]} />
            <meshStandardMaterial color="#f8fafc" emissive="#e0f2fe" emissiveIntensity={2.2} />
          </mesh>
        </group>
      ))}
    </group>
  );
}

function CvAnalyticsOverlay({ delivery, recentDeliveries }) {
  const ballRef = useRef();
  const [progress, setProgress] = useState(0);
  const telemetry = useMemo(() => estimateTelemetry(delivery), [delivery]);

  const bowlingPoints = useMemo(() => {
    const curve = new THREE.QuadraticBezierCurve3(
      new THREE.Vector3(0.35, 2.05, -10.2),
      new THREE.Vector3(telemetry.landingX, 0.08, telemetry.landingZ),
      new THREE.Vector3(0, 0.65, 9.6)
    );
    return curve.getPoints(36);
  }, [telemetry]);

  const shotPoints = useMemo(() => {
    if (!delivery) return [];
    const curve = new THREE.QuadraticBezierCurve3(
      new THREE.Vector3(0, 0.65, 9.6),
      new THREE.Vector3(telemetry.endPos[0] * 0.5, delivery.six ? 8.5 : 1.5, (9.6 + telemetry.endPos[2]) * 0.5),
      new THREE.Vector3(...telemetry.endPos)
    );
    return curve.getPoints(36);
  }, [delivery, telemetry]);

  useEffect(() => {
    setProgress(0);
  }, [delivery?.seqNo]);

  useFrame((_, delta) => {
    setProgress((p) => (p < 1 ? Math.min(1, p + delta * 0.65) : 1));
    if (!ballRef.current) return;
    const allPts = shotPoints.length > 0 ? [...bowlingPoints, ...shotPoints] : bowlingPoints;
    const idx = Math.min(allPts.length - 1, Math.floor(progress * (allPts.length - 1)));
    const pt = allPts[idx];
    if (pt) {
      ballRef.current.position.copy(pt);
    }
  });

  return (
    <group>
      {/* Glowing Cyan Bowling Trajectory */}
      <Line points={bowlingPoints} color="#22D3EE" lineWidth={3} transparent opacity={0.9} />

      {/* Glowing Purple Shot Trajectory */}
      {shotPoints.length > 0 && (
        <Line points={shotPoints} color="#A855F7" lineWidth={3} transparent opacity={0.9} />
      )}

      {/* Animated Cricket Ball */}
      <mesh ref={ballRef} castShadow>
        <sphereGeometry args={[0.09, 16, 16]} />
        <meshStandardMaterial color="#ef4444" emissive="#22D3EE" emissiveIntensity={0.4} roughness={0.3} />
      </mesh>

      {/* Pitch Heatmap / Landing Zones */}
      {(recentDeliveries || []).slice(0, 12).map((d) => {
        const t = estimateTelemetry(d);
        const color = d.wicket ? '#f43f5e' : d.six || d.four ? '#a3e635' : '#22d3ee';
        return (
          <mesh key={d.seqNo} rotation={[-Math.PI / 2, 0, 0]} position={[t.landingX, 0.03, t.landingZ]}>
            <ringGeometry args={[0.12, 0.22, 20]} />
            <meshBasicMaterial color={color} transparent opacity={0.75} />
          </mesh>
        );
      })}
    </group>
  );
}

export default function Cricket3DArena({ delivery, recentDeliveries }) {
  const [cameraKey, setCameraKey] = useState('BROADCAST');
  const [assetStatus, setAssetStatus] = useState({ bowler: null, batsman: null, fielder: null });
  const telemetry = useMemo(() => estimateTelemetry(delivery), [delivery]);

  const handleAssetStatus = useCallback((role, loaded) => {
    setAssetStatus((prev) => ({ ...prev, [role]: loaded }));
  }, []);

  const missingAssets = Object.entries(assetStatus)
    .filter(([, loaded]) => loaded === false)
    .map(([role]) => `/models/${role}.glb`);

  return (
    <div className="kb-card-elevated overflow-hidden">
      {/* Top Broadcast Camera Bar */}
      <div className="px-4 py-2.5 bg-stadium-950/90 border-b border-stadium-800 flex flex-wrap items-center justify-between gap-2">
        <div className="flex items-center gap-2 text-xs font-bold text-white">
          <Camera className="w-4 h-4 text-cyan-400" />
          <span>3D BROADCAST + CV ANALYTICS</span>
          <span className="px-2 py-0.5 rounded bg-cyan-500/15 border border-cyan-500/30 text-cyan-300 text-[10px]">
            SIMULATED VISUAL ESTIMATES
          </span>
        </div>

        <div className="flex items-center gap-1 overflow-x-auto no-scrollbar">
          {Object.entries(CAMERA_PRESETS).map(([key, cfg]) => (
            <button
              key={key}
              onClick={() => setCameraKey(key)}
              className={`px-2.5 py-1 rounded text-[11px] font-semibold whitespace-nowrap transition ${
                cameraKey === key
                  ? 'bg-cyan-400 text-stadium-950 font-bold'
                  : 'bg-stadium-900 text-slate-300 border border-stadium-700 hover:border-cyan-400/50'
              }`}
            >
              {cfg.label}
            </button>
          ))}
        </div>
      </div>

      {/* 3D Canvas Stage */}
      <div className="relative h-[420px] sm:h-[480px] w-full bg-stadium-950">
        <Canvas shadows dpr={[1, 2]} camera={{ position: [14, 11, 22], fov: 45 }}>
          <color attach="background" args={['#04070f']} />
          <fog attach="fog" args={['#04070f', 45, 95]} />
          <ambientLight intensity={0.35} />
          <directionalLight
            position={[25, 32, 18]}
            intensity={1.6}
            castShadow
            shadow-mapSize-width={2048}
            shadow-mapSize-height={2048}
          />
          <pointLight position={[-25, 24, -25]} intensity={1.1} color="#a5f3fc" />

          <StadiumGround />
          <CvAnalyticsOverlay delivery={delivery} recentDeliveries={recentDeliveries} />

          {/* Rigged Photorealistic Athlete Slots (loads real .glb if present, never substitutes cartoons) */}
          <RiggedAthleteSlot
            role="bowler"
            modelUrl="/models/bowler.glb"
            position={[0.35, 0, -11.5]}
            delivery={delivery}
            onAssetStatus={handleAssetStatus}
          />
          <RiggedAthleteSlot
            role="batsman"
            modelUrl="/models/batsman.glb"
            position={[0, 0, 9.6]}
            rotation={[0, Math.PI, 0]}
            delivery={delivery}
            onAssetStatus={handleAssetStatus}
          />
          <RiggedAthleteSlot
            role="fielder"
            modelUrl="/models/fielder.glb"
            position={[14, 0, 14]}
            rotation={[0, -Math.PI * 0.75, 0]}
            delivery={delivery}
            onAssetStatus={handleAssetStatus}
          />

          <CameraRig presetKey={cameraKey} />
          <Environment preset="night" />
        </Canvas>

        {/* CV Telemetry HUD Overlay */}
        <div className="absolute top-3 left-3 p-3 rounded-xl bg-stadium-950/80 backdrop-blur-md border border-cyan-500/30 text-xs space-y-1 max-w-xs pointer-events-none">
          <div className="flex items-center gap-1.5 text-[10px] font-black uppercase tracking-wider text-cyan-400">
            <Activity className="w-3.5 h-3.5" /> Ball Tracking Overlay
          </div>
          <div className="font-mono text-white font-bold">
            Est. Speed: <span className="text-cyan-300">{telemetry.speedKmh} km/h</span>
          </div>
          <div className="text-[11px] text-purple-300 font-semibold">{telemetry.shotLabel}</div>
          {delivery && (
            <div className="text-[10px] text-slate-400 font-mono">
              Seq #{delivery.seqNo} • {delivery.oversAtBall} ov • {delivery.scoreAtBall}/{delivery.wicketsAtBall}
            </div>
          )}
        </div>

        {/* Honest Missing Photorealistic Athlete Asset Banner */}
        {missingAssets.length > 0 && (
          <div className="absolute bottom-3 left-3 right-3 sm:right-auto sm:max-w-lg p-3 rounded-xl bg-stadium-950/90 backdrop-blur-md border border-amber-400/40 text-xs flex items-start gap-2.5">
            <AlertTriangle className="w-4 h-4 text-amber-300 shrink-0 mt-0.5" />
            <div className="space-y-0.5">
              <div className="font-bold text-amber-200">
                Photorealistic Rigged Athlete `.glb` Assets Required
              </div>
              <p className="text-[11px] text-slate-300 leading-relaxed">
                Per quality rules, cartoon/low-poly substitutes are disabled. Place rigged photorealistic GLB models at{' '}
                <code className="text-cyan-300">{missingAssets.join(', ')}</code> in{' '}
                <code className="text-cyan-300">frontend/public/models/</code> to activate skeletal human animations.
              </p>
            </div>
          </div>
        )}
      </div>
    </div>
  );
}
