#include "kortex/iridium.hpp"
#include <cstdio>
#include <cstring>

#if defined(__ARM_NEON)
#include <arm_neon.h>
#endif

namespace kortex {

SimHashCache::SimHashCache() noexcept = default;

KortexStatus SimHashCache::init(const char* cache_dir) noexcept {
    char idx_path[512];
    char code_path[512];
    std::snprintf(idx_path, sizeof(idx_path), "%s/iridium_cache.sim", cache_dir);
    std::snprintf(code_path, sizeof(code_path), "%s/iridium_cache.mmap", cache_dir);

    const size_t idx_bytes = kSimHashCacheSlots * sizeof(SimHashEntry);
    const size_t code_bytes = kSimHashCacheSlots * 256U * sizeof(uint32_t);
    const KortexStatus s1 = index_arena_.map_file_rw(idx_path, idx_bytes);
    if (s1 != KORTEX_OK) {
        return s1;
    }
    return code_arena_.map_file_rw(code_path, code_bytes);
}

void SimHashCache::compute(std::span<const KortexSsaInst> insts, KortexCodeHash256* out_hash) noexcept {
    if (out_hash == nullptr) {
        return;
    }
    int32_t accum[256] {};
    for (size_t i = 0; i < insts.size(); ++i) {
        const KortexSsaInst& s = insts[i];
        uint64_t h = 0xCBF29CE484222325ULL;
        h = (h ^ s.opcode) * 0x100000001B3ULL;
        h = (h ^ s.type_tag) * 0x100000001B3ULL;
        h = (h ^ static_cast<uint64_t>(s.imm16)) * 0x100000001B3ULL;
        h = (h ^ static_cast<uint64_t>(i & 0x7U)) * 0x100000001B3ULL;
        for (size_t b = 0; b < 256; ++b) {
            const uint64_t mixed = h ^ (b * 0x9E3779B97F4A7C15ULL);
            const uint64_t bit = ((mixed >> (b & 63U)) ^ (mixed >> 17U)) & 1ULL;
            accum[b] += bit ? 1 : -1;
        }
    }
    std::memset(out_hash->bytes, 0, 32);
    for (size_t b = 0; b < 256; ++b) {
        if (accum[b] >= 0) {
            out_hash->bytes[b >> 3U] |= static_cast<uint8_t>(1U << (b & 7U));
        }
    }
}

uint32_t SimHashCache::hamming_distance(const KortexCodeHash256& a, const KortexCodeHash256& b) noexcept {
#if defined(__ARM_NEON)
    const uint8x16_t va0 = vld1q_u8(a.bytes);
    const uint8x16_t vb0 = vld1q_u8(b.bytes);
    const uint8x16_t va1 = vld1q_u8(a.bytes + 16);
    const uint8x16_t vb1 = vld1q_u8(b.bytes + 16);
    const uint8x16_t x0 = vcntq_u8(veorq_u8(va0, vb0));
    const uint8x16_t x1 = vcntq_u8(veorq_u8(va1, vb1));
    return static_cast<uint32_t>(vaddvq_u8(x0) + vaddvq_u8(x1));
#else
    uint32_t dist = 0;
    for (size_t i = 0; i < 32; ++i) {
        uint8_t v = static_cast<uint8_t>(a.bytes[i] ^ b.bytes[i]);
        while (v != 0U) {
            dist += (v & 1U);
            v >>= 1U;
        }
    }
    return dist;
#endif
}

bool SimHashCache::lookup(
    const KortexCodeHash256& hash,
    std::span<uint32_t> out_words,
    size_t* out_count
) noexcept {
    if (!index_arena_.valid() || !code_arena_.valid() || out_count == nullptr) {
        return false;
    }
    SimHashEntry* entries = reinterpret_cast<SimHashEntry*>(index_arena_.data());
    const uint32_t* pool = reinterpret_cast<const uint32_t*>(code_arena_.data());
    for (uint32_t i = 0; i < entry_count_; ++i) {
        if (hamming_distance(entries[i].hash, hash) == 0U &&
            entries[i].word_count > 0 &&
            entries[i].word_count <= out_words.size()) {
            std::memcpy(
                out_words.data(),
                pool + entries[i].word_offset,
                entries[i].word_count * sizeof(uint32_t)
            );
            entries[i].hit_count += 1;
            *out_count = entries[i].word_count;
            return true;
        }
    }
    return false;
}

KortexStatus SimHashCache::insert(
    const KortexCodeHash256& hash,
    std::span<const uint32_t> words,
    uint32_t inst_count
) noexcept {
    if (!index_arena_.valid() || !code_arena_.valid()) {
        return KORTEX_ERR_CACHE_MISS;
    }
    const uint32_t max_words = static_cast<uint32_t>(code_arena_.size() / sizeof(uint32_t));
    if (entry_count_ >= kSimHashCacheSlots || next_word_offset_ + words.size() > max_words) {
        return KORTEX_ERR_MMAP_FAILED;
    }
    SimHashEntry* entries = reinterpret_cast<SimHashEntry*>(index_arena_.data());
    uint32_t* pool = reinterpret_cast<uint32_t*>(code_arena_.data());
    std::memcpy(pool + next_word_offset_, words.data(), words.size() * sizeof(uint32_t));

    SimHashEntry& dst = entries[entry_count_++];
    dst.hash = hash;
    dst.word_offset = next_word_offset_;
    dst.word_count = static_cast<uint32_t>(words.size());
    dst.inst_count = inst_count;
    dst.hit_count = 1;
    next_word_offset_ += dst.word_count;
    return KORTEX_OK;
}

}  // namespace kortex

extern "C" void kortex_simhash256_compute(
    const KortexSsaInst* insts,
    size_t inst_count,
    KortexCodeHash256* out_hash
) {
    kortex::SimHashCache::compute(std::span<const KortexSsaInst>(insts, inst_count), out_hash);
}

extern "C" uint32_t kortex_simhash256_hamming(
    const KortexCodeHash256* a,
    const KortexCodeHash256* b
) {
    if (a == nullptr || b == nullptr) {
        return 256U;
    }
    return kortex::SimHashCache::hamming_distance(*a, *b);
}
