
.section .text
.code64

.global gdt_check
.type gdt_check, @function

gdt_check:
    xor %eax, %eax
    mov %cs, %ax
    mov %ax, (%rdi)

    xor %eax, %eax
    mov %ds, %ax
    mov %ax, 2(%rdi)

    xor %eax, %eax
    mov %ss, %ax
    mov %ax, 4(%rdi)

    ret

.size gdt_check, . - gdt_check

.section .note.GNU-stack,"",@progbits
