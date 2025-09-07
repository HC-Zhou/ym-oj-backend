package com.yimohanser.ojweb.judge.codesandbox;

import com.yimohanser.ojweb.judge.codesandbox.impl.DefaultCodeSandbox;
import com.yimohanser.ojweb.judge.codesandbox.impl.RemoteCodeSandbox;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;
import lombok.extern.slf4j.Slf4j;

@Slf4j
public class CodeSandboxProxy implements CodeSandbox {

    private final CodeSandbox codeSandbox;

    public CodeSandboxProxy(CodeSandbox codeSandbox) {
        this.codeSandbox = codeSandbox;
    }

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        log.info("代码沙箱请求：" + executeCodeRequest.toString());
        ExecuteCodeResponse executeCodeResponse = codeSandbox.executeCode(executeCodeRequest);
        log.info("代码沙箱响应：" + executeCodeResponse.toString());
        return executeCodeResponse;
    }
}
