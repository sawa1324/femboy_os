.section .text
.code64

.extern exception_handler

.macro ISR_NOERR n
.global isr\n
isr\n:
    pushq $0
    pushq $\n
    jmp isr_common
.endm

.macro ISR_ERR n
.global isr\n
isr\n:
    pushq $\n
    jmp isr_common
.endm

ISR_NOERR 0
ISR_NOERR 1
ISR_NOERR 2
ISR_NOERR 3
ISR_NOERR 4
ISR_NOERR 5
ISR_NOERR 6
ISR_NOERR 7
ISR_ERR   8
ISR_NOERR 9
ISR_ERR   10
ISR_ERR   11
ISR_ERR   12
ISR_ERR   13
ISR_ERR   14
ISR_NOERR 15
ISR_NOERR 16
ISR_ERR   17
ISR_NOERR 18
ISR_NOERR 19
ISR_NOERR 20
ISR_ERR   21
ISR_NOERR 22
ISR_NOERR 23
ISR_NOERR 24
ISR_NOERR 25
ISR_NOERR 26
ISR_NOERR 27
ISR_NOERR 28
ISR_ERR   29
ISR_ERR   30
ISR_NOERR 31

.altmacro
.macro ISR_REST n
    ISR_NOERR \n
.endm

.set vector, 32
.rept 224
    ISR_REST %vector
    .set vector, vector + 1
.endr
.noaltmacro

isr_common:
    cld

    pushq %rax
    pushq %rbx
    pushq %rcx
    pushq %rdx
    pushq %rbp
    pushq %rsi
    pushq %rdi
    pushq %r8
    pushq %r9
    pushq %r10
    pushq %r11
    pushq %r12
    pushq %r13
    pushq %r14
    pushq %r15

    movq %rsp, %rdi
    andq $-16, %rsp
    call exception_handler

    cli
1:
    hlt
    jmp 1b

.global isr_stub_table
isr_stub_table:
.altmacro
.macro ISR_POINTER n
    .quad isr\n
.endm

.set vector, 0
.rept 256
    ISR_POINTER %vector
    .set vector, vector + 1
.endr
.size isr_stub_table, . - isr_stub_table
.noaltmacro

.section .note.GNU-stack,"",@progbits
