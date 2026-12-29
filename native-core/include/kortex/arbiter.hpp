#ifndef KORTEX_ARBITER_HPP
#define KORTEX_ARBITER_HPP

#include <atomic>
#include <cstddef>
#include <cstdint>

namespace kortex {

enum class KortexMode : uint8_t {
    kIdle = 0,
    kInteractiveVoice = 1,
    kDeepForge = 2,
    kGameSandbox = 3,
    kReverseLab = 4
};

class RamArbiter {
public:
    RamArbiter() noexcept = default;

    bool try_acquire(uint64_t required_bytes, KortexMode mode) noexcept {
        uint64_t current = active_bytes_.load(std::memory_order_relaxed);
        if (current + required_bytes > budget_bytes_) {
            return false;
        }
        active_bytes_.fetch_add(required_bytes, std::memory_order_release);
        active_mode_.store(static_cast<uint8_t>(mode), std::memory_order_release);
        return true;
    }

    void release(uint64_t released_bytes) noexcept {
        uint64_t current = active_bytes_.load(std::memory_order_relaxed);
        if (released_bytes >= current) {
            active_bytes_.store(0, std::memory_order_release);
            active_mode_.store(static_cast<uint8_t>(KortexMode::kIdle), std::memory_order_release);
        } else {
            active_bytes_.fetch_sub(released_bytes, std::memory_order_release);
        }
    }

    bool should_disable_ui_blur() const noexcept {
        return active_bytes_.load(std::memory_order_acquire) > 0;
    }

    uint64_t active_bytes() const noexcept {
        return active_bytes_.load(std::memory_order_acquire);
    }

    void set_budget(uint64_t bytes) noexcept { budget_bytes_ = bytes; }

private:
    uint64_t budget_bytes_ = 8ULL * 1024ULL * 1024ULL * 1024ULL;
    std::atomic<uint64_t> active_bytes_{0};
    std::atomic<uint8_t> active_mode_{static_cast<uint8_t>(KortexMode::kIdle)};
};

enum class SlotId : uint8_t {
    kSlot0System = 0,
    kSlot1Kernel = 1,
    kSlot2Rag = 2,
    kSlot3Chat = 3
};

struct alignas(16) KernelKvHeader {
    uint32_t magic;            // 'KKVC' (0x43564B4B)
    uint32_t version;
    uint32_t slot_id;          // SlotId::kSlot1Kernel
    uint32_t token_estimate;   // ~250 tokens
    uint32_t payload_bytes;
    uint32_t fnv1a_checksum;
    uint32_t reserved[2];
};
static_assert(sizeof(KernelKvHeader) == 32, "KernelKvHeader must be 32 bytes");

constexpr uint32_t kKernelKvMagic = 0x43564B4BU;  // 'KKVC'
constexpr uint32_t kKernelKvVersion = 1U;
constexpr uint32_t kSlot1TargetTokens = 250U;

const char* slot1_iridium_kernel_cheatsheet() noexcept;
uint32_t estimate_slot1_tokens(const char* text) noexcept;

class SlotComposer {
public:
    SlotComposer() noexcept = default;
    int32_t pin_slot1_kernel(const char* brains_dir, uint32_t* out_token_estimate) noexcept;
    int32_t load_kernel_kv(
        const char* brains_dir,
        void* out_buf,
        size_t out_cap,
        size_t* out_bytes
    ) const noexcept;
    uint32_t pinned_tokens() const noexcept { return pinned_tokens_; }
    bool slot1_pinned() const noexcept { return slot1_pinned_; }

private:
    uint32_t pinned_tokens_ = 0;
    bool slot1_pinned_ = false;
};

}  // namespace kortex

#ifdef __cplusplus
extern "C" {
#endif

int32_t kortex_arbiter_pin_slot1_kernel(const char* brains_dir, uint32_t* out_token_estimate);
int32_t kortex_arbiter_load_kernel_kv(
    const char* brains_dir,
    void* out_buf,
    size_t out_cap,
    size_t* out_bytes
);

#ifdef __cplusplus
}
#endif

#endif
