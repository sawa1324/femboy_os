
.section .text
.code64

.global gdt_read
.type gdt_read, @function

gdt_read:
    sgdt (%rdi)
    ret

.size gdt_read, . - gdt_read

.section .note.GNU-stack,"",@progbits
