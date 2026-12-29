#ifndef KORTEX_WATCHDOG_HPP
#define KORTEX_WATCHDOG_HPP

#include "kortex/iridium.hpp"
#include <cstdint>

namespace kortex {

struct SamplerFrame {
    uint8_t active_opcode;
    uint8_t expected_arity;
    uint8_t filled_args;
    uint8_t required_sigil;
};

class StreamingVerifier {
public:
    StreamingVerifier() noexcept;

    void reset() noexcept;
    void bind_register(uint8_t reg_idx, uint8_t type_tag) noexcept;
    bool is_token_type_allowed(uint8_t candidate_type_tag) const noexcept;
    bool accept_opcode(uint8_t opcode, uint8_t arity, uint8_t required_sigil) noexcept;
    bool accept_operand(uint8_t reg_idx, uint8_t type_tag) noexcept;
    bool needs_rollback() const noexcept { return rollback_pending_; }
    uint32_t last_stmt_pos() const noexcept { return last_stmt_token_pos_; }
    void mark_stmt_boundary(uint32_t token_pos) noexcept;
    void clear_rollback() noexcept { rollback_pending_ = false; }

private:
    SamplerFrame stack_[64];
    uint32_t depth_ = 0;
    uint8_t reg_types_[kMaxRegisters];
    uint32_t last_stmt_token_pos_ = 0;
    bool rollback_pending_ = false;
};

}  // namespace kortex

#endif
