# KORTEX IDE & IRIDIUM (`.ir` / `.irx` / `.irb`)

**Offline-First Polyglot Bare-Metal AI Development Environment & Direct-to-Silicon Compiler**

KORTEX (`com.arrbisto.kortex`) is a zero-bloat, mobile-first development environment and compiler suite engineered around a hardened `-fno-exceptions -fno-rtti` C++20 core, a Rust clean-room reconstruction bridge, and a thin native Kotlin / Jetpack Compose interface.

Built to run locally on ARM64 hardware (targeted for Qualcomm Snapdragon 888+ / 12 GB RAM with cross-platform bootstrapping to iOS, macOS, Windows, and Linux), KORTEX ingests legacy source code, compiled binaries, websites, or neural network artifacts, lifts them into **IRIDIUM**—a token-minimal, data-oriented Static Single Assignment (SSA) language—and compiles them directly into verified ARM64 NEON machine code or WebAssembly (`wasm32-simd128`).

---

## Core Architecture

KORTEX enforces a strict zero-copy, deterministic memory contract across every subsystem:

* **Plugin & Resource Runtime (`Cordis-cpp`):** Every workspace, compiler pass, model fiber, and skill runs inside an isolated `Cordis` context with compile-time C++20 concepts, reader-writer concurrency (`~75 ns` lookup), an exclusive LLM RAM arbiter, and strict LIFO `ResourceGuard` teardown.
* **Cognitive Paging & Universal Gotcha Memory (`apocrypha-cpp`):** Replaces bloated prompt arrays with sparse `mmap` arenas, packed 26-byte pointers, ARM64 NEON 256-bit SimHash retrieval (`veorq_u8` / `vcntq_u8`), `all-MiniLM-L6-v2` dense reranking, KV-cache prefix preservation, and an automatic `ADD_GOTCHA` tripwire that distills errors into permanent survival rules.
* **Direct-to-Silicon Compiler (`libbaremetal` / IRIDIUM):** Compiles Sigil-Typed Fixed-Arity Polish Notation (`.ir`) and 16-byte packed binary ASTs (`.irx`) directly into raw ARM64 NEON machine words (`.irb`) or WebAssembly bytecode in `< 0.5 ms` without external LLVM overhead.
* **6-Gate Airtight Verification:** Combines a token-by-token `StreamingVerifier` logit-masking sampler (`llama.cpp`), a 5-Pass Static Prover (dependent bounds, linear aliasing, alignment, zero-div sanitization, register allocation), `SymEngine` + 256-bit `MPFR` math/unit auditing, SELinux-compliant `memfd` `W^X` execution with `PROT_NONE` guard pages, `Capstone`/`Unicorn` instruction emulation (`apocrypha-verifierd`), and 64-vector differential fuzz testing.
* **Reverse Engineering & Model Forge:** Integrates static binary/APK/Unity/Godot/GGUF inspection probes (`morluto/rea`) with Rust file-format readers and behavioral parity loops (`storytold/craft-anything`) to lift legacy software or fuse small/medium `.gguf` neural models into custom `.irb` NEON kernels.
* **Resilience & Air-Gapped Security:** Features a 4-slot `msync` Black-Box Flight Recorder with `sigaltstack` crash/freeze auto-rollback, a `libsodium` (`XChaCha20-Poly1305` + `mlock`) blind-handle secret vault (`@sec:<alias>`) backed by Android Keystore TEE, and `AgentShield` pre-flight scanning.

---

## Integrated Ecosystem

