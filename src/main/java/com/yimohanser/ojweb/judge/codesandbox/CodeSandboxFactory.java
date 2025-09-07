package com.yimohanser.ojweb.judge.codesandbox;

import com.yimohanser.ojweb.judge.codesandbox.impl.DefaultCodeSandbox;
import com.yimohanser.ojweb.judge.codesandbox.impl.RemoteCodeSandbox;

public class CodeSandboxFactory {

    public static CodeSandbox newInstance(String type) {
        return switch (type) {
            case "remote" -> new RemoteCodeSandbox();
            default -> new DefaultCodeSandbox();
        };
    }
}
