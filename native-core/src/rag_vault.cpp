#include "kortex/rag_vault.hpp"

#include <cerrno>
#include <cstdio>
#include <cstring>
#include <fcntl.h>
#include <sys/stat.h>
#include <unistd.h>

namespace kortex {

namespace {

constexpr const char kIsaReference[] =
    "=== LAYER 1: IRIDIUM (~28-OPCODE) ISA & ARM64 NEON HEX REFERENCE ===\n"
    "SIGILS: %N=scalar(f32/f64/i32/u32/bool) #N=128b-SIMD(v4f32/v2f64/v4i32/v8f16/v16u8) @N=ptr(:noalias :align)\n"
    "TYPES:  u1..u63 sub-byte bit-packing | SI units: [m] [s] [kg] [m/s] [m/s^2] [N]\n"
    "MEMORY:\n"
    "  0x01 vload    dst ptr idx     | LD1 {Vt.4S}, [Xn]    | 0x4C407800\n"
    "  0x02 vstore   ptr idx src     | ST1 {Vt.4S}, [Xn]    | 0x4C007800\n"
    "  0x03 load     dst ptr idx     | LDR Sd, [Xn, Xm]     | 0xBC606800\n"
    "  0x04 store    ptr idx src     | STR Ss, [Xn, Xm]     | 0xBC206800\n"
    "  0x05 p0_ld    dst imm16       | LDR Xt, [x28,#imm]   | 0xF9400380 (1 cyc)\n"
    "  0x06 p0_st    imm16 src       | STR Xt, [x28,#imm]   | 0xF9000380 (1 cyc)\n"
    "  0x07 bfx      dst src imm16   | UBFM Xd, Xn, lsb,msb | 0xD3400000\n"
    "  0x08 bfi      dst src imm16   | BFM  Xd, Xn, lsb,msb | 0xB3400000\n"
    "  0x09 prefetch ptr idx         | PRFM PLDL1KEEP, [Xn] | 0xF9800000\n"
    "VECTOR MATH:\n"
    "  0x10 vadd     dst a b         | FADD Vd.4S,Vn,Vm     | 0x4E20D400\n"
    "  0x11 vsub     dst a b         | FSUB Vd.4S,Vn,Vm     | 0x4EA0D400\n"
    "  0x12 vmul     dst a b         | FMUL Vd.4S,Vn,Vm     | 0x6E20DC00\n"
    "  0x13 vdiv     dst a b         | FDIV Vd.4S,Vn,Vm     | 0x6E20FC00\n"
    "  0x14 vfma     dst a b c       | FMLA Vd.4S,Vn,Vm     | 0x4E20CC00 (1 cyc)\n"
    "  0x15 vdiv~    dst a b         | FRECPE+FRECPS+FMUL   | 0x4EA1D800 (fast NR)\n"
    "  0x16 vrsqrt~  dst a           | FRSQRTE+FRSQRTS      | 0x6EA1D800 (3 cyc)\n"
    "  0x17 vsplat   dst scalar      | DUP  Vd.4S, Vn.S[0]  | 0x4E040400\n"
    "  0x18 vmin     dst a b         | FMIN Vd.4S,Vn,Vm     | 0x4EA0F400\n"
    "  0x19 vmax     dst a b         | FMAX Vd.4S,Vn,Vm     | 0x4E20F400\n"
    "  0x1A vdot     dst a b         | FMUL+FADDP .4S       | 0x6E20DC00\n"
    "  0x1B vhsum    dst a           | FADDP+FADDP scalar   | 0x6E30D800\n"
    "SCALAR / BITWISE:\n"
    "  0x20 add  0x21 sub  0x22 mul  0x23 shl  0x24 shr  0x25 and  0x26 or  0x27 xor\n"
    "BRANCHLESS / CONTROL:\n"
    "  0x30 sel      dst cond t f    | BSL  Vd.16B,Vn,Vm    | 0x6E601C00 (0 stall)\n"
    "  0x31 cmp_lt   dst a b         | FCMGT Vd.4S,Vb,Va    | 0x6EA0E400\n"
    "  0x32 cmp_eq   dst a b         | FCMEQ Vd.4S,Va,Vb    | 0x4E20E400\n"
    "  0x33 loop     idx start end s | SUBS+B.NE            | 0xF1001021/0x54000001\n"
    "  0x34 loop_end                 | Back-edge branch     | 0x54FFFFE1\n"
    "CALLS:\n"
    "  0x40 call_ir  id args...      | iridium_cc reg-pin   | BL imm26\n"
    "  0x41 call_host sym_id         | Host trampoline      | BLR Xt\n"
    "  0x4F ret                      | RET (X30)            | 0xD65F03C0\n";

constexpr const char kRosettaPairs[] =
    "=== LAYER 2: POLYGLOT ROSETTA STONE TRANSLATION PAIRS ===\n"
    "[PAIR 1] C++ OOP Entity Loop -> IRIDIUM SoA NEON:\n"
    "  SRC: for(auto& e: ents){ e.vy += g*dt; e.y += e.vy*dt; }\n"
    "  IR:  fn step @0f:y @1f:vy %0i:n\n"
    "         = #0f p0_ld 0 ; dt_fixed\n"
    "         = #1f p0_ld 16 ; gravity_y\n"
    "         @stream @unroll 4\n"
    "         loop %1i 0 %0i:n 4\n"
    "           = #2f vload @1f:vy %1i\n"
    "           = #3f vfma #2f #1f #0f\n"
    "           = #4f vload @0f:y %1i\n"
    "           = #5f vfma #4f #3f #0f\n"
    "           vstore @1f:vy %1i #3f\n"
    "           vstore @0f:y %1i #5f\n"
    "[PAIR 2] Python/NumPy -> IRIDIUM @stream SIMD:\n"
    "  SRC: out = np.clip(x * gain, lo, hi)\n"
    "  IR:  fn clip @0f:x @1f:out %0f:g %1f:lo %2f:hi %3i:n\n"
    "         = #0f vsplat %0f:g\n"
    "         = #1f vsplat %1f:lo\n"
    "         = #2f vsplat %2f:hi\n"
    "         @stream @unroll 4\n"
    "         loop %4i 0 %3i:n 4\n"
    "           = #3f vmul (vload @0f:x %4i) #0f\n"
    "           vstore @1f:out %4i (vmin (vmax #3f #1f) #2f)\n"
    "[PAIR 3] JS/WebView TypedArray -> IRIDIUM wasm32-simd128:\n"
    "  SRC: for(let i=0;i<n;i++) out[i] = a[i]>t ? a[i] : t;\n"
    "  IR:  fn thr @0f:a @1f:out %0f:t %1i:n\n"
    "         = #0f vsplat %0f:t\n"
    "         @stream loop %2i 0 %1i:n 4\n"
    "           = #1f vload @0f:a %2i\n"
    "           = #2i cmp_lt #1f #0f\n"
    "           vstore @1f:out %2i (sel #2i #0f #1f)\n"
    "[PAIR 4] .gguf Q4_K Layer -> Fused .irb NEON Kernel:\n"
    "  SRC: rms = rsqrt(mean(x^2)+eps); y = silu(x*rms @ dequant(W_q4k))\n"
    "  IR:  fn forge_q4k @0f:x @1u:wq4 @2f:y %0f:eps %1i:n\n"
    "         = #0f vload @0f:x 0\n"
    "         = #1f vrsqrt~ (vadd (vdot #0f #0f) (vsplat %0f:eps))\n"
    "         = #2i bfx (load @1u:wq4 0) 0x0400\n"
    "         = #3f vfma (vmul #0f #1f) #2f #0f\n"
    "         vstore @2f:y 0 #3f\n";

constexpr const char kSelfArchMap[] =
    "=== LAYER 3: KORTEX SELF-ARCHITECTURE MAP ===\n"
    "[ABI] native-core/include/kortex/kortex_c.h:\n"
    "  KortexSsaInst (16B packed): op,dst,s1,s2,s3,type,imm16,aux32\n"
    "  KortexCodeHash256 (32B): ARM64 veorq_u8 + vcntq_u8 SimHash256\n"
    "  KortexCompileStats: inst_count,code_bytes,cache_hit,compile_micros,proved_bounds,alias_mask\n"
    "  kortex_engine_create(cache_dir, page0_bytes) / destroy\n"
    "  kortex_iridium_compile_irx(engine, insts, count, out_words, cap, &emitted, &stats)\n"
    "  kortex_iridium_exec_memfd(words, count, page0, x_buf, y_buf, lanes)\n"
    "  kortex_blackbox_snapshot / restore (4x 64KB msync ring)\n"
    "[CORDIS] Fiber Runtime & Resource Guards:\n"
    "  Context isolation, compile-time C++20 concepts, ~75ns RW lookup\n"
    "  Exclusive RamArbiter (8GB budget, disables UI blur when active_bytes > 0)\n"
    "  LIFO ResourceGuard teardown for memfd, mmap, GGUF & proot handles\n"
    "[APOCRYPHA] SlotComposer Layout:\n"
    "  SLOT_0_SYSTEM : Core persona & safety invariants\n"
    "  SLOT_1_KERNEL : ~250-token IRIDIUM cheat sheet persisted in kernel_kv.bin\n"
    "  SLOT_2_RAG    : Zero-copy system_brain.mmap + researched.mmap + gotchas.db\n"
    "  SLOT_3_CHAT   : Sliding conversational turns + inline auto-dispatch pills\n";

uint32_t fnv1a_32_bytes(const uint8_t* data, size_t len, uint32_t seed = 0x811C9DC5U) noexcept {
    uint32_t h = seed;
    for (size_t i = 0; i < len; ++i) {
        h ^= data[i];
        h *= 0x01000193U;
    }
    return h;
}

void compute_text_simhash256(const char* text, size_t len, KortexCodeHash256* out_hash) noexcept {
    int32_t accum[256] {};
    for (size_t i = 0; i < len; ++i) {
        const uint8_t c = static_cast<uint8_t>(text[i]);
        uint64_t h = 0xCBF29CE484222325ULL;
        h = (h ^ c) * 0x100000001B3ULL;
        h = (h ^ static_cast<uint64_t>(i & 0x3FU)) * 0x100000001B3ULL;
        for (size_t b = 0; b < 256; ++b) {
            const uint64_t mixed = h ^ (b * 0x9E3779B97F4A7C15ULL);
            const uint64_t bit = ((mixed >> (b & 63U)) ^ (mixed >> 19U)) & 1ULL;
            accum[b] += bit ? 1 : -1;
        }
    }
    std::memset(out_hash->bytes, 0, sizeof(out_hash->bytes));
    for (size_t b = 0; b < 256; ++b) {
        if (accum[b] >= 0) {
            out_hash->bytes[b >> 3U] |= static_cast<uint8_t>(1U << (b & 7U));
        }
    }
}

bool write_all(int fd, const void* buf, size_t len) noexcept {
    const uint8_t* ptr = static_cast<const uint8_t*>(buf);
    size_t remaining = len;
    while (remaining > 0) {
        const ssize_t n = ::write(fd, ptr, remaining);
        if (n <= 0) {
            if (n < 0 && errno == EINTR) {
                continue;
            }
            return false;
        }
        ptr += static_cast<size_t>(n);
        remaining -= static_cast<size_t>(n);
    }
    return true;
}

bool file_has_valid_header(const char* mmap_path, const char* sim_path) noexcept {
    struct stat st_mmap {};
    struct stat st_sim {};
    if (::stat(mmap_path, &st_mmap) != 0 || ::stat(sim_path, &st_sim) != 0) {
        return false;
    }
    if (st_mmap.st_size < static_cast<off_t>(sizeof(SystemBrainHeader)) ||
        st_sim.st_size < static_cast<off_t>(3U * sizeof(SystemBrainSimEntry))) {
        return false;
    }
    const int fd = ::open(mmap_path, O_RDONLY);
    if (fd < 0) {
        return false;
    }
    SystemBrainHeader hdr {};
    const ssize_t r = ::read(fd, &hdr, sizeof(hdr));
    ::close(fd);
    return r == static_cast<ssize_t>(sizeof(hdr)) &&
        hdr.magic == kSystemBrainMagic &&
        hdr.version == kSystemBrainVersion &&
        hdr.entry_count == 3U &&
        hdr.payload_bytes > 0U;
}

}  // namespace

const char* system_brain_isa_reference() noexcept { return kIsaReference; }
const char* system_brain_rosetta_pairs() noexcept { return kRosettaPairs; }
const char* system_brain_self_arch_map() noexcept { return kSelfArchMap; }

KortexStatus RagVault::ensure_system_brain(const char* brains_dir) noexcept {
    const int32_t rc = kortex_seed_system_brain(brains_dir);
    return static_cast<KortexStatus>(rc);
}

}  // namespace kortex

