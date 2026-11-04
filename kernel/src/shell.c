#include <stddef.h>
#include <stdint.h>
#include "shell.h"
#include "console.h"
#include "timer.h"
#include "framebuffer.h"
#include "assets/logo.h"

static int string_equal(const char *a, const char *b) {
    while (*a && *b) {
        if (*a != *b)
            return 0;
        a++;
        b++;
    }
    return *a == *b;
}

static int starts_with(const char *str, const char *prefix) {
    while (*prefix) {
        if (*str != *prefix)
            return 0;
        str++;
        prefix++;
    }
    return 1;
}

static void print_number(uint64_t value) {
    char buffer[21];
    int i = 0;

    if (value == 0) {
        console_putchar('0');
        return;
    }

    while (value > 0) {
        buffer[i++] = '0' + (value % 10);
        value /= 10;
    }

    while (i > 0)
        console_putchar(buffer[--i]);
}



#define HISTORY_SIZE 16
#define HISTORY_LINE_SIZE 256

static char command_history[HISTORY_SIZE][HISTORY_LINE_SIZE];
static size_t history_count = 0;
static size_t history_next = 0;

void shell_history_add(const char *line) {
    if (line == NULL || line[0] == '\0')
        return;

    size_t i = 0;
    while (line[i] && i < HISTORY_LINE_SIZE - 1) {
        command_history[history_next][i] = line[i];
        i++;
    }
    command_history[history_next][i] = '\0';

    history_next = (history_next + 1) % HISTORY_SIZE;

    if (history_count < HISTORY_SIZE)
        history_count++;
}

static void shell_history_print(void) {
    if (history_count == 0) {
        console_write("Command history is empty.\n");
        return;
    }

    size_t first =
        (history_next + HISTORY_SIZE - history_count) % HISTORY_SIZE;

    for (size_t i = 0; i < history_count; i++) {
        size_t index = (first + i) % HISTORY_SIZE;

        print_number(i + 1);
        console_write(". ");
        console_write(command_history[index]);
        console_putchar('\n');
    }
}

static void shell_reboot(void) {
    console_write("Rebooting...\n");
    __asm__ volatile ("cli");

    /* Wait until the keyboard controller input buffer is empty. */
    for (volatile uint32_t i = 0; i < 1000000; i++) {
        uint8_t status;
        __asm__ volatile ("inb $0x64, %0" : "=a"(status));

        if (!(status & 0x02))
            break;
    }

    /* 8042 keyboard-controller reset command. */
    __asm__ volatile ("outb %0, %1" : : "a"((uint8_t)0xFE), "Nd"((uint16_t)0x64));

    for (;;)
        __asm__ volatile ("hlt");
}

static void shell_shutdown(void) {
    console_write("Shutting down...\n");
    __asm__ volatile ("cli");

    /* QEMU/ACPI S5 power-off request (q35). */
    __asm__ volatile ("outw %0, %1" : : "a"((uint16_t)0x2000), "Nd"((uint16_t)0x604));
    __asm__ volatile ("outw %0, %1" : : "a"((uint16_t)0x2000), "Nd"((uint16_t)0xB004));

    for (;;)
        __asm__ volatile ("hlt");
}

extern const uint8_t font8x8_basic[128][8];

static void neofetch_draw_text(
    uint64_t x, uint64_t y, const char *str, uint32_t color
) {
    while (*str) {
        uint8_t c = (uint8_t)*str++;

        if (c >= 128)
            c = '?';

        for (uint64_t gy = 0; gy < 8; gy++) {
            for (uint64_t gx = 0; gx < 8; gx++) {
                if (font8x8_basic[c][gy] & (0x80 >> gx))
                    framebuffer_put_pixel(x + gx, y + gy, color);
            }
        }

        x += 9;
    }
}

static void neofetch_draw_number(
    uint64_t x, uint64_t y, uint64_t value, uint32_t color
) {
    char buffer[21];
    int i = 0;

    if (value == 0) {
        neofetch_draw_text(x, y, "0", color);
        return;
    }

    while (value > 0 && i < 20) {
        buffer[i++] = '0' + value % 10;
        value /= 10;
    }

    while (i > 0) {
        char digit[2] = { buffer[--i], '\0' };
        neofetch_draw_text(x, y, digit, color);
        x += 9;
    }
}

