#ifndef KORTEX_RAG_VAULT_HPP
#define KORTEX_RAG_VAULT_HPP

#include "kortex/iridium.hpp"
#include <cstdint>

namespace kortex {

struct alignas(16) PackedRagPointer {
    uint64_t byte_offset;
    uint32_t byte_len;
    uint32_t partition_id;
    uint32_t salience_q16;
    uint32_t flags;
    uint8_t reserved[8];
};
static_assert(sizeof(PackedRagPointer) == 32, "PackedRagPointer must be 32 bytes");

struct alignas(16) GotchaRecord {
    uint64_t created_epoch_s;
    KortexCodeHash256 signature;
    uint32_t severity;
    uint32_t hit_count;
    char rule[184];
};
static_assert(sizeof(GotchaRecord) == 232, "GotchaRecord must be 232 bytes");

struct alignas(16) SystemBrainHeader {
    uint32_t magic;            // 'KBRN' (0x4E52424B)
    uint32_t version;
    uint32_t entry_count;
    uint32_t payload_bytes;
    uint32_t fnv1a_checksum;
    uint32_t reserved[3];
};
static_assert(sizeof(SystemBrainHeader) == 32, "SystemBrainHeader must be 32 bytes");

struct alignas(16) SystemBrainSimEntry {
    KortexCodeHash256 hash;
    uint32_t byte_offset;
    uint32_t byte_len;
    uint32_t category_id;      // 1=ISA, 2=Rosetta, 3=SelfArch
    uint32_t reserved;
};
static_assert(sizeof(SystemBrainSimEntry) == 48, "SystemBrainSimEntry must be 48 bytes");

constexpr uint32_t kSystemBrainMagic = 0x4E52424BU;  // 'KBRN'
constexpr uint32_t kSystemBrainVersion = 1U;
constexpr uint32_t kBrainCatIsa = 1U;
constexpr uint32_t kBrainCatRosetta = 2U;
constexpr uint32_t kBrainCatSelfArch = 3U;

const char* system_brain_isa_reference() noexcept;
const char* system_brain_rosetta_pairs() noexcept;
const char* system_brain_self_arch_map() noexcept;

class RagVault {
public:
    RagVault() noexcept = default;
    KortexStatus open(const char* index_path, const char* gotcha_path) noexcept;
    KortexStatus ensure_system_brain(const char* brains_dir) noexcept;
    size_t partition_bytes() const noexcept { return index_arena_.size(); }
    size_t gotcha_bytes() const noexcept { return gotcha_arena_.size(); }

private:
    MmapArena index_arena_;
    MmapArena gotcha_arena_;
};

}  // namespace kortex

#ifdef __cplusplus
extern "C" {
#endif

int32_t kortex_seed_system_brain(const char* brains_dir);

#ifdef __cplusplus
}
#endif

#endif
