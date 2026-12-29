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

class RagVault {
public:
    RagVault() noexcept = default;
    KortexStatus open(const char* index_path, const char* gotcha_path) noexcept;
    size_t partition_bytes() const noexcept { return index_arena_.size(); }
    size_t gotcha_bytes() const noexcept { return gotcha_arena_.size(); }

private:
    MmapArena index_arena_;
    MmapArena gotcha_arena_;
};

}  // namespace kortex

#endif
