#include "keyboard.h"
#include "shell.h"
#include "timer.h"
#include <stdint.h>
#include <stddef.h>
#include <limine.h>
#include "framebuffer.h"
#include "console.h"
#include "debug.h"
#include "gdt.h"

#define INPUT_SIZE 256

extern void gdt_check(uint16_t *selectors);
extern void idt_check(void *descriptor);

struct __attribute__((packed)) idt_descriptor {
    uint16_t limit;
    uint64_t base;
};


static void print_hex64(uint64_t value) {
    static const char hex[] = "0123456789ABCDEF";

    for (int i = 60; i >= 0; i -= 4)
        console_putchar(hex[(value >> i) & 0xF]);
}

static void print_hex16(uint16_t value) {
    static const char hex[] = "0123456789ABCDEF";

    for (int i = 12; i >= 0; i -= 4)
        console_putchar(hex[(value >> i) & 0xF]);
}

__attribute__((used, section(".limine_requests")))
static volatile uint64_t base_revision[3] = LIMINE_BASE_REVISION(6);

__attribute__((used, section(".limine_requests")))
static volatile struct limine_framebuffer_request framebuffer_request = {
    .id = LIMINE_FRAMEBUFFER_REQUEST_ID,
    .revision = 0
};

__attribute__((used, section(".limine_requests")))
static volatile struct limine_hhdm_request hhdm_request = {
    .id = LIMINE_HHDM_REQUEST_ID,
    .revision = 0
};

__attribute__((used, section(".limine_requests")))
static volatile struct limine_memmap_request memmap_request = {
    .id = LIMINE_MEMMAP_REQUEST_ID,
    .revision = 0
};

__attribute__((used, section(".limine_requests_start")))
static volatile uint64_t requests_start_marker[] = LIMINE_REQUESTS_START_MARKER;

__attribute__((used, section(".limine_requests_end")))
static volatile uint64_t requests_end_marker[] = LIMINE_REQUESTS_END_MARKER;

static void halt(void) {
    for (;;) {
        __asm__ volatile ("cli; hlt");
    }
}

