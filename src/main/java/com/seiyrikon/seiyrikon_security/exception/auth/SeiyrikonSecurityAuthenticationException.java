package com.seiyrikon.seiyrikon_security.exception.auth;

import com.seiyrikon.seiyrikon_security.constant.SeiyrikonSecurityExceptionConstant;
import com.seiyrikon.seiyrikon_security.exception.SeiyrikonSecurityDefaultException;

public class SeiyrikonSecurityAuthenticationException extends SeiyrikonSecurityDefaultException {

    public SeiyrikonSecurityAuthenticationException(
            String errorCode, String errorMessage) {
        super(errorCode, errorMessage);
    }

    public static SeiyrikonSecurityAuthenticationException userNotFound() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_01,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_01
        );
    }

    public static SeiyrikonSecurityAuthenticationException invalidCredentials() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_02,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_02
        );
    }

    public static SeiyrikonSecurityAuthenticationException userLacksRoles() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_03,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_03
        );
    }

    public static SeiyrikonSecurityAuthenticationException expiredToken() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_06,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_06
        );
    }

    public static SeiyrikonSecurityAuthenticationException authenticatedUserNotFound() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_07,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_07
        );
    }

    public static SeiyrikonSecurityAuthenticationException invalidPrincipalType() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_08,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_08
        );
    }

    public static SeiyrikonSecurityAuthenticationException reAuthenticate() {
        return new SeiyrikonSecurityAuthenticationException(
                SeiyrikonSecurityExceptionConstant.AUTH_10,
                SeiyrikonSecurityExceptionConstant.ERR_MESSAGE_10
        );
    }
}
