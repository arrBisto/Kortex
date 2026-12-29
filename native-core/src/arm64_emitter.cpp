#include "kortex/iridium.hpp"

namespace kortex {

uint32_t Arm64Emitter::encode_ld1_4s(uint8_t rt, uint8_t rn) noexcept {
    return 0x4C407800U | (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rt & 31U);
}

uint32_t Arm64Emitter::encode_st1_4s(uint8_t rt, uint8_t rn) noexcept {
    return 0x4C007800U | (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rt & 31U);
}

uint32_t Arm64Emitter::encode_p0_ldr_x28(uint8_t rt, uint16_t byte_offset) noexcept {
    const uint32_t imm12 = static_cast<uint32_t>((byte_offset / 8U) & 0xFFFU);
    return 0xF9400380U | (imm12 << 10U) | static_cast<uint32_t>(rt & 31U);
}

uint32_t Arm64Emitter::encode_p0_str_x28(uint8_t rt, uint16_t byte_offset) noexcept {
    const uint32_t imm12 = static_cast<uint32_t>((byte_offset / 8U) & 0xFFFU);
    return 0xF9000380U | (imm12 << 10U) | static_cast<uint32_t>(rt & 31U);
}

uint32_t Arm64Emitter::encode_fadd_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x4E20D400U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_fsub_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x4EA0D400U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_fmul_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x6E20DC00U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_fdiv_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x6E20FC00U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_fmla_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x4E20CC00U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_frsqrte_4s(uint8_t rd, uint8_t rn) noexcept {
    return 0x6EA1D800U | (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_frsqrts_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x4EA0FC00U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_dup_4s(uint8_t rd, uint8_t rn) noexcept {
    return 0x4E040400U | (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_bsl_16b(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x6E601C00U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_fcmgt_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x6EA0E400U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_fcmeq_4s(uint8_t rd, uint8_t rn, uint8_t rm) noexcept {
    return 0x4E20E400U | (static_cast<uint32_t>(rm & 31U) << 16U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_subs_imm(uint8_t rd, uint8_t rn, uint16_t imm12) noexcept {
    return 0xF1000000U | (static_cast<uint32_t>(imm12 & 0xFFFU) << 10U) |
           (static_cast<uint32_t>(rn & 31U) << 5U) | static_cast<uint32_t>(rd & 31U);
}

uint32_t Arm64Emitter::encode_bne_rel(int32_t word_offset) noexcept {
    const uint32_t imm19 = static_cast<uint32_t>(word_offset) & 0x7FFFFU;
    return 0x54000001U | (imm19 << 5U);
}

uint32_t Arm64Emitter::encode_ret() noexcept {
    return 0xD65F03C0U;
}

KortexStatus Arm64Emitter::emit_module(
    std::span<const KortexSsaInst> insts,
    std::span<uint32_t> out_words,
    size_t* out_count
) noexcept {
    if (out_count == nullptr) {
        return KORTEX_ERR_INVALID_ARG;
    }
    size_t pos = 0;
    size_t loop_head = 0;

    for (size_t i = 0; i < insts.size(); ++i) {
        if (pos + 2 >= out_words.size()) {
            return KORTEX_ERR_INVALID_ARG;
        }
        const KortexSsaInst& s = insts[i];
        switch (s.opcode) {
            case IR_OP_VLOAD:
                out_words[pos++] = encode_ld1_4s(s.dst_reg, s.src1_reg);
                break;
            case IR_OP_VSTORE:
                out_words[pos++] = encode_st1_4s(s.src2_reg, s.dst_reg);
                break;
            case IR_OP_P0_LD:
                out_words[pos++] = encode_p0_ldr_x28(s.dst_reg, s.imm16);
                break;
            case IR_OP_P0_ST:
                out_words[pos++] = encode_p0_str_x28(s.src1_reg, s.imm16);
                break;
            case IR_OP_VADD:
                out_words[pos++] = encode_fadd_4s(s.dst_reg, s.src1_reg, s.src2_reg);
                break;
            case IR_OP_VSUB:
                out_words[pos++] = encode_fsub_4s(s.dst_reg, s.src1_reg, s.src2_reg);
                break;
            case IR_OP_VMUL:
                out_words[pos++] = encode_fmul_4s(s.dst_reg, s.src1_reg, s.src2_reg);
                break;
            case IR_OP_VDIV:
            case IR_OP_VDIV_FAST:
                out_words[pos++] = encode_fdiv_4s(s.dst_reg, s.src1_reg, s.src2_reg);
                break;
            case IR_OP_VFMA:
                out_words[pos++] = encode_fmla_4s(s.dst_reg, s.src1_reg, s.src2_reg);
                break;
            case IR_OP_VRSQRT_FAST:
                out_words[pos++] = encode_frsqrte_4s(s.dst_reg, s.src1_reg);
                out_words[pos++] = encode_frsqrts_4s(s.dst_reg, s.src1_reg, s.dst_reg);
                break;
            case IR_OP_VSPLAT:
                out_words[pos++] = encode_dup_4s(s.dst_reg, s.src1_reg);
                break;
            case IR_OP_SEL:
                out_words[pos++] = encode_bsl_16b(s.dst_reg, s.src2_reg, s.src3_reg);
                break;
            case IR_OP_CMP_LT:
                out_words[pos++] = encode_fcmgt_4s(s.dst_reg, s.src2_reg, s.src1_reg);
                break;
            case IR_OP_CMP_EQ:
                out_words[pos++] = encode_fcmeq_4s(s.dst_reg, s.src1_reg, s.src2_reg);
                break;
            case IR_OP_LOOP_BEGIN:
                loop_head = pos;
                break;
            case IR_OP_LOOP_END: {
                out_words[pos++] = encode_subs_imm(s.dst_reg, s.dst_reg, s.imm16 == 0 ? 4 : s.imm16);
                const int32_t rel = static_cast<int32_t>(loop_head) - static_cast<int32_t>(pos);
                out_words[pos++] = encode_bne_rel(rel);
                break;
            }
            case IR_OP_RET:
                out_words[pos++] = encode_ret();
                break;
            default:
                out_words[pos++] = 0xD503201FU;  // NOP
                break;
        }
    }

    if (pos == 0 || out_words[pos - 1] != encode_ret()) {
        if (pos >= out_words.size()) {
            return KORTEX_ERR_INVALID_ARG;
        }
        out_words[pos++] = encode_ret();
    }
    *out_count = pos;
    return KORTEX_OK;
}

}  // namespace kortex
