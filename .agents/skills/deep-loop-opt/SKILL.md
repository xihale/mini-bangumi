---
name: deep-loop-opt
description: >-
  Manual-only runbook for long-running, multi-wave, full-link optimization loops
  across network pipelines, rendering/GPU, performance, memory/PSS/RSS, and
  motion using stack-appropriate profiling tools (perf, Perfetto, dumpsys,
  pprof, DevTools, flamegraphs, etc.), parallel read-only subagent audits,
  targeted fixes, real-environment benchmarks, and plateau-gated iteration.
disable-model-invocation: true
metadata:
  icon: speed
---

# Deep Loop Optimization

Standardized procedure for autonomous, multi-wave, broad-scope optimization sessions that run continuously until real bottlenecks reach a verified **plateau**.

## 0. Guardrails (Non-Negotiable)

- **Preserve unrelated changes**: Record pre-existing dirty files in `git status --short`. Never overwrite or commit unrelated user edits; stage strictly by file or hunk (reconstruct mixed blobs from `HEAD` when needed).
- **Respect project rules**: Follow repo `AGENTS.md` / conventions (docs, types, design tokens, test layout, build flags).
- **Quota & cost awareness**: Reuse existing idle swarm workers when active. Honor quota warnings by keeping audit prompts narrow and outputs concise. Do not switch models unprompted unless quota/capacity requires it (and state why).
- **Evidence over assumptions**: Never claim a win without real build, test, and runtime/profiler measurement. Do not touch secrets or `.env` files.

## 1. Phase 0 — Stack Detection, Tooling & Baseline

1. Check workspace state: `git status --short`, recent `git log --oneline`, existing test/build tasks, and connected runtime targets (devices, browsers, local/staging services).
2. **Select stack-appropriate profiling tools**: Read [references/tooling-matrix.md](./references/tooling-matrix.md), probe what is available (`command -v ...`, `adb devices -l`, etc.), and pick real profilers/tracers suited to the software type (e.g. `dumpsys`/Perfetto/`simpleperf` for Android, DevTools/Lighthouse for Web, `perf`/`pprof`/`flamegraph`/`async-profiler`/`memray`/`EXPLAIN ANALYZE` for Backend/CLI, Instruments/Tracy/RenderDoc for Native/iOS). Note any unavailable tool and fall back cleanly.
3. Capture a **quantitative baseline** covering the target axes:
   - **Startup / Binary**: cold start time, APK/bundle/binary size.
   - **Fluidity / Latency**: scroll/navigation/interaction jank %, p50/p90/p95/p99 frame or request latency, slow-UI/long-task count; network waterfall (DNS / connect / TLS / TTFB / body / reuse).
   - **Memory**: idle, post-heavy-use peak, and background/trimmed footprint (PSS vs RSS; separate managed heap, native heap, graphics/EGL/VRAM, and shared code mmap).
   - **CPU / Hotspots**: flamegraph, trace, or top-function attribution where applicable.
   - **Stability**: crash, ANR, error, or concurrency issue counts.
4. State explicit target tracks for the session (default: Network & Data, Rendering & Memory, Motion & Interaction).

## 2. Phase 1 — Parallel Read-Only Audits

Dispatch orthogonal read-only subagents (or swarm workers) **in parallel**. Feed them the baseline numbers/profiles and require every auditor to:
- Batch searches and use ranged reads (`<= 180–200` lines).
- Make **zero edits** during audit.
- Return a concise ranked list (max ~35 lines) with: `file:line`, root cause, concrete impact, minimal safe fix — or explicitly report **`plateau`** if no high/medium-ROI issues remain in their track.

### Default Audit Tracks

1. **Network, Data & Storage Pipeline**
   - Connection pools (isolation of critical vs third-party/asset pools), H2/H3 keep-alive scope, DNS caching & atomicity (avoid wiping warm caches on lazy client init).
   - Hot-path I/O & lock contention (e.g. cookies/prefs/config hitting disk/DB or global mutexes on every request).
   - Request coalescing (`SingleFlight`), SWR/negative caching, priority gating (critical vs background/prefetch), parallelizing independent sequential `await`s, moving parsing/serialization off Main/IO onto compute threads.
   - N+1 DB queries, unnecessary DOM/HTML/JSON full serialization, oversized pagination/asset payloads.

