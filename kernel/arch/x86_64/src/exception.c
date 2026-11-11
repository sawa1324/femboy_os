#include <stdint.h>
#include "console.h"

void exception_handler(uint64_t *stack) {
    uint64_t exception = stack[15];
    uint64_t error_code = stack[16];
    uint64_t rip = stack[17];

    console_write("\n\n");
    console_write("!!! CPU EXCEPTION !!!\n");
    console_write("FATAL: Kernel exception occurred.\n");

    (void)error_code;
    (void)exception;
    (void)rip;

    for (;;) {
        __asm__ volatile ("cli; hlt");
    }
}
