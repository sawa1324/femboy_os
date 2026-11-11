#include "idt.h"
#include <stdint.h>
#include <stddef.h>

#define IDT_ENTRIES 256
#define IDT_INTERRUPT_GATE 0x8E

struct idt_entry {
    uint16_t offset_low;
    uint16_t selector;
    uint8_t ist;
    uint8_t type_attr;
    uint16_t offset_middle;
    uint32_t offset_high;
    uint32_t reserved;
} __attribute__((packed));

struct idt_pointer {
    uint16_t limit;
    uint64_t base;
} __attribute__((packed));

static struct idt_entry idt[IDT_ENTRIES]
    __attribute__((aligned(16)));

static struct idt_pointer idtr;

extern void *isr_stub_table[];

static void idt_set_gate(
    uint8_t vector,
    void *handler
) {
    uint64_t address = (uint64_t)(uintptr_t)handler;

    idt[vector].offset_low = address & 0xFFFF;
    idt[vector].selector = 0x08;
    idt[vector].ist = 0;
    idt[vector].type_attr = IDT_INTERRUPT_GATE;
    idt[vector].offset_middle = (address >> 16) & 0xFFFF;
    idt[vector].offset_high = (address >> 32) & 0xFFFFFFFF;
    idt[vector].reserved = 0;
}

extern void idt_load(const struct idt_pointer *pointer);

void idt_init(void) {
    for (uint16_t i = 0; i < IDT_ENTRIES; i++) {
        idt_set_gate(i, isr_stub_table[i]);
    }

    idtr.limit = sizeof(idt) - 1;
    idtr.base = (uint64_t)(uintptr_t)idt;

    idt_load(&idtr);
}

