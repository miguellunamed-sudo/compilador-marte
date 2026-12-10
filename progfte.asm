; ==========================================================
;  CODIGO OBJETO GENERADO POR COMPILADOR MARTE (8086)
;  Compatible con MASM 6.11 / DOSBox / EMU8086
; ==========================================================
include macros.inc

.model small
.stack 100h

.data
    ; Mensajes del sistema
    msg_bienvenida db '=== COMPILADOR MARTE - EJECUCION 8086 ===$'
    msg_subtitulo  db 'Lenguajes y Automatas II - Codigo Objeto$'
    salto_linea    db 13, 10, '$'
    prompt_leer    db 'Ingrese valor: $'

    ; Variables del programa
    opcion          dw 0    ; tipo: entero
    num1            dw 0    ; tipo: entero
    num2            dw 0    ; tipo: entero
    num3            dw 0    ; tipo: entero
    resEntero       dw 0    ; tipo: entero
    i               dw 0    ; tipo: entero
    negativo        dw 0    ; tipo: entero
    resFlotante     dw 0    ; tipo: flotante
    promedio        dw 0    ; tipo: flotante
    titulo          dw 0    ; tipo: cad
    continuar       dw 0    ; tipo: bool
    divisorValido   dw 0    ; tipo: bool

    ; Variables temporales
    t1              dw 0
    t2              dw 0
    t3              dw 0
    t4              dw 0
    t5              dw 0
    t6              dw 0
    t8              dw 0
    t11             dw 0
    t13             dw 0
    t15             dw 0
    t17             dw 0
    t18             dw 0
    t19             dw 0
    t21             dw 0
    t22             dw 0
    t23             dw 0
    t26             dw 0
    t27             dw 0
    t28             dw 0

    ; Cadenas literales
    str_1           db '=== CALCULADORA MARTE 8086 ===', '$'
    str_2           db '----------------------------', '$'
    str_3           db '1. Suma', '$'
    str_4           db '2. Resta', '$'
    str_5           db '3. Multiplicacion', '$'
    str_6           db '4. Division (con validacion)', '$'
    str_7           db '5. Potencia (ciclo para)', '$'
    str_8           db '6. Invertir signo (unario -)', '$'
    str_9           db '7. Promedio', '$'
    str_10          db '0. Salir', '$'
    str_11          db 'Elija una opcion:', '$'
    str_12          db 'Saliendo de la calculadora...', '$'
    str_13          db 'Error: Opcion fuera de rango.', '$'
    str_14          db 'Ingrese el primer numero:', '$'
    str_15          db 'El numero con signo invertido es:', '$'
    str_16          db 'Ingrese el segundo numero:', '$'
    str_17          db 'Resultado de la suma:', '$'
    str_18          db 'Resultado de la resta:', '$'
    str_19          db 'Resultado de la multiplicacion:', '$'
    str_20          db 'Cociente de la division:', '$'
    str_21          db 'Error matematico: Division entre cero no permitida.', '$'
    str_22          db 'Error: El exponente debe ser positivo.', '$'
    str_23          db 'Resultado de la potencia:', '$'
    str_24          db 'Ingrese el tercer numero:', '$'
    str_25          db 'Resultado del promedio:', '$'
    str_26          db 'Ejecucion finalizada correctamente.', '$'

.code
main proc
    mov ax, @data
    mov ds, ax

    ; Presentacion con libreria de macros (marcos y centrado)
    LIMPIAR_PANTALLA 07h
    DIBUJAR_MARCO 1, 5, 5, 74, 0Bh
    IMPRIMIR_CENTRADO msg_bienvenida, 2
    IMPRIMIR_CENTRADO msg_subtitulo, 4
    POSICIONAR_CURSOR 7, 0

    ; titulo = "=== CALCULADORA MARTE 8086 ==="
    mov ax, offset str_1
    mov titulo, ax

    ; param "=== CALCULADORA MARTE 8086 ==="

    ; call imprimir, 1
    lea dx, str_1
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; continuar = true
    mov ax, 1
    mov continuar, ax

    ; resFlotante = 0
    mov ax, 0
    mov resFlotante, ax

    ; L1:
L1:

    ; t1 = continuar == true
    mov ax, continuar
    cmp ax, 1
    je CMP_T1
    mov t1, 0
    jmp CMP_F2
CMP_T1:
    mov t1, 1
CMP_F2:

    ; if t1 goto L2
    mov ax, t1
    cmp ax, 0
    jne L2

    ; goto L3
    jmp L3

    ; L2:
L2:

    ; param "----------------------------"

    ; call imprimir, 1
    lea dx, str_2
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "1. Suma"

    ; call imprimir, 1
    lea dx, str_3
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "2. Resta"

    ; call imprimir, 1
    lea dx, str_4
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "3. Multiplicacion"

    ; call imprimir, 1
    lea dx, str_5
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "4. Division (con validacion)"

    ; call imprimir, 1
    lea dx, str_6
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "5. Potencia (ciclo para)"

    ; call imprimir, 1
    lea dx, str_7
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "6. Invertir signo (unario -)"

    ; call imprimir, 1
    lea dx, str_8
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "7. Promedio"

    ; call imprimir, 1
    lea dx, str_9
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "0. Salir"

    ; call imprimir, 1
    lea dx, str_10
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param "Elija una opcion:"

    ; call imprimir, 1
    lea dx, str_11
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; call leer, 0, opcion
    lea dx, prompt_leer
    mov ah, 09h
    int 21h
    call SCAN_NUM
    mov opcion, ax
    call PRINT_NL

    ; t2 = opcion == 0
    mov ax, opcion
    cmp ax, 0
    je CMP_T3
    mov t2, 0
    jmp CMP_F4
CMP_T3:
    mov t2, 1
CMP_F4:

    ; if t2 goto L4
    mov ax, t2
    cmp ax, 0
    jne L4

    ; goto L5
    jmp L5

    ; L4:
L4:

    ; continuar = false
    mov ax, 0
    mov continuar, ax

    ; param "Saliendo de la calculadora..."

    ; call imprimir, 1
    lea dx, str_12
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; goto L6
    jmp L6

    ; L5:
L5:

    ; t3 = opcion < 0
    mov ax, opcion
    cmp ax, 0
    jl CMP_T5
    mov t3, 0
    jmp CMP_F6
CMP_T5:
    mov t3, 1
CMP_F6:

    ; t4 = opcion > 7
    mov ax, opcion
    cmp ax, 7
    jg CMP_T7
    mov t4, 0
    jmp CMP_F8
CMP_T7:
    mov t4, 1
CMP_F8:

    ; t5 = t3 || t4
    mov ax, t3
    or ax, t4
    mov t5, ax

    ; if t5 goto L7
    mov ax, t5
    cmp ax, 0
    jne L7

    ; goto L8
    jmp L8

    ; L7:
L7:

    ; param "Error: Opcion fuera de rango."

    ; call imprimir, 1
    lea dx, str_13
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; goto L9
    jmp L9

    ; L8:
L8:

    ; param "Ingrese el primer numero:"

    ; call imprimir, 1
    lea dx, str_14
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; call leer, 0, num1
    lea dx, prompt_leer
    mov ah, 09h
    int 21h
    call SCAN_NUM
    mov num1, ax
    call PRINT_NL

    ; t6 = opcion == 6
    mov ax, opcion
    cmp ax, 6
    je CMP_T9
    mov t6, 0
    jmp CMP_F10
CMP_T9:
    mov t6, 1
CMP_F10:

    ; if t6 goto L10
    mov ax, t6
    cmp ax, 0
    jne L10

    ; goto L11
    jmp L11

    ; L10:
L10:

    ; negativo = -num1
    mov ax, num1
    neg ax
    mov negativo, ax

    ; param "El numero con signo invertido es:"

    ; call imprimir, 1
    lea dx, str_15
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param negativo

    ; call imprimir, 1
    mov ax, negativo
    call PRINT_NUM
    call PRINT_NL

    ; goto L12
    jmp L12

    ; L11:
L11:

    ; param "Ingrese el segundo numero:"

    ; call imprimir, 1
    lea dx, str_16
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; call leer, 0, num2
    lea dx, prompt_leer
    mov ah, 09h
    int 21h
    call SCAN_NUM
    mov num2, ax
    call PRINT_NL

    ; t8 = opcion == 1
    mov ax, opcion
    cmp ax, 1
    je CMP_T11
    mov t8, 0
    jmp CMP_F12
CMP_T11:
    mov t8, 1
CMP_F12:

    ; if t8 goto L13
    mov ax, t8
    cmp ax, 0
    jne L13

    ; goto L14
    jmp L14

    ; L13:
L13:

    ; resEntero = num1 + num2
    mov ax, num1
    add ax, num2
    mov resEntero, ax

    ; resFlotante = resEntero
    mov ax, resEntero
    mov resFlotante, ax

    ; param "Resultado de la suma:"

    ; call imprimir, 1
    lea dx, str_17
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param resEntero

    ; call imprimir, 1
    mov ax, resEntero
    call PRINT_NUM
    call PRINT_NL

    ; goto L15
    jmp L15

    ; L14:
L14:

    ; t11 = opcion == 2
    mov ax, opcion
    cmp ax, 2
    je CMP_T13
    mov t11, 0
    jmp CMP_F14
CMP_T13:
    mov t11, 1
CMP_F14:

    ; if t11 goto L16
    mov ax, t11
    cmp ax, 0
    jne L16

    ; goto L17
    jmp L17

    ; L16:
L16:

    ; resEntero = num1 - num2
    mov ax, num1
    sub ax, num2
    mov resEntero, ax

    ; param "Resultado de la resta:"

    ; call imprimir, 1
    lea dx, str_18
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param resEntero

    ; call imprimir, 1
    mov ax, resEntero
    call PRINT_NUM
    call PRINT_NL

    ; goto L18
    jmp L18

    ; L17:
L17:

    ; t13 = opcion == 3
    mov ax, opcion
    cmp ax, 3
    je CMP_T15
    mov t13, 0
    jmp CMP_F16
CMP_T15:
    mov t13, 1
CMP_F16:

    ; if t13 goto L19
    mov ax, t13
    cmp ax, 0
    jne L19

    ; goto L20
    jmp L20

    ; L19:
L19:

    ; resEntero = num1 * num2
    mov ax, num1
    mov bx, num2
    imul bx
    mov resEntero, ax

    ; param "Resultado de la multiplicacion:"

    ; call imprimir, 1
    lea dx, str_19
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param resEntero

    ; call imprimir, 1
    mov ax, resEntero
    call PRINT_NUM
    call PRINT_NL

    ; goto L21
    jmp L21

    ; L20:
L20:

    ; t15 = opcion == 4
    mov ax, opcion
    cmp ax, 4
    je CMP_T17
    mov t15, 0
    jmp CMP_F18
CMP_T17:
    mov t15, 1
CMP_F18:

    ; if t15 goto L22
    mov ax, t15
    cmp ax, 0
    jne L22

    ; goto L23
    jmp L23

    ; L22:
L22:

    ; divisorValido = num2 != 0
    mov ax, num2
    cmp ax, 0
    jne CMP_T19
    mov divisorValido, 0
    jmp CMP_F20
CMP_T19:
    mov divisorValido, 1
CMP_F20:

    ; t17 = num2 == 0
    mov ax, num2
    cmp ax, 0
    je CMP_T21
    mov t17, 0
    jmp CMP_F22
CMP_T21:
    mov t17, 1
CMP_F22:

    ; t18 = !t17
    mov ax, t17
    xor ax, 1
    mov t18, ax

    ; t19 = divisorValido && t18
    mov ax, divisorValido
    and ax, t18
    mov t19, ax

    ; if t19 goto L25
    mov ax, t19
    cmp ax, 0
    jne L25

    ; goto L26
    jmp L26

    ; L25:
L25:

    ; resEntero = num1 / num2
    mov ax, num1
    cwd
    mov bx, num2
    idiv bx
    mov resEntero, ax

    ; param "Cociente de la division:"

    ; call imprimir, 1
    lea dx, str_20
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param resEntero

    ; call imprimir, 1
    mov ax, resEntero
    call PRINT_NUM
    call PRINT_NL

    ; goto L27
    jmp L27

    ; L26:
L26:

    ; param "Error matematico: Division entre cero no permitida."

    ; call imprimir, 1
    lea dx, str_21
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; L27:
L27:

    ; goto L24
    jmp L24

    ; L23:
L23:

    ; t21 = opcion == 5
    mov ax, opcion
    cmp ax, 5
    je CMP_T23
    mov t21, 0
    jmp CMP_F24
CMP_T23:
    mov t21, 1
CMP_F24:

    ; if t21 goto L28
    mov ax, t21
    cmp ax, 0
    jne L28

    ; goto L29
    jmp L29

    ; L28:
L28:

    ; t22 = num2 < 0
    mov ax, num2
    cmp ax, 0
    jl CMP_T25
    mov t22, 0
    jmp CMP_F26
CMP_T25:
    mov t22, 1
CMP_F26:

    ; if t22 goto L31
    mov ax, t22
    cmp ax, 0
    jne L31

    ; goto L32
    jmp L32

    ; L31:
L31:

    ; param "Error: El exponente debe ser positivo."

    ; call imprimir, 1
    lea dx, str_22
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; goto L33
    jmp L33

    ; L32:
L32:

    ; resEntero = 1
    mov ax, 1
    mov resEntero, ax

    ; i = 0
    mov ax, 0
    mov i, ax

    ; L34:
L34:

    ; t23 = i < num2
    mov ax, i
    cmp ax, num2
    jl CMP_T27
    mov t23, 0
    jmp CMP_F28
CMP_T27:
    mov t23, 1
CMP_F28:

    ; if t23 goto L35
    mov ax, t23
    cmp ax, 0
    jne L35

    ; goto L36
    jmp L36

    ; L35:
L35:

    ; resEntero = resEntero * num1
    mov ax, resEntero
    mov bx, num1
    imul bx
    mov resEntero, ax

    ; i = i + 1
    mov ax, i
    add ax, 1
    mov i, ax

    ; goto L34
    jmp L34

    ; L36:
L36:

    ; param "Resultado de la potencia:"

    ; call imprimir, 1
    lea dx, str_23
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param resEntero

    ; call imprimir, 1
    mov ax, resEntero
    call PRINT_NUM
    call PRINT_NL

    ; L33:
L33:

    ; goto L30
    jmp L30

    ; L29:
L29:

    ; t26 = opcion == 7
    mov ax, opcion
    cmp ax, 7
    je CMP_T29
    mov t26, 0
    jmp CMP_F30
CMP_T29:
    mov t26, 1
CMP_F30:

    ; if t26 goto L37
    mov ax, t26
    cmp ax, 0
    jne L37

    ; goto L38
    jmp L38

    ; L37:
L37:

    ; param "Ingrese el tercer numero:"

    ; call imprimir, 1
    lea dx, str_24
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; call leer, 0, num3
    lea dx, prompt_leer
    mov ah, 09h
    int 21h
    call SCAN_NUM
    mov num3, ax
    call PRINT_NL

    ; t27 = num1 + num2
    mov ax, num1
    add ax, num2
    mov t27, ax

    ; t28 = t27 + num3
    mov ax, t27
    add ax, num3
    mov t28, ax

    ; promedio = t28 / 3
    mov ax, t28
    cwd
    mov bx, 3
    idiv bx
    mov promedio, ax

    ; param "Resultado del promedio:"

    ; call imprimir, 1
    lea dx, str_25
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; param promedio

    ; call imprimir, 1
    mov ax, promedio
    call PRINT_NUM
    call PRINT_NL

    ; L38:
L38:

    ; L30:
L30:

    ; L24:
L24:

    ; L21:
L21:

    ; L18:
L18:

    ; L15:
L15:

    ; L12:
L12:

    ; L9:
L9:

    ; L6:
L6:

    ; goto L1
    jmp L1

    ; L3:
L3:

    ; param "Ejecucion finalizada correctamente."

    ; call imprimir, 1
    lea dx, str_26
    mov ah, 09h
    int 21h
    call PRINT_NL

    ; Terminar programa
    mov ah, 4Ch
    int 21h
main endp

; ==========================================================
;  SUBRUTINAS AUXILIARES DE E/S PARA 8086
; ==========================================================

PRINT_NL proc
    push ax
    push dx
    lea dx, salto_linea
    mov ah, 09h
    int 21h
    pop dx
    pop ax
    ret
PRINT_NL endp

PRINT_NUM proc
    push ax
    push bx
    push cx
    push dx
    cmp ax, 0
    jge pn_pos
    push ax
    mov dl, '-'
    mov ah, 02h
    int 21h
    pop ax
    neg ax
pn_pos:
    mov cx, 0
    mov bx, 10
pn_loop:
    xor dx, dx
    div bx
    push dx
    inc cx
    cmp ax, 0
    jne pn_loop
pn_print:
    pop dx
    add dl, '0'
    mov ah, 02h
    int 21h
    loop pn_print
    pop dx
    pop cx
    pop bx
    pop ax
    ret
PRINT_NUM endp

SCAN_NUM proc
    push bx
    push cx
    push dx
    xor bx, bx
    xor cx, cx
sn_read:
    mov ah, 01h
    int 21h
    cmp al, 13
    je sn_done
    cmp al, '-'
    jne sn_digit
    mov cx, 1
    jmp sn_read
sn_digit:
    sub al, '0'
    mov ah, 0
    push ax
    mov ax, bx
    mov dx, 10
    mul dx
    pop dx
    add ax, dx
    mov bx, ax
    jmp sn_read
sn_done:
    mov ax, bx
    cmp cx, 1
    jne sn_ret
    neg ax
sn_ret:
    pop dx
    pop cx
    pop bx
    ret
SCAN_NUM endp

end main
