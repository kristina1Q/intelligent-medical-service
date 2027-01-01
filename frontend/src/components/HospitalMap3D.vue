<template>
  <div class="map3d-wrap">
    <div ref="canvasHost" class="three-host"></div>

    <div class="hud-top-left">
      <div class="hud-badge">
        <span class="hud-title">3D 立体实景导航</span>
        <span class="key-pill"><kbd>左键拖动</kbd> 旋转视角</span>
        <span class="key-pill"><kbd>中键按住</kbd> 整体移动</span>
        <span class="key-pill"><kbd>滚轮</kbd> 缩放远近</span>
      </div>
      <div class="floor-controls">
        <button :class="['hud-btn', { active: activeFloor === 0 }]" @click="activeFloor = 0">全部 3 层</button>
        <button :class="['hud-btn', { active: activeFloor === 1 }]" @click="activeFloor = 1">1F 大厅/药房</button>
        <button :class="['hud-btn', { active: activeFloor === 2 }]" @click="activeFloor = 2">2F 内科诊区</button>
        <button :class="['hud-btn', { active: activeFloor === 3 }]" @click="activeFloor = 3">3F 外科/专科</button>
        <button :class="['hud-btn', { active: exploded }]" @click="exploded = !exploded">
          {{ exploded ? '收拢楼层' : '展开楼层间距' }}
        </button>
        <button class="hud-btn" @click="resetCamera">重置视角</button>
      </div>
    </div>

    <div class="hud-legend">
      <span><i class="lg-dot" style="background:#10b981"></i> 空闲医师诊室</span>
      <span><i class="lg-dot" style="background:#f59e0b"></i> 忙碌医师诊室</span>
      <span><i class="lg-dot" style="background:#00e5ff"></i> 实时规划路线</span>
      <span><i class="lg-dot" style="background:#6366f1"></i> 跨楼层主电梯</span>
    </div>
  </div>
</template>

<script setup>
import { onBeforeUnmount, onMounted, ref, watch } from 'vue'
import * as THREE from 'three'
import { OrbitControls } from 'three/examples/jsm/controls/OrbitControls.js'

const props = defineProps({
  mapData: { type: Object, default: null },
  doctors: { type: Array, default: () => [] },
  recommendedIds: { type: Array, default: () => [] },
  routePlan: { type: Object, default: null }
})

const emit = defineEmits(['room-click'])

const canvasHost = ref(null)
const activeFloor = ref(0) // 0 = all floors, 1/2/3 = specific floor
const exploded = ref(true)

let scene, camera, renderer, controls, animFrameId
let buildingGroup, routeGroup
let clickableMeshes = []
let travelerMesh = null
let routePoints = []
let routeProgress = 0
let pulseMeshes = []
let resizeObserver = null

const raycaster = new THREE.Raycaster()
const pointer = new THREE.Vector2()

function floorHeightOffset(floor) {
  const step = exploded.value ? 7.8 : 5.5
  return (floor - 1) * step
}

function createTextSprite(text, bgColor = 'rgba(15, 23, 42, 0.85)', textColor = '#ffffff', scaleX = 5.4) {
  const canvas = document.createElement('canvas')
  canvas.width = 360
  canvas.height = 96
  const ctx = canvas.getContext('2d')

  ctx.fillStyle = bgColor
  roundRect(ctx, 8, 12, 344, 72, 18)
  ctx.fill()

  ctx.strokeStyle = 'rgba(255,255,255,0.28)'
  ctx.lineWidth = 2.5
  ctx.stroke()

  ctx.font = 'bold 28px "Microsoft YaHei", "PingFang SC", sans-serif'
  ctx.fillStyle = textColor
  ctx.textAlign = 'center'
  ctx.textBaseline = 'middle'
  ctx.fillText(text, 180, 49)

  const texture = new THREE.CanvasTexture(canvas)
  texture.needsUpdate = true
  const mat = new THREE.SpriteMaterial({ map: texture, transparent: true, depthTest: false })
  const sprite = new THREE.Sprite(mat)
  sprite.scale.set(scaleX, scaleX * (96 / 360), 1)
  sprite.renderOrder = 20
  return sprite
}