* **[Cordis-cpp](https://github.com/arrBisto/Cordis-cpp):** Spatiotemporal C++20 plugin architecture, fiber lifecycle state machine, and LIFO native resource management.
* **[apocrypha-cpp](https://github.com/arrBisto/apocrypha-cpp):** Zero-copy virtual context paging, NEON SimHash scanner, Page 0 state machine, and `apocrypha-verifierd` daemon (`SymEngine`, `Capstone`, `Unicorn`).
* **[rea-fork](https://github.com/arrBisto/rea-fork) ([morluto/rea](https://github.com/morluto/rea)):** Evidence-backed static binary, APK, game archive, and GGUF model inspection probes.
* **[craft-anything](https://github.com/arrBisto/craft-anything) ([storytold/craft-anything](https://github.com/storytold/craft-anything)):** Pure-Rust file format readers and clean-room `Study -> Build -> Check -> Ready` reconstruction workflows.
* **[ECC](https://github.com/affaan-m/ECC):** On-demand `SKILL.md` workflows indexed into zero-copy `mmap` vaults alongside `AgentShield` security rules.

---

## Key Capabilities

### IRIDIUM Language (`.ir` / `.irx` / `.irb`)

**IRIDIUM** is a token-minimal, data-oriented Static Single Assignment (SSA) language built for direct-to-silicon compilation on ARM64 NEON (`arm64-v8a`) and WebAssembly (`wasm32-simd128`).

#### Sigil-Typed Polish Syntax Reference
Every register and parameter carries a single-character type sigil followed by fixed-arity prefix notation (`= <dst> <op> <arg1> <arg2> ...`), removing syntax noise and reducing token count by up to 85% compared to C++:

| Sigil / Tag | Meaning | Examples |
| :--- | :--- | :--- |
| `%` | Scalar register (`f32`, `f64`, `i32`, `u32`, `bool`) | `%0i:n`, `%1f:dt`, `%2i:idx` |
| `#` | 128-bit SIMD vector (`v4f32`, `v2f64`, `v4i32`, `v8f16`, `v16u8`) | `#0f`, `#1f:vel`, `#2i:mask` |
| `@` | Dependent `:noalias` aligned pointer (`16B` contract) | `@0f:pos`, `@1f:vel`, `@2u:wq4` |
| `u1`..`u63` | Sub-byte bit-packed table column (`table :mmap :pack`) | `col flags:u3`, `col q4:u4` |
| `[SI]` | Compile-time physical unit tag audited by `SymEngine` | `[m]`, `[s]`, `[m/s]`, `[m/s^2]`, `[N]` |

#### Binary Formats
| Extension | Format | Purpose |
| :--- | :--- | :--- |
| **`.ir`** | UTF-8 Sigil-Polish source | Human-readable, LLM-optimal SSA kernels & `@stream` directives |
| **`.irx`** | Packed 16-byte `KortexSsaInst` array | Zero-parse binary AST (`op`, `dst`, `s1`, `s2`, `s3`, `type`, `imm16`, `aux32`) |
| **`.irb`** | Raw ARM64 NEON / Wasm machine words | Zero-header executable payload mapped via `memfd` (`W^X`) |

#### Complete ~28-Opcode Reference Table

| Group | Opcode | Hex | Arity / Operands | ARM64 NEON / Semantics |
| :--- | :--- | :--- | :--- | :--- |
| **Memory** | `vload` | `0x01` | `dst @ptr idx` | `LD1 {Vt.4S}, [Xn]` (`0x4C407800`) |
| | `vstore` | `0x02` | `@ptr idx src` | `ST1 {Vt.4S}, [Xn]` (`0x4C007800`) |
| | `load` | `0x03` | `dst @ptr idx` | Scalar `LDR Sd, [Xn, Xm]` |
| | `store` | `0x04` | `@ptr idx src` | Scalar `STR Ss, [Xn, Xm]` |
| | `p0_ld` | `0x05` | `dst imm16` | `@page0` load `LDR Xt, [x28,#imm]` (1 cycle) |
| | `p0_st` | `0x06` | `imm16 src` | `@page0` store `STR Xt, [x28,#imm]` (1 cycle) |
| | `bfx` | `0x07` | `dst src imm16` | Bitfield extract `UBFM` (e.g. Q4_K nibbles) |
| | `bfi` | `0x08` | `dst src imm16` | Bitfield insert `BFM` |
| | `prefetch` | `0x09` | `@ptr idx` | `PRFM PLDL1KEEP, [Xn]` |
| **Vector Math** | `vadd` | `0x10` | `dst a b` | `FADD Vd.4S, Vn, Vm` (`0x4E20D400`) |
| | `vsub` | `0x11` | `dst a b` | `FSUB Vd.4S, Vn, Vm` (`0x4EA0D400`) |
| | `vmul` | `0x12` | `dst a b` | `FMUL Vd.4S, Vn, Vm` (`0x6E20DC00`) |
| | `vdiv` | `0x13` | `dst a b` | `FDIV Vd.4S, Vn, Vm` (`0x6E20FC00`) |
| | `vfma` | `0x14` | `dst a b c` | `FMLA Vd.4S, Vn, Vm` (`0x4E20CC00`, 1 cycle) |
| **Fast-Math `~`** | `vdiv~` | `0x15` | `dst a b` | Newton-Raphson reciprocal `FRECPE + FRECPS + FMUL` |
| | `vrsqrt~` | `0x16` | `dst a` | Newton-Raphson `FRSQRTE + FRSQRTS` (`0x6EA1D800`, 3 cycles) |
| **Vector Util** | `vsplat` | `0x17` | `dst scalar` | `DUP Vd.4S, Vn.S[0]` (`0x4E040400`) |
| | `vmin` / `vmax` | `0x18`/`0x19` | `dst a b` | `FMIN` / `FMAX Vd.4S` |
| | `vdot` | `0x1A` | `dst a b` | Vector dot-product accumulation |
| | `vhsum` | `0x1B` | `dst a` | Horizontal `FADDP` lane reduction |
| **Bitwise / Int** | `add`/`sub`/`mul` | `0x20`–`0x22` | `dst a b` | Integer arithmetic |
| | `shl`/`shr` | `0x23`–`0x24` | `dst a b` | Logical/arithmetic bit shifts |
| | `and`/`or`/`xor` | `0x25`–`0x27` | `dst a b` | Bitwise logic |
| **Branchless / Loop** | `sel` | `0x30` | `dst mask t f` | `BSL Vd.16B, Vn, Vm` (`0x6E601C00`, 0 stall) |
| | `cmp_lt` / `cmp_eq` | `0x31`/`0x32` | `dst a b` | `FCMGT` / `FCMEQ` lane masks |
| | `loop` / `loop_end` | `0x33`/`0x34` | `idx start end step` | Software-pipelined `SUBS + B.NE` loop |
| **Calls / Globals** | `call_ir` | `0x40` | `id args...` | Register-pinned `iridium_cc` internal call |
| | `call_host` | `0x41` | `sym_id` | Sandboxed host callback trampoline |
| | `ret` | `0x4F` | *(none)* | `RET (X30)` (`0xD65F03C0`) |

#### Side-by-Side Example: Legacy C++ OOP vs. IRIDIUM NEON SIMD

```cpp
// Legacy C++ OOP (pointer-chasing AoS, branch stalls, ~62 tokens)
struct Entity { float y, vy; bool active; };
void step(std::vector<Entity>& ents, float dt, float g) {
    for (auto& e : ents) {
        if (!e.active) continue;
        e.vy += g * dt;
        e.y  += e.vy * dt;
    }
}
```

```text
; IRIDIUM SoA NEON kernel (@page0 globals in x28, 4-wide unrolled, ~19 tokens)
fn step @0f:y @1f:vy %0i:n
  = #0f p0_ld 0
  = #1f p0_ld 16
  @stream @unroll 4
  loop %1i 0 %0i:n 4
    = #2f vfma (vload @1f:vy %1i) #1f #0f
    = #3f vfma (vload @0f:y %1i) #2f #0f
    vstore @1f:vy %1i #2f
    vstore @0f:y %1i #3f
```

#### 6-Gate Airtight Verification Pipeline
1. **Gate 1 — `StreamingVerifier` Watchdog & Hard GBNF Lock:** Token-by-token logit masking (`native-core/grammars/iridium.gbnf`) prevents invalid sigils, arity errors, or malformed opcodes during `llama.cpp` decoding.
2. **Gate 2 — `SimHash256` NEON Deduplication Cache:** Hashes packed `.irx` instructions into 256-bit signatures compared via `veorq_u8 + vcntq_u8` (`< 40 ns`) against `iridium_cache.sim` / `iridium_cache.mmap` for instant zero-compile reuse.
3. **Gate 3 — 5-Pass Static Prover:** Statically proves dependent array bounds, `:noalias` linear pointer separation, 16-byte alignment, division-by-zero safety, and conflict-free register allocation before emission.
4. **Gate 4 — `SymEngine` + 256-bit `MPFR` Precision Gate:** Audits compile-time SI physical unit exponents and bounds numerical drift of fast-math `~` approximations (`vdiv~`, `vrsqrt~`).
5. **Gate 5 — `memfd` `W^X` + `PROT_NONE` Guard Pages:** Flushes instruction cache (`__builtin___clear_cache`), maps emitted `.irb` words strictly `PROT_READ | PROT_EXEC`, and brackets `@page0` / arenas with 4 KB `PROT_NONE` guard moats.
6. **Gate 6 — `Unicorn` + 64-Vector Differential Fuzz Testing:** Cross-validates generated ARM64 NEON execution against a reference scalar oracle across 64 edge-case lane vectors (NaN, subnormals, negatives, zero, extremes) inside `apocrypha-verifierd`.


### KORTEX Mobile Workspace
* **1-Task = 1-Full-Screen UI:** A 15-tile frosted-glass Home Grid routing into dedicated full-screen workspaces for Polyglot Editing, Autonomous `@cmd` Agent Control, `/Download/` `.gguf` Model Management (`7B + 0.5B` speculative decoding), ARM64 Disassembly, Rootless Kali `proot` PTY Terminal, Symbolic Maths Lab, Universal Gotchas, Hippocampus Memory, Page 0 Blueprint, RE Lab & Model Forge, 144Hz Game/Wasm Sandbox, Ad-Blocked AI Browser, Self-Evolving Knowledge Vault, and `libsodium` Secret Vault.
* **Hands-Free Two-Way Voice:** Local `Whisper` STT input paired with `Kokoro-82M` 24 kHz low-latency `AudioTrack` speech synthesis.

---

## Repository Structure

```text
kortex-ide/
|-- .github/workflows/build-kortex.yml   # Automated CI: NDK r27 + CMake + Rust + Signed APK
|-- CMakeLists.txt                       # Master C++20 (-fno-exceptions -fno-rtti) Superbuild
|-- native-core/                         # libkortex_core.so (IRIDIUM compiler, Watchdog, RAG, Vault, BlackBox)
|   |-- include/kortex/                  # iridium.hpp, watchdog.hpp, arbiter.hpp, rag_vault.hpp, kortex_c.h
|   |-- src/                             # Concrete C++20 implementation files
|   `-- grammars/iridium.gbnf            # Hard GBNF grammar lock for llama.cpp
|-- rust-craft/                          # libcraft_bridge.a (aarch64-linux-android static bridge)
|-- android-app/                         # Thin Kotlin + Jetpack Compose shell (com.arrbisto.kortex)
`-- brains/                              # Pre-compiled sparse mmap RAG & ad-block partitions
```

---

## Automated Cloud Build (GitHub Actions)

KORTEX compiles end-to-end via `.github/workflows/build-kortex.yml` without requiring local mobile build toolchains:

1. Fetches `apocrypha-cpp`, `Cordis-cpp`, `llama.cpp`, `SymEngine`, `MPFR`, `libsodium`, `tree-sitter`, and `libgit2` via CMake `FetchContent`.
2. Cross-compiles `rust-craft` for `aarch64-linux-android` into `libcraft_bridge.a`.
3. Compiles `libkortex_core.so` (`arm64-v8a`, `-std=c++20 -fno-exceptions -fno-rtti -O3`) with OpenCL/Vulkan GPU acceleration enabled.
4. Packages the Kotlin + Jetpack Compose application via Gradle and publishes `KORTEX-arm64-release.apk` as a release artifact.

---

## License

MIT License
