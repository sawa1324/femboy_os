#include "gdt.h"
#include "tss.h"

#include <stdint.h>

#define GDT_ENTRIES 5
#define TSS_SELECTOR 0x18

static uint64_t gdt[GDT_ENTRIES] __attribute__((aligned(16)));
static struct gdt_descriptor gdtr;

extern void gdt_load(const struct gdt_descriptor *pointer);

static void gdt_set_tss(uint64_t *entry, struct tss *tss) {
    uint64_t base = (uint64_t)(uintptr_t)tss;
    uint64_t limit = sizeof(struct tss) - 1;

    entry[0] =
        (limit & 0xFFFF) |
        ((base & 0xFFFFFF) << 16) |
        (0x89ULL << 40) |
        (((limit >> 16) & 0xF) << 48) |
        (((base >> 24) & 0xFF) << 56);

    entry[1] = base >> 32;
}

void gdt_init(void) {
    struct tss *tss;

    gdt[0] = 0;
    gdt[1] = 0x00AF9A000000FFFFULL;
    gdt[2] = 0x00CF92000000FFFFULL;

    tss_init();
    tss = tss_get();

    gdt_set_tss(&gdt[3], tss);

    gdtr.limit = sizeof(gdt) - 1;
    gdtr.base = (uint64_t)(uintptr_t)gdt;

    gdt_load(&gdtr);

    uint16_t selector = TSS_SELECTOR;
    __asm__ volatile ("ltr %0" : : "r"(selector));
}
