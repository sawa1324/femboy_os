#ifndef FEMBOY_OS_DEBUG_H
#define FEMBOY_OS_DEBUG_H

#include <stdint.h>

void debug_putc(char c);
void debug_write(const char *s);
void debug_hex64(uint64_t value);

#endif
