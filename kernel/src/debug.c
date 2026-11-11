#include <stdint.h>
#include "debug.h"

static inline void outb(uint16_t port, uint8_t value) {
    __asm__ volatile ("outb %0, %1" : : "a"(value), "Nd"(port));
}

void debug_putc(char c) {
    outb(0xE9, (uint8_t)c);
}

void debug_write(const char *s) {
    while (*s) debug_putc(*s++);
}

void debug_hex64(uint64_t value) {
    static const char hex[] = "0123456789ABCDEF";

    for (int i = 60; i >= 0; i -= 4)
        debug_putc(hex[(value >> i) & 0xF]);
}