function roundRect(ctx, x, y, w, h, r) {
  ctx.beginPath()
  ctx.moveTo(x + r, y)
  ctx.lineTo(x + w - r, y)
  ctx.quadraticCurveTo(x + w, y, x + w, y + r)
  ctx.lineTo(x + w, y + h - r)
  ctx.quadraticCurveTo(x + w, y + h, x + w - r, y + h)
  ctx.lineTo(x + r, y + h)
  ctx.quadraticCurveTo(x, y + h, x, y + h - r)
  ctx.lineTo(x, y + r)
  ctx.quadraticCurveTo(x, y, x + r, y)
  ctx.closePath()
}

function initScene() {
  const host = canvasHost.value
  if (!host) return
  const width = host.clientWidth || 720
  const height = host.clientHeight || 520

  scene = new THREE.Scene()
  scene.background = new THREE.Color('#0b1324')

  camera = new THREE.PerspectiveCamera(44, width / height, 0.1, 300)
  camera.position.set(24, 26, 33)

  renderer = new THREE.WebGLRenderer({ antialias: true, alpha: false })
  renderer.setPixelRatio(Math.min(window.devicePixelRatio, 2))
  renderer.setSize(width, height)
  renderer.shadowMap.enabled = true
  renderer.shadowMap.type = THREE.PCFSoftShadowMap
  host.innerHTML = ''
  host.appendChild(renderer.domElement)

  controls = new OrbitControls(camera, renderer.domElement)
  controls.enableDamping = true
  controls.dampingFactor = 0.07
  controls.enablePan = true
  controls.screenSpacePanning = true
  controls.mouseButtons = {
    LEFT: THREE.MOUSE.ROTATE,
    MIDDLE: THREE.MOUSE.PAN,
    RIGHT: THREE.MOUSE.PAN
  }
  controls.maxPolarAngle = Math.PI / 2 - 0.04
  controls.minDistance = 12
  controls.maxDistance = 85
  controls.target.set(0, 6.5, 0)

  // Lighting
  const ambient = new THREE.AmbientLight('#dbeafe', 0.85)
  scene.add(ambient)

  const dirLight = new THREE.DirectionalLight('#ffffff', 1.15)
  dirLight.position.set(25, 45, 22)
  dirLight.castShadow = true
  scene.add(dirLight)

  const rimLight = new THREE.DirectionalLight('#38bdf8', 0.45)
  rimLight.position.set(-28, 18, -20)
  scene.add(rimLight)

  // Ground reference grid
  const grid = new THREE.GridHelper(64, 32, '#1e3a5f', '#132238')
  grid.position.y = -0.35
  scene.add(grid)

  buildingGroup = new THREE.Group()
  routeGroup = new THREE.Group()
  scene.add(buildingGroup)
  scene.add(routeGroup)

  renderer.domElement.addEventListener('pointerdown', onCanvasPointerDown)
  renderer.domElement.addEventListener('mousedown', preventMiddleAutoscroll)
  renderer.domElement.addEventListener('auxclick', preventMiddleAutoscroll)

  rebuildBuilding()
  rebuildRoute()
  animate()

  resizeObserver = new ResizeObserver(() => {
    if (!host || !renderer || !camera) return
    const w = host.clientWidth
    const h = host.clientHeight
    if (w > 0 && h > 0) {
      camera.aspect = w / h
      camera.updateProjectionMatrix()
      renderer.setSize(w, h)
    }
  })
  resizeObserver.observe(host)
}

function preventMiddleAutoscroll(e) {
  if (e.button === 1) {
    e.preventDefault()
  }
}

let pointerDownPos = { x: 0, y: 0 }
function onCanvasPointerDown(e) {
  if (e.button !== 0) return
  pointerDownPos = { x: e.clientX, y: e.clientY }
  const onUp = (upEvent) => {
    renderer.domElement.removeEventListener('pointerup', onUp)
    if (Math.hypot(upEvent.clientX - pointerDownPos.x, upEvent.clientY - pointerDownPos.y) > 6) {
      return
    }
    const rect = renderer.domElement.getBoundingClientRect()
    pointer.x = ((upEvent.clientX - rect.left) / rect.width) * 2 - 1
    pointer.y = -((upEvent.clientY - rect.top) / rect.height) * 2 + 1
    raycaster.setFromCamera(pointer, camera)
    const hits = raycaster.intersectObjects(clickableMeshes, false)
    if (hits.length > 0 && hits[0].object.userData?.node) {
      emit('room-click', hits[0].object.userData.node)
    }
  }
  renderer.domElement.addEventListener('pointerup', onUp)
}

