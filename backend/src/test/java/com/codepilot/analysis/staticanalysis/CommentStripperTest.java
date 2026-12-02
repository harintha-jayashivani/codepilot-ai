package com.codepilot.analysis.staticanalysis;

import static org.assertj.core.api.Assertions.assertThat;

import com.codepilot.common.Language;
import org.junit.jupiter.api.Test;

class CommentStripperTest {

    @Test
    void removesCStyleCommentsButKeepsStringsAndLength() {
        String src = "a(\"// not a comment\"); // gone\n/* multi\nline */ b();";
        String out = CommentStripper.strip(src, Language.JAVA);
        assertThat(out).hasSameSizeAs(src);
        assertThat(out).contains("\"// not a comment\"").doesNotContain("gone").doesNotContain("multi");
        assertThat(out.split("\n", -1)).hasSize(3);
        assertThat(out).contains("b();");
    }

    @Test
    void removesHashCommentsButKeepsStrings() {
        String src = "x = '#not'  # comment\ny = \"\"\"doc # kept\"\"\"";
        String out = CommentStripper.strip(src, Language.PYTHON);
        assertThat(out).contains("'#not'").doesNotContain("comment").contains("doc # kept");
    }

    @Test
    void handlesTemplateLiteralsAndEscapes() {
        String src = "const s = `a // b ${x}`; const t = 'it\\'s'; // c";
        String out = CommentStripper.strip(src, Language.TYPESCRIPT);
        assertThat(out).contains("`a // b ${x}`").contains("'it\\'s'").doesNotContain("// c");
    }
}
