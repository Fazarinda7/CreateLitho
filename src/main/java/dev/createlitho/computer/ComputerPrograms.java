package dev.createlitho.computer;

import dev.createlitho.computer.hardware.Language;
import dev.createlitho.computer.vm.Assembler;
import dev.createlitho.computer.vm.Program;
import dev.createlitho.computer.vm.SourceCompiler;

/**
 * Built-in example programs and the operating-system image. These double as the "user libraries" reference:
 * each shows how to use the VM's I/O ports (text out, pixel out, key in) from each supported language.
 *
 * <p>Port conventions (see {@link dev.createlitho.computer.vm.VmIO}):
 * <ul>
 *   <li>OUT 0,0 — clear the framebuffer</li>
 *   <li>OUT 1, value — draw a pixel at x = value &amp; 0xFFFF, y = (value &gt;&gt;&gt; 16) &amp; 0xFFFF, using the current colour</li>
 *   <li>OUT 2, value — write one text character (ASCII code)</li>
 *   <li>OUT 3, value — set the current pixel colour</li>
 *   <li>IN 1 — read one key byte, or -1 when nothing is available</li>
 * </ul>
 */
public final class ComputerPrograms {
    private ComputerPrograms() {
    }

    /** The operating system: prints a banner, then echoes keys until powered off. */
    public static Program os() {
        return Assembler.assemble("litho-os", """
                MEMORY 16
                os:
                LOADI R0, 0
                LOADI R1, 79      ; 'O'
                OUT 2, R1
                LOADI R1, 83      ; 'S'
                OUT 2, R1
                LOADI R1, 32      ; ' '
                OUT 2, R1
                LOADI R1, 108     ; 'l'
                OUT 2, R1
                LOADI R1, 105     ; 'i'
                OUT 2, R1
                LOADI R1, 116     ; 't'
                OUT 2, R1
                LOADI R1, 104     ; 'h'
                OUT 2, R1
                LOADI R1, 111     ; 'o'
                OUT 2, R1
                echo:
                IN R1, 1
                CMP R1, R0
                JEQ echo
                OUT 2, R1
                JMP echo
                """);
    }

    /** Framebuffer demo: draws a pixel that toggles between two colours. */
    public static Program blink() {
        return Assembler.assemble("blink", """
                MEMORY 16
                blink:
                LOADI R0, 100      ; x
                LOADI R1, 80       ; y
                loop:
                LOADI R2, 10
                OUT 3, R2
                LOADI R3, 16
                SHL R3, R1, R3
                OR R2, R0, R3
                OUT 1, R2
                LOADI R2, 0
                OUT 3, R2
                LOADI R3, 16
                SHL R3, R1, R3
                OR R2, R0, R3
                OUT 1, R2
                JMP loop
                """);
    }

    /** Lua subset demo: count and print. */
    public static Program countLua() {
        return SourceCompiler.compile("count", Language.LUA, """
                local i = 0
                while i < 5 do
                  print(i)
                  i = i + 1
                end
                """);
    }

    /** Rust subset demo: count and print. */
    public static Program countRust() {
        return SourceCompiler.compile("count", Language.RUST, """
                let i = 0;
                while i < 5 {
                  println!(i);
                  i = i + 1;
                }
                """);
    }
}