function clearGroup(grp) {
  if (!grp) return
  while (grp.children.length > 0) {
    const child = grp.children[0]
    grp.remove(child)
    if (child.geometry) child.geometry.dispose()
    if (child.material) {
      if (Array.isArray(child.material)) child.material.forEach((m) => m.dispose())
      else child.material.dispose()
    }
  }
}

function rebuildBuilding() {
  if (!buildingGroup || !props.mapData?.nodes) return
  clearGroup(buildingGroup)
  clickableMeshes = []
  pulseMeshes = []

  const docByNode = {}
  for (const d of props.doctors || []) {
    docByNode[d.nodeId] = d
  }

  const floors = [1, 2, 3]
  for (const f of floors) {
    if (activeFloor.value !== 0 && activeFloor.value !== f) continue
    const yBase = floorHeightOffset(f)

    // Translucent floor slab
    const slabGeo = new THREE.BoxGeometry(39.5, 0.28, 22.8)
    const slabMat = new THREE.MeshStandardMaterial({
      color: f === 1 ? '#1e293b' : '#16243a',
      transparent: true,
      opacity: activeFloor.value === 0 ? 0.78 : 0.94,
      roughness: 0.65,
      metalness: 0.1
    })
    const slab = new THREE.Mesh(slabGeo, slabMat)
    slab.position.set(0, yBase - 0.14, 0.5)
    buildingGroup.add(slab)

    // Slab edge outline
    const edgesGeo = new THREE.EdgesGeometry(slabGeo)
    const edgesLine = new THREE.LineSegments(
      edgesGeo,
      new THREE.LineBasicMaterial({ color: '#38bdf8', transparent: true, opacity: 0.45 })
    )
    edgesLine.position.copy(slab.position)
    buildingGroup.add(edgesLine)

    // Central corridor carpet strip
    const corrGeo = new THREE.BoxGeometry(35.5, 0.06, 4.4)
    const corrMat = new THREE.MeshStandardMaterial({ color: '#263852', roughness: 0.8 })
    const corr = new THREE.Mesh(corrGeo, corrMat)
    corr.position.set(0.5, yBase + 0.04, 0)
    buildingGroup.add(corr)

    // Floor label on left wing
    const floorTag = createTextSprite(`${f}F`, 'rgba(13, 148, 136, 0.92)', '#ffffff', 2.8)
    floorTag.position.set(-21.6, yBase + 1.4, 0)
    buildingGroup.add(floorTag)
  }

  // Vertical glass elevator shaft connecting all visible floors
  if (activeFloor.value === 0) {
    const shaftHeight = floorHeightOffset(3) + 2.8
    const shaftGeo = new THREE.BoxGeometry(4.2, shaftHeight, 4.2)
    const shaftMat = new THREE.MeshPhysicalMaterial({
      color: '#6366f1',
      transparent: true,
      opacity: 0.18,
      roughness: 0.2
    })
    const shaft = new THREE.Mesh(shaftGeo, shaftMat)
    shaft.position.set(0, shaftHeight / 2, -6.5)
    buildingGroup.add(shaft)
  }

  // Render rooms
  for (const node of props.mapData.nodes) {
    if (node.nodeType === 'CORRIDOR') continue
    if (activeFloor.value !== 0 && activeFloor.value !== node.floor) continue

    const yBase = floorHeightOffset(node.floor)
    const roomHeight = node.nodeType === 'ELEVATOR' ? 2.6 : 2.15
    const doc = docByNode[node.nodeId]

    // Fix #2: When a route is active (e.g. Clinic -> Pharmacy), ONLY highlight route endpoints — never unrelated clinics!
    const hasRoute = Boolean(props.routePlan?.pathNodes?.length)
    const isRouteStart = hasRoute && node.nodeId === props.routePlan.fromNodeId
    const isRouteDest = hasRoute && node.nodeId === props.routePlan.toNodeId
    const isRecHighlight = !hasRoute && Boolean(doc && props.recommendedIds.includes(doc.id))
    const isActiveRoom = isRouteDest || isRouteStart || isRecHighlight

    let roomColor = node.zoneColor || '#38bdf8'
    if (doc) {
      roomColor = doc.status === 'IDLE' ? '#10b981' : '#f59e0b'
    }

    const boxGeo = new THREE.BoxGeometry(node.width, roomHeight, node.depth)
    const boxMat = new THREE.MeshStandardMaterial({
      color: roomColor,
      transparent: true,
      opacity: isActiveRoom ? 0.82 : 0.32,
      roughness: 0.35,
      metalness: 0.12,
      emissive: new THREE.Color(isRouteDest ? '#059669' : isActiveRoom ? '#0d9488' : '#000000'),
      emissiveIntensity: isRouteDest ? 0.55 : isActiveRoom ? 0.38 : 0
    })
    const roomMesh = new THREE.Mesh(boxGeo, boxMat)
    roomMesh.position.set(node.x, yBase + roomHeight / 2 + 0.05, node.z)
    roomMesh.userData = { node }
    buildingGroup.add(roomMesh)
    clickableMeshes.push(roomMesh)

    // Crisp architectural wireframe border
    const border = new THREE.LineSegments(
      new THREE.EdgesGeometry(boxGeo),
      new THREE.LineBasicMaterial({
        color: isActiveRoom ? '#5eead4' : '#94a3b8',
        transparent: true,
        opacity: isActiveRoom ? 0.95 : 0.45
      })
    )
    border.position.copy(roomMesh.position)
    buildingGroup.add(border)

    // Room label
    const shortLabel = doc
      ? `${node.roomCode || ''} ${doc.name} (${doc.status === 'IDLE' ? '空闲' : '忙碌'})`
      : node.name.replace(/^[123]F\s*/, '')
    const labelBg = isRouteDest
      ? 'rgba(5, 150, 105, 0.96)'
      : isActiveRoom
        ? 'rgba(13, 148, 136, 0.94)'
        : 'rgba(15, 23, 42, 0.78)'
    const sprite = createTextSprite(shortLabel, labelBg, '#ffffff', doc ? 5.6 : 4.6)
    sprite.position.set(node.x, yBase + roomHeight + 1.0, node.z)
    buildingGroup.add(sprite)

    // Doctor status beacon
    if (doc) {
      const beaconGeo = new THREE.SphereGeometry(isActiveRoom ? 0.48 : 0.3, 16, 16)
      const beaconMat = new THREE.MeshStandardMaterial({
        color: doc.status === 'IDLE' ? '#34d399' : '#fbbf24',
        emissive: doc.status === 'IDLE' ? '#10b981' : '#f59e0b',
        emissiveIntensity: isActiveRoom ? 1.05 : 0.5
      })
      const beacon = new THREE.Mesh(beaconGeo, beaconMat)
      beacon.position.set(node.x, yBase + roomHeight + 0.35, node.z)
      buildingGroup.add(beacon)
      if (isActiveRoom) {
        pulseMeshes.push(beacon)
      }
    }
  }
}

