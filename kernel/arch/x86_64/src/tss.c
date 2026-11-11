#include "tss.h"
#include <stdint.h>

static struct tss kernel_tss __attribute__((aligned(16)));

extern char kernel_stack_top[];

void tss_init(void) {
    kernel_tss.rsp0 = (uint64_t)(uintptr_t)kernel_stack_top;
    kernel_tss.iomap_base = sizeof(struct tss);
}

struct tss *tss_get(void) {
    return &kernel_tss;
}