2. **Rendering, GPU/VRAM & Memory**
   - Image/texture decode sizing (especially blurred/background/thumbnail slots feeding offscreen blur/RenderEffect FBOs), hardware vs software bitmap copies.
   - Memory cache caps & weak-ref fallbacks; OS memory-trim callbacks (`onTrimMemory` / `onLowMemory` / equivalent) wired without triggering lazy singleton init.
   - Bounded in-memory stores & no-op short-circuits (avoid full-map copies and redundant subscriber emissions when unchanged).
   - Virtualization (`key` / `contentType`), avoiding unbounded lists in non-virtualized containers, removing nested subcompose/thrashing layouts, halving redundant draw commands, reusing `Matrix`/`Paint`/`Path`/`Brush`/buffers.

3. **Motion, Gestures & Hot UI** *(skip or repurpose for headless/backend services)*
   - Scroll-linked headers/parallax: eliminate per-pixel composition/layout reads; use `derivedStateOf` (or equivalent discrete threshold) and defer continuous alpha/translation/scale to draw/compositor layers (`graphicsLayer` / CSS `transform`/`opacity`).
   - Skeleton → content transitions (`Crossfade` / `AnimatedContent` without flickering pull-to-refresh).
   - Animation feel: prefer interruptible `spring()` over fixed `tween()` for interactive controls and scrolling; read animation state in draw/compositor phase, never triggering full re-render at 60/120Hz.
   - Lifecycle-gate infinite animations (visible/active only); add subtle haptics on high-value mobile actions; remove dead transition branches and redundant initial-load size animations.

## 3. Phase 2 — Wave Execution

1. Triage all auditor findings; implement **P0/P1** (and clean zero-risk P2) fixes in cohesive, minimal-risk edits per file batch.
2. Keep public APIs and unrelated behavior intact.
3. Add or extend targeted unit tests or microbenchmarks for state machines, caches, LRU/trimming, concurrency, and storage layers changed in the wave.

## 4. Phase 3 — Build, Test & Real-Environment Verification

1. Run unit tests **plus** full debug and release/optimized builds (e.g. R8/shrink/lint, production bundle, release profile). Fix failures immediately before moving on.
2. Deploy/run against the real target environment using the selected tools from [references/tooling-matrix.md](./references/tooling-matrix.md):
   - Cold start / startup latency.
   - Primary hot flows (scroll, swipe/route transitions, open/close heavy views — both **cold** and **warm**; or load/bench suite for backend/CLI).
   - Heavy-load peak memory, followed by background / trim / idle-GC reclamation checks.
   - Crash / ANR / error log scan.
   - *UI automation tip*: Dump view bounds (e.g. `uiautomator dump /sdcard/...xml` + XML parse, or accessibility selectors) rather than guessing coordinates.
3. Re-profile with deeper tools (`Perfetto`/`simpleperf`/`perf`/`pprof`/DevTools flamegraph) whenever a metric regresses or plateaus unexpectedly. Isolate cold-entry frames vs warm-entry frames before deciding whether to keep or revert a change.

## 5. Phase 4 — Loop / Plateau Stop Rule

After each wave finishes Phase 3, launch the **next wave** targeting previously unaudited modules/layers (e.g. Wave 1: hot infrastructure & obvious leaks → Wave 2: repositories, stores, auth/cookie I/O & core UI components → Wave 3: remaining parsers, screen headers, secondary flows & final polish).

**Stop looping only when:**
- Every audit track explicitly declares **`plateau`** (zero remaining high/medium-ROI fixes), **or**
- Further changes fall within measurement noise or carry disproportionate regression risk, **or**
- The user's time/quota budget is exhausted.

Do **not** manufacture low-value churn just to run another wave.

## 6. Phase 5 — Selective Commit & Final Report

1. Commit only the verified optimization wave changes (using file/hunk-selective staging if the repo has unrelated dirty edits). Leave unrelated files untouched unless the user explicitly asks to commit everything.
2. If a swarm is active, post `[done]` with the commit hash and summary so monitors stand down.
3. Deliver a concise final report containing:
   - **Tools Used**: which profilers/benchmarks actually ran (and any unavailable ones).
   - **Before / After Table**: binary/bundle size, cold start, per-scenario jank % & p50/p90/p95/p99 (or RPS/latency), GPU texture/VRAM, active/peak/trimmed PSS & RSS, crash/ANR count.
   - **Changes by Domain**: grouped summary with clickable `file://` links.
   - **Verification**: exact build/test commands & results + commit hash(es).
   - **Plateau & Optional Follow-ups**: explicit plateau note plus genuinely optional low-priority items (e.g. Baseline Profile / Macrobenchmark, deeper trace capture, unrelated dirty files).