function rebuildRoute() {
  if (!routeGroup) return
  clearGroup(routeGroup)
  travelerMesh = null
  routePoints = []
  routeProgress = 0

  const nodes = props.routePlan?.pathNodes
  if (!nodes || nodes.length < 2) return

  const pts = nodes.map((n) => new THREE.Vector3(n.x, floorHeightOffset(n.floor) + 0.55, n.z))
  routePoints = pts

  // Build crisp segmented polyline path (keeps right angles clean in corridors & vertical in elevator)
  const pathCurve = new THREE.CurvePath()
  for (let i = 0; i < pts.length - 1; i++) {
    pathCurve.add(new THREE.LineCurve3(pts[i], pts[i + 1]))
  }

  const tubeGeo = new THREE.TubeGeometry(pathCurve, Math.max(40, pts.length * 14), 0.26, 12, false)
  const tubeMat = new THREE.MeshStandardMaterial({
    color: '#00e5ff',
    emissive: '#06b6d4',
    emissiveIntensity: 0.9,
    roughness: 0.2
  })
  const tube = new THREE.Mesh(tubeGeo, tubeMat)
  routeGroup.add(tube)

  // Glowing outer sheath
  const glowGeo = new THREE.TubeGeometry(pathCurve, Math.max(40, pts.length * 10), 0.44, 10, false)
  const glowMat = new THREE.MeshBasicMaterial({
    color: '#38bdf8',
    transparent: true,
    opacity: 0.22
  })
  routeGroup.add(new THREE.Mesh(glowGeo, glowMat))

  // Waypoint joints
  for (const p of pts) {
    const joint = new THREE.Mesh(
      new THREE.SphereGeometry(0.32, 12, 12),
      new THREE.MeshBasicMaterial({ color: '#67e8f9' })
    )
    joint.position.copy(p)
    routeGroup.add(joint)
  }

  // Start Pin (positioned above room label so sprites don't collide)
  const startPt = pts[0]
  const startPin = new THREE.Mesh(
    new THREE.ConeGeometry(0.55, 1.3, 16),
    new THREE.MeshStandardMaterial({ color: '#10b981', emissive: '#059669', emissiveIntensity: 0.7 })
  )
  startPin.rotation.x = Math.PI
  startPin.position.set(startPt.x, startPt.y + 3.65, startPt.z)
  routeGroup.add(startPin)
  const startLbl = createTextSprite('起点', 'rgba(5, 150, 105, 0.96)', '#ffffff', 2.4)
  startLbl.position.set(startPt.x, startPt.y + 4.7, startPt.z)
  routeGroup.add(startLbl)

  // End Pin (positioned above room label so sprites don't collide)
  const endPt = pts[pts.length - 1]
  const endPin = new THREE.Mesh(
    new THREE.ConeGeometry(0.62, 1.45, 16),
    new THREE.MeshStandardMaterial({ color: '#ef4444', emissive: '#dc2626', emissiveIntensity: 0.85 })
  )
  endPin.rotation.x = Math.PI
  endPin.position.set(endPt.x, endPt.y + 3.7, endPt.z)
  routeGroup.add(endPin)
  const endLbl = createTextSprite('目的地', 'rgba(220, 38, 38, 0.96)', '#ffffff', 2.8)
  endLbl.position.set(endPt.x, endPt.y + 4.85, endPt.z)
  routeGroup.add(endLbl)

  // Animated traveler orb
  travelerMesh = new THREE.Mesh(
    new THREE.SphereGeometry(0.62, 20, 20),
    new THREE.MeshStandardMaterial({
      color: '#ffffff',
      emissive: '#38bdf8',
      emissiveIntensity: 1.5
    })
  )
  travelerMesh.position.copy(startPt)
  routeGroup.add(travelerMesh)
}

