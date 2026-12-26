import React, { useEffect, useRef, useState } from 'react';
import { useFrame } from '@react-three/fiber';
import * as THREE from 'three';
import { GLTFLoader } from 'three/examples/jsm/loaders/GLTFLoader.js';

export function selectClipForDelivery(role, delivery) {
  if (!delivery) return role === 'bowler' ? 'IdleBowler' : 'BatterStance';
  if (role === 'bowler') return 'FastBowlRunup';
  if (role === 'fielder') return delivery.wicket ? 'FielderCatch' : 'FielderReady';
  if (delivery.wicket) return 'WicketDismissal';
  if (delivery.six) return 'SixLoft';
  if (delivery.four) return 'FrontFootCoverDrive';
  if (delivery.runsBatter >= 2) return 'PullShot';
  if (delivery.runsBatter === 1) return 'StraightDrive';
  return 'DefensiveBlock';
}

export default function RiggedAthleteSlot({
  modelUrl,
  role,
  position = [0, 0, 0],
  rotation = [0, 0, 0],
  delivery,
  onAssetStatus,
}) {
  const groupRef = useRef();
  const mixerRef = useRef(null);
  const actionsRef = useRef({});
  const [sceneObj, setSceneObj] = useState(null);

  useEffect(() => {
    let cancelled = false;
    const loader = new GLTFLoader();

    fetch(modelUrl, { method: 'HEAD' })
      .then((res) => {
        if (!res.ok || res.headers.get('content-type')?.includes('text/html')) {
          throw new Error('GLB asset not found');
        }
        loader.load(
          modelUrl,
          (gltf) => {
            if (cancelled) return;
            gltf.scene.traverse((child) => {
              if (child.isMesh) {
                child.castShadow = true;
                child.receiveShadow = true;
              }
            });
            const mixer = new THREE.AnimationMixer(gltf.scene);
            const map = {};
            gltf.animations.forEach((clip) => {
              map[clip.name] = mixer.clipAction(clip);
            });
            mixerRef.current = mixer;
            actionsRef.current = map;
            setSceneObj(gltf.scene);
            onAssetStatus?.(role, true);
          },
          undefined,
          () => {
            if (!cancelled) onAssetStatus?.(role, false);
          }
        );
      })
      .catch(() => {
        if (!cancelled) onAssetStatus?.(role, false);
      });

    return () => {
      cancelled = true;
      mixerRef.current?.stopAllAction();
    };
  }, [modelUrl, role, onAssetStatus]);

  useEffect(() => {
    if (!mixerRef.current) return;
    const clipName = selectClipForDelivery(role, delivery);
    const action = actionsRef.current[clipName] || Object.values(actionsRef.current)[0];
    if (action) {
      Object.values(actionsRef.current).forEach((a) => a !== action && a.fadeOut(0.2));
      action.reset().fadeIn(0.2).play();
    }
  }, [delivery?.seqNo, role]);

  useFrame((_, delta) => {
    mixerRef.current?.update(delta);
  });

  if (!sceneObj) return null;

  return (
    <group ref={groupRef} position={position} rotation={rotation}>
      <primitive object={sceneObj} />
    </group>
  );
}
