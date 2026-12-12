package com.neko233.wang;

import java.io.IOException;
import java.nio.file.Path;

public final class FormatTest {
    public static void main(String[] args) throws Exception {
        Path cli = Path.of(args[0]);
        String text = "// 🐾\nfn f(p: int) { let x = p; Io.Println(\"{x}\"); }";
        var symbol = WangFormat.query(cli, text, text.indexOf("x}"), "score");
        if (!java.util.Arrays.equals(symbol.offsets(), new int[]{text.indexOf("x ="), text.indexOf("x}")}))
            throw new AssertionError("Bad UTF-16 usages");
        try {
            WangFormat.query(cli, text, text.indexOf("x}"), "p");
            throw new AssertionError("Conflicting names must fail");
        } catch (IOException expected) {
            if (!expected.getMessage().contains("occupied")) throw expected;
        }
        String source = "fn main() {\r\nlet n = 1;   // 汪\r\n}\r\n";
        String result = WangFormat.run(cli, source);
        if (!result.equals(source.replace("let", "    let"))
            || !result.equals(WangFormat.run(cli, result))) throw new AssertionError(result);
        try {
            WangFormat.run(cli, "fn main() { let n = ; }");
            throw new AssertionError("Invalid input must fail");
        } catch (IOException expected) {
            if (!expected.getMessage().contains("refusing to format")) throw expected;
        }
    }
}
