
.section .text
.code64

.global idt_check
.type idt_check, @function

idt_check:
    sidt (%rdi)
    ret

.size idt_check, . - idt_check

.section .note.GNU-stack,"",@progbits