extern "C" int32_t kortex_seed_system_brain(const char* brains_dir) {
    if (brains_dir == nullptr || brains_dir[0] == '\0') {
        return KORTEX_ERR_INVALID_ARG;
    }

    (void)::mkdir(brains_dir, 0755);

    char mmap_path[512];
    char sim_path[512];
    std::snprintf(mmap_path, sizeof(mmap_path), "%s/system_brain.mmap", brains_dir);
    std::snprintf(sim_path, sizeof(sim_path), "%s/system_brain.sim", brains_dir);

    if (kortex::file_has_valid_header(mmap_path, sim_path)) {
        return KORTEX_OK;
    }

    const char* isa = kortex::system_brain_isa_reference();
    const char* rosetta = kortex::system_brain_rosetta_pairs();
    const char* arch = kortex::system_brain_self_arch_map();

    const size_t isa_len = std::strlen(isa);
    const size_t rosetta_len = std::strlen(rosetta);
    const size_t arch_len = std::strlen(arch);

    const size_t total_payload = isa_len + rosetta_len + arch_len;
    uint32_t checksum = 0x811C9DC5U;
    checksum = kortex::fnv1a_32_bytes(reinterpret_cast<const uint8_t*>(isa), isa_len, checksum);
    checksum = kortex::fnv1a_32_bytes(reinterpret_cast<const uint8_t*>(rosetta), rosetta_len, checksum);
    checksum = kortex::fnv1a_32_bytes(reinterpret_cast<const uint8_t*>(arch), arch_len, checksum);

    kortex::SystemBrainHeader hdr {};
    hdr.magic = kortex::kSystemBrainMagic;
    hdr.version = kortex::kSystemBrainVersion;
    hdr.entry_count = 3U;
    hdr.payload_bytes = static_cast<uint32_t>(total_payload);
    hdr.fnv1a_checksum = checksum;

    const int fd_mmap = ::open(mmap_path, O_CREAT | O_WRONLY | O_TRUNC, 0644);
    if (fd_mmap < 0) {
        return KORTEX_ERR_MMAP_FAILED;
    }
    const bool ok_mmap =
        kortex::write_all(fd_mmap, &hdr, sizeof(hdr)) &&
        kortex::write_all(fd_mmap, isa, isa_len) &&
        kortex::write_all(fd_mmap, rosetta, rosetta_len) &&
        kortex::write_all(fd_mmap, arch, arch_len);
    (void)::fsync(fd_mmap);
    ::close(fd_mmap);
    if (!ok_mmap) {
        return KORTEX_ERR_MMAP_FAILED;
    }

    kortex::SystemBrainSimEntry entries[3] {};
    uint32_t offset = static_cast<uint32_t>(sizeof(hdr));

    kortex::compute_text_simhash256(isa, isa_len, &entries[0].hash);
    entries[0].byte_offset = offset;
    entries[0].byte_len = static_cast<uint32_t>(isa_len);
    entries[0].category_id = kortex::kBrainCatIsa;
    offset += entries[0].byte_len;

    kortex::compute_text_simhash256(rosetta, rosetta_len, &entries[1].hash);
    entries[1].byte_offset = offset;
    entries[1].byte_len = static_cast<uint32_t>(rosetta_len);
    entries[1].category_id = kortex::kBrainCatRosetta;
    offset += entries[1].byte_len;

    kortex::compute_text_simhash256(arch, arch_len, &entries[2].hash);
    entries[2].byte_offset = offset;
    entries[2].byte_len = static_cast<uint32_t>(arch_len);
    entries[2].category_id = kortex::kBrainCatSelfArch;

    const int fd_sim = ::open(sim_path, O_CREAT | O_WRONLY | O_TRUNC, 0644);
    if (fd_sim < 0) {
        return KORTEX_ERR_MMAP_FAILED;
    }
    const bool ok_sim = kortex::write_all(fd_sim, entries, sizeof(entries));
    (void)::fsync(fd_sim);
    ::close(fd_sim);
    return ok_sim ? KORTEX_OK : KORTEX_ERR_MMAP_FAILED;
}
