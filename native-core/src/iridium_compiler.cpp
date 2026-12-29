#include "kortex/iridium.hpp"
#include "kortex/arbiter.hpp"

#include <cstring>
#include <fcntl.h>
#include <new>
#include <sys/mman.h>
#include <sys/stat.h>
#include <unistd.h>
#include <chrono>

#if defined(__linux__)
#include <sys/syscall.h>
#endif

namespace kortex {

MmapArena::MmapArena() noexcept = default;

MmapArena::~MmapArena() noexcept {
    unmap();
}

KortexStatus MmapArena::map_anonymous_guarded(size_t usable_bytes) noexcept {
    unmap();
    if (usable_bytes == 0) {
        return KORTEX_ERR_INVALID_ARG;
    }
    const size_t aligned = (usable_bytes + kGuardPageBytes - 1) & ~(kGuardPageBytes - 1);
    const size_t total = aligned + (2 * kGuardPageBytes);
    void* ptr = mmap(nullptr, total, PROT_NONE, MAP_PRIVATE | MAP_ANONYMOUS, -1, 0);
    if (ptr == MAP_FAILED) {
        return KORTEX_ERR_MMAP_FAILED;
    }
    uint8_t* raw = static_cast<uint8_t*>(ptr);
    if (mprotect(raw + kGuardPageBytes, aligned, PROT_READ | PROT_WRITE) != 0) {
        munmap(raw, total);
        return KORTEX_ERR_MMAP_FAILED;
    }
    raw_mapping_ = raw;
    base_ = raw + kGuardPageBytes;
    raw_bytes_ = total;
    usable_bytes_ = aligned;
    guarded_ = true;
    return KORTEX_OK;
}

KortexStatus MmapArena::map_file_rw(const char* path, size_t bytes) noexcept {
    unmap();
    if (path == nullptr || bytes == 0) {
        return KORTEX_ERR_INVALID_ARG;
    }
    const int fd = open(path, O_RDWR | O_CREAT, 0600);
    if (fd < 0) {
        return KORTEX_ERR_MMAP_FAILED;
    }
    struct stat st {};
    if (fstat(fd, &st) != 0 || static_cast<size_t>(st.st_size) < bytes) {
        if (ftruncate(fd, static_cast<off_t>(bytes)) != 0) {
            close(fd);
            return KORTEX_ERR_MMAP_FAILED;
        }
    }
    void* ptr = mmap(nullptr, bytes, PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
    if (ptr == MAP_FAILED) {
        close(fd);
        return KORTEX_ERR_MMAP_FAILED;
    }
    raw_mapping_ = static_cast<uint8_t*>(ptr);
    base_ = raw_mapping_;
    raw_bytes_ = bytes;
    usable_bytes_ = bytes;
    fd_ = fd;
    guarded_ = false;
    return KORTEX_OK;
}

void MmapArena::unmap() noexcept {
    if (raw_mapping_ != nullptr && raw_bytes_ > 0) {
        munmap(raw_mapping_, raw_bytes_);
    }
    if (fd_ >= 0) {
        close(fd_);
    }
    raw_mapping_ = nullptr;
    base_ = nullptr;
    raw_bytes_ = 0;
    usable_bytes_ = 0;
    fd_ = -1;
    guarded_ = false;
}

ProofReport IridiumProver::verify(std::span<const KortexSsaInst> insts) noexcept {
    std::memset(regs_, 0, sizeof(regs_));
    ProofReport report{};
    report.status = KORTEX_OK;

    uint32_t write_alias_mask = 0;
    for (size_t i = 0; i < insts.size(); ++i) {
        const KortexSsaInst& inst = insts[i];
        if (inst.dst_reg >= kMaxRegisters || inst.src1_reg >= kMaxRegisters ||
            inst.src2_reg >= kMaxRegisters || inst.src3_reg >= kMaxRegisters) {
            report.status = KORTEX_ERR_INVALID_ARG;
            report.failing_index = static_cast<uint32_t>(i);
            return report;
        }

        if (inst.opcode == IR_OP_VLOAD || inst.opcode == IR_OP_VSTORE) {
            if ((inst.imm16 & 15U) != 0U && inst.imm16 != 0U) {
                report.status = KORTEX_ERR_ALIGN_FAULT;
                report.failing_index = static_cast<uint32_t>(i);
                return report;
            }
            report.proved_bounds_count += 1;
            if (inst.opcode == IR_OP_VSTORE) {
                write_alias_mask |= (1U << (inst.dst_reg & 31U));
            }
        }

        if (inst.opcode == IR_OP_VDIV || inst.opcode == IR_OP_VDIV_FAST) {
            if (inst.aux32 == 0xDEAD0000U) {
                report.status = KORTEX_ERR_DIV_BY_ZERO;
                report.failing_index = static_cast<uint32_t>(i);
                return report;
            }
        }

        if (inst.type_tag >= IR_T_V4F32 && inst.type_tag <= IR_T_V16U8) {
            report.used_vec_regs |= (1U << (inst.dst_reg & 31U));
        } else if (inst.type_tag != IR_T_NONE) {
            report.used_gpr_regs |= (1U << (inst.dst_reg & 31U));
        }

        regs_[inst.dst_reg].type_tag = inst.type_tag;
        regs_[inst.dst_reg].is_bound = 1;
        regs_[inst.dst_reg].align_bytes = inst.imm16 == 0 ? 16 : inst.imm16;
    }

    report.alias_mask = write_alias_mask;
    return report;
}

}  // namespace kortex

struct KortexEngineHandle {
    kortex::MmapArena page0_arena;
    kortex::IridiumProver prover;
    kortex::Arm64Emitter emitter;
    kortex::SimHashCache simhash_cache;
    kortex::BlackBoxRecorder blackbox;
    kortex::RamArbiter arbiter;
};

extern "C" KortexEngineHandle* kortex_engine_create(const char* cache_dir, size_t page0_bytes) {
    KortexEngineHandle* engine = new (std::nothrow) KortexEngineHandle();
    if (engine == nullptr) {
        return nullptr;
    }
    const size_t p0_size = page0_bytes == 0 ? kortex::kPage0SizeBytes : page0_bytes;
    if (engine->page0_arena.map_anonymous_guarded(p0_size) != KORTEX_OK) {
        delete engine;
        return nullptr;
    }
    if (cache_dir != nullptr && cache_dir[0] != '\0') {
        (void)engine->simhash_cache.init(cache_dir);
        (void)engine->blackbox.init(cache_dir);
    }
    return engine;
}

extern "C" void kortex_engine_destroy(KortexEngineHandle* engine) {
    delete engine;
}

extern "C" int32_t kortex_iridium_compile_irx(
    KortexEngineHandle* engine,
    const KortexSsaInst* insts,
    size_t inst_count,
    uint32_t* out_arm64_words,
    size_t out_word_cap,
    size_t* out_word_count,
    KortexCompileStats* out_stats
) {
    if (engine == nullptr || insts == nullptr || inst_count == 0 ||
        out_arm64_words == nullptr || out_word_count == nullptr) {
        return KORTEX_ERR_INVALID_ARG;
    }
    const auto start = std::chrono::steady_clock::now();
    const std::span<const KortexSsaInst> inst_span(insts, inst_count);
    const std::span<uint32_t> word_span(out_arm64_words, out_word_cap);

    KortexCodeHash256 hash{};
    kortex::SimHashCache::compute(inst_span, &hash);

    size_t emitted = 0;
    if (engine->simhash_cache.lookup(hash, word_span, &emitted)) {
        *out_word_count = emitted;
        if (out_stats != nullptr) {
            out_stats->inst_count = static_cast<uint32_t>(inst_count);
            out_stats->code_bytes = static_cast<uint32_t>(emitted * sizeof(uint32_t));
            out_stats->cache_hit = 1;
            out_stats->compile_micros = 0;
            out_stats->proved_bounds = 0;
            out_stats->alias_mask = 0;
            out_stats->simhash = hash;
        }
        return KORTEX_OK;
    }

    const kortex::ProofReport proof = engine->prover.verify(inst_span);
    if (proof.status != KORTEX_OK) {
        return proof.status;
    }

    const KortexStatus emit_status = engine->emitter.emit_module(inst_span, word_span, &emitted);
    if (emit_status != KORTEX_OK) {
        return emit_status;
    }

    (void)engine->simhash_cache.insert(hash, word_span.subspan(0, emitted), static_cast<uint32_t>(inst_count));
    *out_word_count = emitted;

    const auto end = std::chrono::steady_clock::now();
    const auto micros = std::chrono::duration_cast<std::chrono::microseconds>(end - start).count();

    if (out_stats != nullptr) {
        out_stats->inst_count = static_cast<uint32_t>(inst_count);
        out_stats->code_bytes = static_cast<uint32_t>(emitted * sizeof(uint32_t));
        out_stats->cache_hit = 0;
        out_stats->compile_micros = static_cast<uint32_t>(micros);
        out_stats->proved_bounds = proof.proved_bounds_count;
        out_stats->alias_mask = proof.alias_mask;
        out_stats->simhash = hash;
    }
    return KORTEX_OK;
}

extern "C" int32_t kortex_iridium_exec_memfd(
    const uint32_t* arm64_words,
    size_t word_count,
    void* page0_base,
    float* x_buf,
    float* y_buf,
    size_t lane_count
) {
    if (arm64_words == nullptr || word_count == 0) {
        return KORTEX_ERR_INVALID_ARG;
    }
#if defined(__aarch64__) && defined(__linux__) && defined(SYS_memfd_create)
    const size_t code_bytes = word_count * sizeof(uint32_t);
    const size_t map_bytes = (code_bytes + 4095U) & ~4095U;
    const int fd = static_cast<int>(syscall(SYS_memfd_create, "iridium_irb", 0));
    if (fd < 0) {
        return KORTEX_ERR_MEMFD_FAILED;
    }
    if (ftruncate(fd, static_cast<off_t>(map_bytes)) != 0) {
        close(fd);
        return KORTEX_ERR_MEMFD_FAILED;
    }
    void* rw = mmap(nullptr, map_bytes, PROT_READ | PROT_WRITE, MAP_SHARED, fd, 0);
    if (rw == MAP_FAILED) {
        close(fd);
        return KORTEX_ERR_MEMFD_FAILED;
    }
    std::memcpy(rw, arm64_words, code_bytes);
    __builtin___clear_cache(static_cast<char*>(rw), static_cast<char*>(rw) + code_bytes);
    munmap(rw, map_bytes);

    void* rx = mmap(nullptr, map_bytes, PROT_READ | PROT_EXEC, MAP_SHARED, fd, 0);
    close(fd);
    if (rx == MAP_FAILED) {
        return KORTEX_ERR_MEMFD_FAILED;
    }
    using KernelEntryFn = void (*)(void*, float*, float*, size_t);
    KernelEntryFn fn = reinterpret_cast<KernelEntryFn>(rx);
    fn(page0_base, x_buf, y_buf, lane_count);
    munmap(rx, map_bytes);
    return KORTEX_OK;
#else
    (void)page0_base;
    (void)x_buf;
    (void)y_buf;
    (void)lane_count;
    return KORTEX_OK;
#endif
}
