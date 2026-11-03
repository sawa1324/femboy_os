# Femboy OS

<p align="center">
  <strong>An operating system built from scratch.</strong>
  <br>
  An independent journey into kernel development, low-level programming, and operating system engineering.
</p>

<p align="center">
  <em>Independent. Experimental. Open source.</em>
</p>

---

## About

**Femboy OS** is an experimental operating system developed from scratch, featuring its own x86_64 kernel.

The long-term goal is to evolve from a minimal bootable kernel into a complete operating system with its own desktop environment, system utilities, applications, and software ecosystem.

Rather than building another Linux distribution, Femboy OS explores how the fundamental components of an operating system can be designed and implemented independently.

The project combines low-level engineering with a distinctive visual identity: a dark, minimal interface with violet and pink accents.

## Project Status

**Early Development — Experimental**

Femboy OS is actively being developed. The current focus is on establishing the kernel foundation and basic system interaction.

It is not ready for everyday use.

## Current Features

- Custom x86_64 kernel
- Limine bootloader integration
- Framebuffer-based console
- Keyboard input handling
- System timer support
- Interactive command-line shell
- Basic system information commands
- Command history
- Reboot and shutdown commands
- Dark and pastel console themes
- QEMU-based testing workflow

### Shell Commands

| Command | Description |
|---|---|
| `help` | Display available commands |
| `about` | Show information about Femboy OS |
| `version` | Display the system version |
| `whoami` | Display the current user |
| `uname` | Display system information |
| `uptime` | Show system uptime |
| `neofetch` | Display system information with a logo |
| `history` | Show command history |
| `theme` | Display or change the console theme |
| `color` | Display or change console colors |
| `echo` | Print text |
| `clear` | Clear the console |
| `reboot` | Restart the system |
| `shutdown` | Shut down the system |

Some low-level power-management operations currently rely on emulator-compatible interfaces.

## Vision & Roadmap

The long-term goal is to build a complete operating system with a coherent architecture and its own user experience.

Planned development areas include:

- **Kernel:** memory management, interrupts, scheduling, processes, threads, and system calls.
- **Storage:** filesystem implementation and storage device support.
- **Graphics:** graphics subsystem, window management, and desktop environment.
- **User Interface:** file manager, terminal, settings, task manager, and system monitor.
- **Drivers:** support for common hardware and peripherals.
- **Networking:** Ethernet, Wi-Fi, and network protocols.
- **Audio & Multimedia:** sound system, media playback, and related applications.
- **Graphics & Games:** 2D and 3D rendering capabilities.
- **Software Ecosystem:** native applications, development tools, and an application management system.
- **Compatibility:** exploration of POSIX and Linux application compatibility.
- **Distribution:** bootable images, installer, update mechanism, and stable and experimental release channels.

These are development goals, not claims about currently implemented functionality.

## Technology

| Component | Technology |
|---|---|
| Architecture | x86_64 |
| Kernel Language | C |
| Bootloader | Limine |
| Graphics Output | Framebuffer |
| Build System | GNU Make |
| Development Environment | Linux / WSL |
| Testing | QEMU |

## Building & Running

Femboy OS is currently developed and tested in a virtual machine.

The project uses GNU Make.

Available build commands:

- `make iso` — build the bootable ISO.
- `make run` — run the system in QEMU.
- `make clean` — remove generated build files.

Make sure the required compiler toolchain, Limine build dependencies, QEMU, and ISO utilities are installed. Refer to the project Makefile for the exact build configuration.

## Project Philosophy

- **Build from scratch:** implement the system rather than repackage an existing distribution.
- **Keep it coherent:** kernel, interface, and applications should feel like parts of one system.
- **Prefer simplicity:** avoid unnecessary complexity.
- **Be transparent:** distinguish working features from experimental and planned ones.
- **Improve continuously:** build, test, document, and refine each subsystem.

## Contributing

Femboy OS is an evolving project. Suggestions, discussions, bug reports, and contributions are welcome as the project becomes ready for broader collaboration.

If you are interested in operating systems, kernel development, C programming, graphics, or low-level engineering, stay tuned.

## Repository

**GitHub:** https://github.com/sawa1324/femboy_os

---

<p align="center">
  <strong>Femboy OS</strong>
  <br>
  <em>From the kernel to the desktop.</em>
</p>