function samplePolyline(pts, t) {
  if (!pts.length) return new THREE.Vector3()
  if (pts.length === 1) return pts[0].clone()
  const segLengths = []
  let total = 0
  for (let i = 0; i < pts.length - 1; i++) {
    const l = pts[i].distanceTo(pts[i + 1])
    segLengths.push(l)
    total += l
  }
  if (total <= 0.001) return pts[0].clone()
  let target = t * total
  for (let i = 0; i < segLengths.length; i++) {
    if (target <= segLengths[i] || i === segLengths.length - 1) {
      const localT = segLengths[i] > 0 ? target / segLengths[i] : 0
      return new THREE.Vector3().lerpVectors(pts[i], pts[i + 1], Math.min(1, Math.max(0, localT)))
    }
    target -= segLengths[i]
  }
  return pts[pts.length - 1].clone()
}

function resetCamera() {
  if (!camera || !controls) return
  if (activeFloor.value === 0) {
    camera.position.set(24, 26, 33)
    controls.target.set(0, exploded.value ? 7.8 : 5.5, 0)
  } else {
    const y = floorHeightOffset(activeFloor.value)
    camera.position.set(16, y + 18, 22)
    controls.target.set(0, y, 0)
  }
  controls.update()
}

function animate() {
  animFrameId = requestAnimationFrame(animate)
  const now = performance.now() * 0.004

  if (travelerMesh && routePoints.length > 1) {
    routeProgress = (routeProgress + 0.0038) % 1
    const pos = samplePolyline(routePoints, routeProgress)
    travelerMesh.position.copy(pos)
    const s = 1 + Math.sin(now * 2.5) * 0.16
    travelerMesh.scale.set(s, s, s)
  }

  for (const m of pulseMeshes) {
    const s = 1 + Math.sin(now * 2.0) * 0.28
    m.scale.set(s, s, s)
  }

  controls?.update()
  renderer?.render(scene, camera)
}

