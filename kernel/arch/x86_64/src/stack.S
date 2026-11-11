.section .bss
.align 16

.global kernel_stack_bottom
.global kernel_stack_top

kernel_stack_bottom:
    .skip 16384
kernel_stack_top:

.section .note.GNU-stack,"",@progbits