void kmain(void) {
    if (!LIMINE_BASE_REVISION_SUPPORTED(base_revision))
        halt();

    if (framebuffer_request.response == NULL ||
        framebuffer_request.response->framebuffer_count < 1)
        halt();

    struct limine_framebuffer *fb =
        framebuffer_request.response->framebuffers[0];

    if (!framebuffer_init(fb))
        halt();

    console_init();

    uint16_t selectors[3];
    gdt_check(selectors);

    console_write("GDT DIAGNOSTICS\\n");
    console_write("CS: 0x");
    print_hex16(selectors[0]);
    console_write("\\nDS: 0x");
    print_hex16(selectors[1]);
    console_write("\\nSS: 0x");
    print_hex16(selectors[2]);
    console_write("\\n\\n");

    struct gdt_descriptor current_gdt;
    gdt_read(&current_gdt);

    uint16_t tr_selector;
    __asm__ volatile ("str %0" : "=r"(tr_selector));

    debug_write("TASK REGISTER: 0x");
    debug_hex64(tr_selector);
    debug_putc('\n');


    debug_write("HHDM DIAGNOSTICS\n");

    if (hhdm_request.response != NULL) {
        uint64_t offset = hhdm_request.response->offset;

        debug_write("HHDM OFFSET: 0x");
        debug_hex64(offset);
        debug_putc('\n');

        debug_write("GDT VIRTUAL: 0x");
        debug_hex64(current_gdt.base);
        debug_putc('\n');

        if (current_gdt.base >= offset) {
            debug_write("GDT PHYSICAL: 0x");
            debug_hex64(current_gdt.base - offset);
            debug_putc('\n');
        }
    } else {
        debug_write("HHDM RESPONSE MISSING\n");
    }


    debug_write("MEMORY MAP DIAGNOSTICS\n");

    if (memmap_request.response != NULL) {
        uint64_t physical = current_gdt.base -
                            hhdm_request.response->offset;
        uint64_t count = memmap_request.response->entry_count;
        int found = 0;

        for (uint64_t i = 0; i < count; i++) {
            struct limine_memmap_entry *entry =
                memmap_request.response->entries[i];

            if (physical >= entry->base &&
                physical - entry->base < entry->length) {

                found = 1;

                debug_write("GDT MEMORY BASE: 0x");
                debug_hex64(entry->base);
                debug_putc('\n');

                debug_write("GDT MEMORY LENGTH: 0x");
                debug_hex64(entry->length);
                debug_putc('\n');

                debug_write("GDT MEMORY TYPE: ");
                debug_hex64(entry->type);
                debug_putc('\n');

                if (entry->length - (physical - entry->base) >=
                    (uint64_t)current_gdt.limit + 1) {
                    debug_write("GDT RANGE: FULLY COVERED\n");
                } else {
                    debug_write("GDT RANGE: PARTIALLY COVERED\n");
                }

                break;
            }
        }

        if (!found)
            debug_write("GDT MEMORY RANGE NOT FOUND\n");
    } else {
        debug_write("MEMMAP RESPONSE MISSING\n");
    }

    debug_write("\\nGDT DUMP BEGIN\\n");
    debug_write("BASE: 0x");
    debug_hex64(current_gdt.base);
    debug_write("\\nLIMIT: 0x");
    debug_hex64(current_gdt.limit);
    debug_write("\n");


    debug_write("GDT ENTRIES BEGIN\n");

    volatile const uint64_t *gdt =
        (volatile const uint64_t *)(uintptr_t)current_gdt.base;

    for (uint64_t i = 0; i <= current_gdt.limit / 8; i++) {
        debug_write("GDT[");
        debug_putc('0' + (char)i);
        debug_write("] = 0x");
        debug_hex64(gdt[i]);
        debug_putc('\n');
    }

    debug_write("GDT ENTRIES END\n");

    struct idt_descriptor current_idt;
    idt_check(&current_idt);

    debug_write("IDTR DIAGNOSTICS\n");

    debug_write("IDTR LIMIT: 0x");
    debug_hex64(current_idt.limit);
    debug_putc('\n');

    debug_write("IDTR BASE: 0x");
    debug_hex64(current_idt.base);
    debug_putc('\n');


    console_write("IDT DIAGNOSTICS\\nLIMIT: 0x");
    print_hex16(current_idt.limit);
    console_write("\\nBASE: 0x");
    print_hex64(current_idt.base);
    console_write("\\n\\n");

    debug_write("LOADING OWN GDT...\n");
    gdt_init();
    debug_write("OWN GDT LOADED\n");

    struct gdt_descriptor loaded_gdtr;
    gdt_read(&loaded_gdtr);

    debug_write("OWN GDTR BASE: 0x");
    debug_hex64(loaded_gdtr.base);
    debug_write("\nOWN GDTR LIMIT: 0x");
    debug_hex64(loaded_gdtr.limit);
    debug_write("\n");

    uint16_t cs, ds, ss, tr;
    __asm__ volatile ("mov %%cs, %0" : "=r"(cs));
    __asm__ volatile ("mov %%ds, %0" : "=r"(ds));
    __asm__ volatile ("mov %%ss, %0" : "=r"(ss));
    __asm__ volatile ("str %0" : "=r"(tr));

    debug_write("NEW CS: 0x");
    debug_hex64(cs);
    debug_write("\nNEW DS: 0x");
    debug_hex64(ds);
    debug_write("\nNEW SS: 0x");
    debug_hex64(ss);
    debug_write("\nNEW TR: 0x");
    debug_hex64(tr);
    debug_write("\n");

    timer_init();
    keyboard_init();

    console_write("FEMBOY OS\n");

    console_write("KERNEL INITIALIZED\n");
    console_write("FRAMEBUFFER READY\n\n");

    shell_init();

    char input[INPUT_SIZE];
    size_t length = 0;

    console_write("> ");

    for (;;) {
        console_update_cursor();

        int c = keyboard_getchar();

        if (c < 0) {
            __asm__ volatile ("pause");
            continue;
        }

        if (c == '\n') {
            input[length] = '\0';
            console_putchar('\n');

            shell_history_add(input);
            shell_handle_line(input);

            length = 0;
            console_write("> ");
        }
        else if (c == '\b') {
            if (length > 0) {
                length--;
                console_putchar('\b');
            }
        }
        else if (c >= 32 && c <= 126) {
            if (length < INPUT_SIZE - 1) {
                input[length++] = (char)c;
                console_putchar((char)c);
            }
        }
    }
}
