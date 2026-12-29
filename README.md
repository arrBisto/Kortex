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
* **Sigil-Typed Polish Syntax:** Single-character type sigils (`%` scalar, `#` 128-bit NEON vector, `@` `:noalias` dependent pointer) and fixed-arity prefix expressions reduce LLM token counts by up to 85% compared to C++.
* **Zero-Copy Silicon Primitives:** First-class sparse `mmap` Struct-of-Arrays tables (`table :mmap :pack`) with sub-byte bit-packing (`u1`..`u63`), `@page0` globals pinned in ARM64 register `x28`, register-pinned `iridium_cc` internal calls, software-pipelined `@stream` loops, and `SimHash256` content-addressed binary deduplication.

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
