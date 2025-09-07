package com.yimohanser.ojweb.judge.codesandbox.impl;


import cn.hutool.http.HttpUtil;
import cn.hutool.json.JSONUtil;
import com.yimohanser.ojweb.common.ErrorCode;
import com.yimohanser.ojweb.exception.BusinessException;
import com.yimohanser.ojweb.judge.codesandbox.CodeSandbox;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeRequest;
import com.yimohanser.ojweb.model.dto.execute.ExecuteCodeResponse;
import org.apache.commons.lang3.StringUtils;

/**
 * 远程代码沙箱
 */
public class RemoteCodeSandbox implements CodeSandbox {

    private static final String AUTH_HEADER = "auth";

    private static final String AUTH_REQUEST_SECRET = "secret2002";

    private static final String IP = "127.0.0.1";

    private static final String PORT = "8090";

    @Override
    public ExecuteCodeResponse executeCode(ExecuteCodeRequest executeCodeRequest) {
        System.out.println("远程代码沙箱");
        String url = "http://" + IP + ":" + PORT + "/executeCode";
        String json = JSONUtil.toJsonStr(executeCodeRequest);
        String responseStr = HttpUtil.createPost(url)
                .header(AUTH_HEADER, AUTH_REQUEST_SECRET)
                .body(json)
                .execute()
                .body();
        if (StringUtils.isBlank(responseStr)) {
            throw new BusinessException(ErrorCode.API_REQUEST_ERROR, "execute error,message:" + responseStr);
        }
        return JSONUtil.toBean(responseStr, ExecuteCodeResponse.class);
    }
}