static void shell_neofetch(void) {
    uint32_t color =
        console_get_theme() == CONSOLE_THEME_PASTEL
            ? 0x70465D
            : 0xE6E6F0;

    const uint64_t x = 252;
    const uint64_t y = 64;

    framebuffer_draw_grayscale(
        24, 64, 192, 126,
        logo_pixels, LOGO_WIDTH, LOGO_HEIGHT
    );

    neofetch_draw_text(x, y, "FEMBOY OS", color);
    neofetch_draw_text(x, y + 16, "-------------------------", color);
    neofetch_draw_text(x, y + 32, "OS:       Femboy OS", color);
    neofetch_draw_text(x, y + 48, "Version:  0.2.0", color);
    neofetch_draw_text(x, y + 64, "Kernel:   Custom x86_64", color);
    neofetch_draw_text(x, y + 80, "Shell:    Femboy Shell 0.2", color);
    neofetch_draw_text(x, y + 96, "User:     root", color);
    neofetch_draw_text(x, y + 112, "Uptime:", color);

    neofetch_draw_number(
        x + 72, y + 112,
        timer_milliseconds() / 1000, color
    );

    neofetch_draw_text(x + 72, y + 112, " seconds", color);

    neofetch_draw_text(x, y + 128, "Theme:", color);

    if (console_get_theme() == CONSOLE_THEME_PASTEL)
        neofetch_draw_text(x + 72, y + 128, "Pastel", color);
    else
        neofetch_draw_text(x + 72, y + 128, "Dark", color);

    console_set_cursor(0, 26);
}


void shell_init(void) {
    shell_neofetch();
}

void shell_handle_line(const char *line) {
    if (line == NULL || line[0] == '\0')
        return;

    if (string_equal(line, "help")) {
        console_write("Available commands:\n");
        console_write("  help     - Show commands\n");
        console_write("  about    - About Femboy OS\n");
        console_write("  version  - Show system version\n");
        console_write("  clear    - Clear screen\n");
        console_write("  echo     - Print text\n");
        console_write("  whoami   - Show current user\n");
        console_write("  uname    - Show system information\n");
        console_write("  uptime   - Show system uptime\n");
        console_write("  history  - Show recent commands\n");
        console_write("  reboot   - Restart the system\n");
        console_write("  shutdown - Power off the system\n");
        console_write("  theme    - Switch color theme\n");
        console_write("  color    - Show or set console colors\n");
        console_write("  neofetch - Show system information\n");
    }
    else if (string_equal(line, "about")) {
        console_write("Femboy OS is an independent x86_64 OS.\n");
    }
    else if (string_equal(line, "version")) {
        console_write("Femboy OS 0.2.0\n");
    }
    else if (string_equal(line, "whoami")) {
        console_write("root\n");
    }
    else if (string_equal(line, "uname")) {
        console_write("Femboy OS x86_64\n");
    }
    else if (string_equal(line, "uptime")) {
        uint64_t seconds = timer_milliseconds() / 1000;
        console_write("Uptime: ");
        print_number(seconds);
        console_write(" seconds\n");
    }
    else if (string_equal(line, "history")) {
        shell_history_print();
    }
    else if (string_equal(line, "reboot")) {
        shell_reboot();
    }
    else if (string_equal(line, "shutdown")) {
        shell_shutdown();
    }
    else if (string_equal(line, "color")) {
        console_write("Current theme: ");
        console_write(
            console_get_theme() == CONSOLE_THEME_PASTEL ? "Pastel\n" : "Dark\n"
        );
        console_write("Usage: color dark | color pastel\n");
    }
    else if (string_equal(line, "color dark")) {
        console_set_theme(CONSOLE_THEME_DARK);
        console_write("Color theme set to Dark.\n");
    }
    else if (string_equal(line, "color pastel")) {
        console_set_theme(CONSOLE_THEME_PASTEL);
        console_write("Color theme set to Pastel.\n");
    }
    else if (string_equal(line, "theme")) {
        enum console_theme next =
            console_get_theme() == CONSOLE_THEME_DARK
                ? CONSOLE_THEME_PASTEL
                : CONSOLE_THEME_DARK;

        console_set_theme(next);

        if (next == CONSOLE_THEME_PASTEL)
            console_write("Theme changed to Pastel.\n");
        else
            console_write("Theme changed to Dark.\n");
    }
    else if (string_equal(line, "theme dark")) {
        console_set_theme(CONSOLE_THEME_DARK);
        console_write("Theme changed to Dark.\n");
    }
    else if (string_equal(line, "theme pastel")) {
        console_set_theme(CONSOLE_THEME_PASTEL);
        console_write("Theme changed to Pastel.\n");
    }
    else if (string_equal(line, "neofetch")) {
        console_clear();
        shell_neofetch();
    }
    else if (string_equal(line, "clear")) {
        console_clear();
    }
    else if (starts_with(line, "echo ")) {
        console_write(line + 5);
        console_putchar('\n');
    }
    else {
        console_write("Unknown command: ");
        console_write(line);
        console_putchar('\n');
    }
}