watch(
  () => [props.mapData, props.doctors, props.recommendedIds, activeFloor.value, exploded.value],
  () => {
    rebuildBuilding()
    rebuildRoute()
  },
  { deep: true }
)

watch(
  () => activeFloor.value,
  () => {
    resetCamera()
  }
)

watch(
  () => props.routePlan,
  () => {
    rebuildBuilding()
    rebuildRoute()
  },
  { deep: true }
)

onMounted(() => {
  initScene()
})

onBeforeUnmount(() => {
  cancelAnimationFrame(animFrameId)
  resizeObserver?.disconnect()
  if (renderer?.domElement) {
    renderer.domElement.removeEventListener('pointerdown', onCanvasPointerDown)
    renderer.domElement.removeEventListener('mousedown', preventMiddleAutoscroll)
    renderer.domElement.removeEventListener('auxclick', preventMiddleAutoscroll)
  }
  controls?.dispose()
  renderer?.dispose()
})
</script>

<style scoped>
.map3d-wrap {
  position: relative;
  width: 100%;
  height: 100%;
  overflow: hidden;
  background: #0b1324;
}

.three-host {
  width: 100%;
  height: 100%;
}

.hud-top-left {
  position: absolute;
  top: 12px;
  left: 12px;
  display: flex;
  flex-direction: column;
  gap: 8px;
  z-index: 10;
  pointer-events: none;
}

.hud-badge {
  display: inline-flex;
  align-items: center;
  flex-wrap: wrap;
  gap: 8px;
  align-self: flex-start;
  background: rgba(15, 23, 42, 0.82);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(56, 189, 248, 0.35);
  color: #e0f2fe;
  font-size: 11.5px;
  font-weight: 600;
  padding: 6px 11px;
  border-radius: 10px;
}

.hud-title {
  color: #5eead4;
  font-weight: 800;
}

.key-pill {
  display: inline-flex;
  align-items: center;
  gap: 4px;
  color: #cbd5e1;
}

.key-pill kbd {
  display: inline-block;
  padding: 1px 6px;
  border-radius: 5px;
  background: rgba(255, 255, 255, 0.14);
  border: 1px solid rgba(255, 255, 255, 0.28);
  color: #ffffff;
  font-family: inherit;
  font-size: 11px;
  font-weight: 700;
}

.floor-controls {
  display: flex;
  flex-wrap: wrap;
  gap: 6px;
  pointer-events: auto;
}

.hud-btn {
  padding: 5px 10px;
  border-radius: 8px;
  font-size: 11.5px;
  font-weight: 700;
  background: rgba(15, 23, 42, 0.76);
  color: #cbd5e1;
  border: 1px solid rgba(148, 163, 184, 0.3);
  backdrop-filter: blur(6px);
}
.hud-btn:hover {
  border-color: #38bdf8;
  color: #ffffff;
}
.hud-btn.active {
  background: #0d9488;
  border-color: #5eead4;
  color: #ffffff;
}

.hud-legend {
  position: absolute;
  bottom: 12px;
  right: 12px;
  background: rgba(15, 23, 42, 0.78);
  backdrop-filter: blur(8px);
  border: 1px solid rgba(148, 163, 184, 0.25);
  border-radius: 10px;
  padding: 7px 12px;
  display: flex;
  gap: 12px;
  font-size: 11.5px;
  color: #e2e8f0;
  z-index: 10;
}

.lg-dot {
  display: inline-block;
  width: 8px;
  height: 8px;
  border-radius: 50%;
  margin-right: 4px;
}
</style>
