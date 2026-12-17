import React, { useEffect, useRef, useState } from 'react';
import * as THREE from 'three';
import { Recycle } from 'lucide-react';
import { usePrefersReducedMotion } from './MotionPrimitives';

const StaticCircularFallback: React.FC = () => (
  <div className="relative flex h-full w-full items-center justify-center">
    <div className="absolute h-56 w-56 rounded-full bg-emerald-400/20 blur-3xl" />
    <div className="glass-panel relative flex h-56 w-56 flex-col items-center justify-center rounded-full border border-forest-200/80 p-6 text-center">
      <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-forest-700 text-white shadow-lg shadow-forest-900/20">
        <Recycle className="h-9 w-9" />
      </div>
      <p className="mt-4 text-sm font-bold text-forest-900">Closed-Loop Recovery</p>
      <p className="mt-1 text-xs text-slate-600">Material Owners &rarr; Collectors &rarr; Processors</p>
    </div>
  </div>
);

export const CircularEconomy3D: React.FC = () => {
  const containerRef = useRef<HTMLDivElement | null>(null);
  const reducedMotion = usePrefersReducedMotion();
  const [webglUnavailable, setWebglUnavailable] = useState(false);

  useEffect(() => {
    const container = containerRef.current;
    const isJsdom = typeof navigator !== 'undefined' && navigator.userAgent.includes('jsdom');
    if (!container || reducedMotion) return;
    if (isJsdom) {
      setWebglUnavailable(true);
      return;
    }

    let renderer: THREE.WebGLRenderer;
    try {
      renderer = new THREE.WebGLRenderer({ alpha: true, antialias: true, powerPreference: 'high-performance' });
    } catch {
      setWebglUnavailable(true);
      return;
    }

    const width = container.clientWidth || 380;
    const height = container.clientHeight || 360;
    renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 2));
    renderer.setSize(width, height);
    container.innerHTML = '';
    container.appendChild(renderer.domElement);

    const scene = new THREE.Scene();
    const camera = new THREE.PerspectiveCamera(42, width / height, 0.1, 100);
    camera.position.set(0, 0.2, 6.2);

    // Lighting for depth and emerald reflections
    const ambient = new THREE.AmbientLight(0xd5ebdd, 1.15);
    scene.add(ambient);

    const keyLight = new THREE.DirectionalLight(0x10b981, 2.4);
    keyLight.position.set(4, 5, 5);
    scene.add(keyLight);

    const rimLight = new THREE.PointLight(0x4a9e71, 3.2, 18);
    rimLight.position.set(-4, -3, 3);
    scene.add(rimLight);

    const rootGroup = new THREE.Group();
    scene.add(rootGroup);

    // Core faceted eco-crystal (Icosahedron)
    const coreGeo = new THREE.IcosahedronGeometry(1.28, 1);
    const coreMat = new THREE.MeshPhysicalMaterial({
      color: 0x165235,
      emissive: 0x0b3b24,
      emissiveIntensity: 0.45,
      roughness: 0.18,
      metalness: 0.15,
      clearcoat: 0.9,
      clearcoatRoughness: 0.12,
      flatShading: true,
    });
    const coreMesh = new THREE.Mesh(coreGeo, coreMat);
    rootGroup.add(coreMesh);

    // Wireframe lattice around core
    const wireGeo = new THREE.IcosahedronGeometry(1.42, 1);
    const wireMat = new THREE.MeshBasicMaterial({
      color: 0x34d399,
      wireframe: true,
      transparent: true,
      opacity: 0.28,
    });
    const wireMesh = new THREE.Mesh(wireGeo, wireMat);
    rootGroup.add(wireMesh);

    // Two intersecting orbital circular-economy rings
    const ringGeo1 = new THREE.TorusGeometry(2.05, 0.032, 16, 96);
    const ringMat1 = new THREE.MeshStandardMaterial({
      color: 0x10b981,
      emissive: 0x059669,
      emissiveIntensity: 0.5,
      roughness: 0.25,
      metalness: 0.6,
    });
    const ring1 = new THREE.Mesh(ringGeo1, ringMat1);
    ring1.rotation.x = Math.PI / 2.6;
    ring1.rotation.y = 0.25;
    rootGroup.add(ring1);

    const ringGeo2 = new THREE.TorusGeometry(2.35, 0.02, 16, 96);
    const ringMat2 = new THREE.MeshStandardMaterial({
      color: 0x7bbd98,
      roughness: 0.3,
      metalness: 0.5,
      transparent: true,
      opacity: 0.65,
    });
    const ring2 = new THREE.Mesh(ringGeo2, ringMat2);
    ring2.rotation.x = -Math.PI / 3.2;
    ring2.rotation.z = 0.45;
    rootGroup.add(ring2);

    // Orbiting material recovery nodes
    const nodeGeo = new THREE.OctahedronGeometry(0.14, 0);
    const nodeMat = new THREE.MeshStandardMaterial({
      color: 0x6ee7b7,
      emissive: 0x10b981,
      emissiveIntensity: 0.7,
      roughness: 0.2,
    });
    const nodes: Array<{ mesh: THREE.Mesh; angle: number; speed: number; radius: number; tilt: number }> = [];
    for (let i = 0; i < 6; i++) {
      const mesh = new THREE.Mesh(nodeGeo, nodeMat);
      rootGroup.add(mesh);
      nodes.push({
        mesh,
        angle: (i / 6) * Math.PI * 2,
        speed: 0.006 + (i % 3) * 0.002,
        radius: i % 2 === 0 ? 2.05 : 2.35,
        tilt: i % 2 === 0 ? 0.55 : -0.65,
      });
    }

    let targetRotX = 0;
    let targetRotY = 0;
    const onPointerMove = (e: MouseEvent) => {
      const rect = container.getBoundingClientRect();
      const nx = ((e.clientX - rect.left) / Math.max(1, rect.width)) * 2 - 1;
      const ny = ((e.clientY - rect.top) / Math.max(1, rect.height)) * 2 - 1;
      targetRotY = nx * 0.38;
      targetRotX = ny * 0.28;
    };

    const onResize = () => {
      if (!container) return;
      const w = container.clientWidth || 380;
      const h = container.clientHeight || 360;
      camera.aspect = w / h;
      camera.updateProjectionMatrix();
      renderer.setSize(w, h);
    };

    let isVisible = true;
    const observer =
      typeof IntersectionObserver !== 'undefined'
        ? new IntersectionObserver(([entry]) => {
            isVisible = entry.isIntersecting;
          })
        : null;
    observer?.observe(container);

    window.addEventListener('mousemove', onPointerMove, { passive: true });
    window.addEventListener('resize', onResize);

    let animId = 0;
    let t = 0;
    const animate = () => {
      animId = requestAnimationFrame(animate);
      if (!isVisible) return;
      t += 0.012;

      coreMesh.rotation.y += 0.005;
      coreMesh.rotation.x = Math.sin(t * 0.6) * 0.16;
      wireMesh.rotation.y -= 0.0035;
      wireMesh.rotation.z += 0.002;
      ring1.rotation.z += 0.004;
      ring2.rotation.z -= 0.003;

      rootGroup.position.y = Math.sin(t * 1.1) * 0.1;
      rootGroup.rotation.y += (targetRotY - rootGroup.rotation.y) * 0.06;
      rootGroup.rotation.x += (targetRotX - rootGroup.rotation.x) * 0.06;

      for (const n of nodes) {
        n.angle += n.speed;
        n.mesh.position.set(
          Math.cos(n.angle) * n.radius,
          Math.sin(n.angle) * Math.sin(n.tilt) * n.radius * 0.7,
          Math.sin(n.angle) * Math.cos(n.tilt) * n.radius
        );
        n.mesh.rotation.y += 0.03;
      }

      renderer.render(scene, camera);
    };
    animate();

    return () => {
      cancelAnimationFrame(animId);
      observer?.disconnect();
      window.removeEventListener('mousemove', onPointerMove);
      window.removeEventListener('resize', onResize);
      coreGeo.dispose();
      coreMat.dispose();
      wireGeo.dispose();
      wireMat.dispose();
      ringGeo1.dispose();
      ringMat1.dispose();
      ringGeo2.dispose();
      ringMat2.dispose();
      nodeGeo.dispose();
      nodeMat.dispose();
      renderer.dispose();
      if (renderer.domElement.parentNode === container) {
        container.removeChild(renderer.domElement);
      }
    };
  }, [reducedMotion]);

  if (reducedMotion || webglUnavailable) {
    return <StaticCircularFallback />;
  }

  return (
    <div className="relative h-[320px] sm:h-[380px] w-full flex items-center justify-center">
      <div className="pointer-events-none absolute h-64 w-64 rounded-full bg-emerald-400/20 blur-3xl animate-pulse-soft" />
      <div ref={containerRef} className="h-full w-full" aria-label="Interactive 3D circular economy visual" />
      <div className="pointer-events-none absolute bottom-3 left-1/2 -translate-x-1/2 glass-panel px-3.5 py-1.5 text-[11px] font-semibold text-forest-800 whitespace-nowrap">
        Interactive 3D Circular Recovery Loop
      </div>
    </div>
  );
};

export default CircularEconomy3D;
