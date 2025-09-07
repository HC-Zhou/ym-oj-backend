package com.yimohanser.ojweb.judge.codesandbox;

import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;

public interface CodeSandbox {

    /**
     * 执行代码
     *
     * @param executeCodeRequest
     * @return
     */
    ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest);
}
