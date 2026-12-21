package com.spells729.spell;

/**
 * 从完整法术（或法杖上已装配法术）的 NBT 解析出的只读数据：
 * 法术注册路径 + 该法术的固定参数（位置/方向/数量/排布方式/初速）。
 */
public record SpellData(String spellPath, SpellParameters parameters) {
}
