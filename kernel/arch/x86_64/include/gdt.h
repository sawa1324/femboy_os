#ifndef FEMBOY_OS_GDT_H
#define FEMBOY_OS_GDT_H

#include <stdint.h>

struct gdt_descriptor {
    uint16_t limit;
    uint64_t base;
} __attribute__((packed));

void gdt_init(void);
void gdt_read(struct gdt_descriptor *pointer);

#endif
