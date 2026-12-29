#ifndef KORTEX_IRIDIUM_HPP
#define KORTEX_IRIDIUM_HPP

#include "kortex/kortex_c.h"
#include <cstddef>
#include <cstdint>
#include <span>
#include <string_view>

namespace kortex {

constexpr size_t kPage0SizeBytes = 4096;
constexpr size_t kGuardPageBytes = 4096;
constexpr size_t kMaxRegisters = 32;
constexpr size_t kSimHashCacheSlots = 256;
constexpr size_t kMaxKernelWords = 4096;
constexpr size_t kBlackBoxSlotCount = 4;
constexpr size_t kBlackBoxSlotBytes = 65536;

struct alignas(16) RegSigilState {
    uint8_t type_tag;
    uint8_t is_bound;
    uint8_t is_noalias;
    uint8_t access_mode;
    uint16_t len_reg;
    uint16_t align_bytes;
    int8_t unit_m;
    int8_t unit_l;
    int8_t unit_t;
    uint8_t reserved[5];
};
static_assert(sizeof(RegSigilState) == 16, "RegSigilState must be 16 bytes");

struct ProofReport {
    KortexStatus status;
    uint32_t failing_index;
    uint32_t proved_bounds_count;
    uint32_t alias_mask;
    uint32_t used_vec_regs;
    uint32_t used_gpr_regs;
};

struct alignas(16) SimHashEntry {
    KortexCodeHash256 hash;
    uint32_t word_offset;
    uint32_t word_count;
    uint32_t inst_count;
    uint32_t hit_count;
};
static_assert(sizeof(SimHashEntry) == 48, "SimHashEntry must be 48 bytes");

class MmapArena {
public:
    MmapArena() noexcept;
    ~MmapArena() noexcept;

    MmapArena(const MmapArena&) = delete;
    MmapArena& operator=(const MmapArena&) = delete;

    KortexStatus map_anonymous_guarded(size_t usable_bytes) noexcept;
    KortexStatus map_file_rw(const char* path, size_t bytes) noexcept;
    void unmap() noexcept;

    uint8_t* data() noexcept { return base_; }
    const uint8_t* data() const noexcept { return base_; }
    size_t size() const noexcept { return usable_bytes_; }
    bool valid() const noexcept { return base_ != nullptr; }

private:
    uint8_t* raw_mapping_ = nullptr;
    uint8_t* base_ = nullptr;
    size_t raw_bytes_ = 0;
    size_t usable_bytes_ = 0;
    int fd_ = -1;
    bool guarded_ = false;
};

class IridiumProver {
public:
    ProofReport verify(std::span<const KortexSsaInst> insts) noexcept;

private:
    RegSigilState regs_[kMaxRegisters];
};

class Arm64Emitter {
public:
    KortexStatus emit_module(
        std::span<const KortexSsaInst> insts,
        std::span<uint32_t> out_words,
        size_t* out_count
    ) noexcept;

    static uint32_t encode_ld1_4s(uint8_t rt, uint8_t rn) noexcept;
    static uint32_t encode_st1_4s(uint8_t rt, uint8_t rn) noexcept;
    static uint32_t encode_p0_ldr_x28(uint8_t rt, uint16_t byte_offset) noexcept;
    static uint32_t encode_p0_str_x28(uint8_t rt, uint16_t byte_offset) noexcept;
    static uint32_t encode_fadd_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_fsub_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_fmul_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_fdiv_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_fmla_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_frsqrte_4s(uint8_t rd, uint8_t rn) noexcept;
    static uint32_t encode_frsqrts_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_dup_4s(uint8_t rd, uint8_t rn) noexcept;
    static uint32_t encode_bsl_16b(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_fcmgt_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_fcmeq_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept;
    static uint32_t encode_subs_imm(uint8_t rd, uint8_t rn, uint16_t imm12) noexcept;
    static uint32_t encode_bne_rel(int32_t word_offset) noexcept;
    static uint32_t encode_ret() noexcept;
};

class SimHashCache {
public:
    SimHashCache() noexcept;
    KortexStatus init(const char* cache_dir) noexcept;
    static void compute(std::span<const KortexSsaInst> insts, KortexCodeHash256* out_hash) noexcept;
    static uint32_t hamming_distance(const KortexCodeHash256& a, const KortexCodeHash256& b) noexcept;

    bool lookup(const KortexCodeHash256& hash, std::span<uint32_t> out_words, size_t* out_count) noexcept;
    KortexStatus insert(const KortexCodeHash256& hash, std::span<const uint32_t> words, uint32_t inst_count) noexcept;

private:
    MmapArena index_arena_;
    MmapArena code_arena_;
    uint32_t entry_count_ = 0;
    uint32_t next_word_offset_ = 0;
};

class BlackBoxRecorder {
public:
    BlackBoxRecorder() noexcept;
    KortexStatus init(const char* dir_path) noexcept;
    KortexStatus write_slot(uint32_t slot, const void* payload, size_t bytes) noexcept;
    KortexStatus read_slot(uint32_t slot, void* out_payload, size_t cap, size_t* out_bytes) const noexcept;

private:
    MmapArena ring_arena_;
};

struct alignas(16) BlackBoxHeader {
    uint32_t magic;
    uint32_t slot_index;
    uint32_t payload_bytes;
    uint32_t fnv1a_checksum;
    uint64_t timestamp_ns;
    uint64_t reserved;
};
static_assert(sizeof(BlackBoxHeader) == 32, "BlackBoxHeader must be 32 bytes");

}  // namespace kortex

#endif
