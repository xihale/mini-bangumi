# Performance & Profiling Tooling Matrix

Detect the project stack first, verify installed tools (`command -v <tool>` / connected devices), and prefer **real profiler/trace evidence** over blind code reading. Pick only the rows matching the current project.

## 1. Android / Kotlin / Jetpack Compose / KMP

| Dimension | Recommended Tools | Quick Commands / Hints |
| --- | --- | --- |
| Cold Start & Lifecycle | `adb shell am start -W`, Macrobenchmark | `am force-stop <pkg> && am start -W -n <pkg>/<activity>` (`TotalTime` / `WaitTime`) |
| Frame Pacing & Jank | `dumpsys gfxinfo`, **Perfetto** | `dumpsys gfxinfo <pkg> reset` → drive UI → read p50/p90/p95/p99, `Slow UI`, `Texture:` |
| CPU / Native Profiling | **Perfetto**, `simpleperf`, Android Profiler | Capture system trace (UI/RenderThread/Binder/GC/scheduling) or flamegraph for hot stacks |
| Memory / Leaks | `dumpsys meminfo`, `am send-trim-memory`, LeakCanary, `heapprofd` | Track PSS vs RSS (`Java Heap`, `Native Heap`, `Graphics`/`EGL mtrack`, shared `Code` mmap); test `UI_HIDDEN` & `BACKGROUND` trim |
| Compose Stability | Compose Compiler Metrics/Reports, Layout Inspector | Inspect skippable vs restartable composables, recomposition counts, stability markers |
| Network | OkHttp `EventListener`, Perfetto network, Charles/mitmproxy | Break down DNS, connect, TLS, TTFB, body, `reused` connection pool hits, H2 multiplexing |
| Binary / Startup Opt | R8 / APK Analyzer, **Baseline Profiles** | Verify `minifyEnabled` + `shrinkResources`, inspect release vs debug size & ART profile |
| UI Automation | `uiautomator dump`, `adb input` | Dump XML to `/sdcard/ui.xml` and parse exact bounds instead of hardcoding tap coordinates |

## 2. Web / Frontend (React, Vue, Svelte, Next.js, Vite)

| Dimension | Recommended Tools | Quick Commands / Hints |
| --- | --- | --- |
| Load & Core Web Vitals | **Lighthouse**, Chrome DevTools Performance | Measure `LCP`, `INP`, `CLS`, `TTFB`, long tasks (`> 50ms`), render-blocking resources |
| Runtime CPU / Jank | Chrome DevTools Performance / Flame Chart | Record scroll/interaction/route transitions; inspect scripting, layout thrash, composite layers |
| Framework Renders | React DevTools Profiler, Vue DevTools | Flag unnecessary re-renders, missing memoization, unstable props/keys |
| Memory / Leaks | Chrome DevTools Heap Snapshot / Allocation Timeline | Compare detached DOM nodes, retained closures, listener leaks across route navigation cycles |
| Network | DevTools Network / HAR, `curl -w` | Check waterfall, HTTP/2/3 reuse, compression (`br`/`gzip`), cache headers (`Cache-Control`/`ETag`), duplicate requests |
| Bundle Size | `webpack-bundle-analyzer`, `rollup-plugin-visualizer`, `source-map-explorer` | Audit chunk splitting, tree-shaking, heavy deps, dynamic imports |

## 3. Backend / CLI / Services

| Stack | CPU / Flamegraph | Memory / Allocations | Latency / Load / IO |
| --- | --- | --- | --- |
| **Linux / Generic** | `perf record -g` / `perf report`, **eBPF** (`bcc`/`bpftrace`), `flamegraph` | `valgrind --tool=massif`, `heaptrack`, `/proc/<pid>/smaps_rollup` | `strace -c`, `iostat`, `ss -ti`, `hyperfine` |
| **Go** | `go tool pprof` (CPU / goroutine / mutex / block) | `pprof -alloc_space` / `-inuse_space`, `GODEBUG=gctrace=1` | `go test -bench -benchmem`, `k6` / `hey` / `wrk` |
| **Rust** | `cargo flamegraph`, `perf`, `samply` | `heaptrack`, `dhat-rs`, `jemalloc` stats | `cargo bench` (`criterion`), `tokio-console` (async lock/poll stalls) |
| **JVM (Java/Kotlin)** | `async-profiler`, Java Flight Recorder (`jfr`) | `jcmd <pid> GC.heap_info`, `jmap`, VisualVM / MAT | `jmh`, GC logs (`-Xlog:gc*`) |
| **Node.js / Bun / Deno** | `node --prof`, `clinic doctor/flame`, Chrome Inspector | `--heap-prof`, heap snapshots | `autocannon`, `k6`, event-loop lag monitors |
| **Python** | `py-spy`, `cProfile`, `scalene` | `memray`, `tracemalloc` | `pytest-benchmark`, `locust`, `k6` |
| **Databases / SQL** | — | Buffer hit ratio, index bloat | `EXPLAIN ANALYZE`, slow query log, N+1 query counter |

## 4. Native Desktop, iOS & Cross-Platform

| Stack | Recommended Tools | Focus |
| --- | --- | --- |
| **iOS / macOS (Swift/ObjC/KMP)** | Xcode **Instruments** (`Time Profiler`, `Allocations`, `Leaks`, `Core Animation`, `SwiftUI`), `xcrun xctrace` | Main-thread hangs, retain cycles, offscreen rendering passes, Metal/GPU frame time |
| **C / C++ / Game / Graphics** | `perf`, `samply`, **Tracy**, `RenderDoc`, `Nsight`, `heaptrack`, `ASan`/`TSan` | Cache misses, branch mispredicts, frame graphs, shader/draw-call bottlenecks, VRAM |
| **Flutter** | Flutter DevTools (CPU Profiler, Memory, Frame Chart, Impeller) | Raster vs UI thread build time, shader compilation jank, rebuild counts |
| **Electron / Tauri** | Chrome DevTools (renderer) + OS profiler (`perf`/`Instruments`) for main/Rust process | IPC serialization overhead, idle memory/GPU process footprint |

## Tool Selection Rule

1. Check what is actually installed/connected first (e.g., `adb`, `perf`, `go`, `cargo`, `node`, browser/DevTools).
2. Always pair **macro metrics** (wall-clock / p95 / RSS+PSS / throughput) with **micro attribution** (flamegraph / trace / recomposition count / SQL plan / network waterfall) before editing code.
3. If a heavy profiler (e.g. Perfetto / `perf` / `async-profiler`) is unavailable or lacks kernel permissions, fall back cleanly to the next-best built-in telemetry (`dumpsys`, `pprof`, `strace`, `hyperfine`, timing logs) and note the limitation in the final report.
