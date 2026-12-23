package innowise.bankingApp.exception;

import lombok.Getter;

@Getter
public class UserNotFoundByEmailException extends RuntimeException {

    private final ErrorCode errorCode = ErrorCode.USER_NOT_FOUND_BY_EMAIL;

    public UserNotFoundByEmailException() {
        super(ErrorCode.USER_NOT_FOUND_BY_EMAIL.formatMessage());
    }

}
