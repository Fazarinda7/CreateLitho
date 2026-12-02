package dev.createlitho.computer.vm;

/**
 * I/O ports exposed to programs. The host (computer) implements this; the VM only emits/reads integers,
 * so programs can never touch files, the network or host code directly.
 *
 * <p>Defined ports:
 * <ul>
 *   <li>{@code 0} OUT, value 0 — clear the framebuffer.</li>
 *   <li>{@code 1} OUT, value — draw a pixel at x = value &amp; 0xFFFF, y = (value &gt;&gt;&gt; 16) &amp; 0xFFFF using the
 *       current pixel colour (set with port 3).</li>
 *   <li>{@code 2} OUT, value — write one text character (ASCII code) to the monitor text buffer.</li>
 *   <li>{@code 3} OUT, value — set the current pixel colour (0..127 in the colour palette, or a grey level).</li>
 *   <li>{@code 1} IN — read one input byte (keyboard), or -1 when nothing is available.</li>
 *   <li>{@code 2} IN — read a mouse x-delta, or -1 when no movement is pending.</li>
 *   <li>{@code 3} IN — read a mouse y-delta, or -1 when no movement is pending.</li>
 * </ul>
 */
public interface VmIO {
    /** Write {@code value} to output port {@code port}. */
    void out(int port, int value);

    /** Read from input port {@code port}; -1 when nothing is available. */
    int in(int port);
}
